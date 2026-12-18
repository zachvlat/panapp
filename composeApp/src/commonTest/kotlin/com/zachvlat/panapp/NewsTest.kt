package com.zachvlat.panapp

import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings
import com.zachvlat.panapp.core.cache.JsonCache
import com.zachvlat.panapp.core.network.ApiConfig
import com.zachvlat.panapp.core.network.createHttpClient
import com.zachvlat.panapp.core.time.Age
import com.zachvlat.panapp.core.time.ageAt
import com.zachvlat.panapp.core.time.athensDateTime
import com.zachvlat.panapp.data.NewsRepository
import com.zachvlat.panapp.ui.news.NewsUiState
import com.zachvlat.panapp.ui.news.NewsViewModel
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Two items in the shape the generated news.json has, including fields the app ignores. */
private const val SAMPLE = """{"generatedAt":"2026-12-17T12:00:00.000Z","sources":[
{"id":"gazzetta","name":"Gazzetta","url":"https://www.gazzetta.gr","iconUrl":null,"ok":true},
{"id":"sdna","name":"SDNA","url":"https://www.sdna.gr","iconUrl":null,"ok":true},
{"id":"monobala","name":"Monobala","url":"https://monobala.gr","iconUrl":null,"ok":false}],"items":[
{"id":"a1","sourceId":"gazzetta","title":"Παναθηναϊκός: Νίκη","summary":null,"url":"https://www.gazzetta.gr/a","imageUrl":null,"publishedAt":"2026-12-17T11:12:13.000Z"},
{"id":"b2","sourceId":"sdna","title":"Προπόνηση","summary":"Κείμενο","url":"https://www.sdna.gr/b","imageUrl":"https://www.sdna.gr/b.jpg","publishedAt":"2026-12-17T10:00:00.000Z"}]}"""

@OptIn(ExperimentalCoroutinesApi::class)
class NewsTest {
    private var now = Instant.parse("2026-12-17T12:00:00Z")
    private var online = true
    private var requests = 0
    private val clock = object : Clock {
        override fun now() = now
    }

    private fun TestScope.viewModel(settings: Settings): NewsViewModel {
        val engine = MockEngine(
            MockEngineConfig().apply {
                dispatcher = StandardTestDispatcher(testScheduler)
                addHandler {
                    requests++
                    if (online) {
                        respond(SAMPLE, headers = headersOf(HttpHeaders.ContentType, "application/json"))
                    } else {
                        respond("", HttpStatusCode.BadGateway)
                    }
                }
            },
        )
        val repository = NewsRepository(createHttpClient(engine), ApiConfig("http://test/api"), JsonCache(settings, clock))
        return NewsViewModel(repository, clock)
    }

    private fun newsTest(body: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            body()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun loadsAndFiltersBySource() = newsTest {
        val viewModel = viewModel(MapSettings())
        assertEquals(NewsUiState.Loading, viewModel.state.value)

        viewModel.refreshIfStale()
        advanceUntilIdle()
        val all = assertIs<NewsUiState.Content>(viewModel.state.value)
        assertEquals(listOf("a1", "b2"), all.items.map { it.id })
        assertNull(all.offlineSince)
        assertEquals(false, all.refreshing)

        viewModel.selectSource("sdna")
        advanceUntilIdle()
        assertEquals(listOf("b2"), assertIs<NewsUiState.Content>(viewModel.state.value).items.map { it.id })

        viewModel.selectSource("monobala")
        advanceUntilIdle()
        assertTrue(assertIs<NewsUiState.Content>(viewModel.state.value).items.isEmpty())
    }

    @Test
    fun failsWithoutSavedCopyThenRecovers() = newsTest {
        online = false
        val viewModel = viewModel(MapSettings())
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(NewsUiState.Error, viewModel.state.value)

        online = true
        viewModel.refresh()
        advanceUntilIdle()
        assertIs<NewsUiState.Content>(viewModel.state.value)
    }

    @Test
    fun offlineShowsTheSavedCopyAndItsTime() = newsTest {
        val settings = MapSettings()
        viewModel(settings).refresh()
        advanceUntilIdle()

        val savedAt = now
        now += 5.hours
        online = false
        val restarted = viewModel(settings)
        restarted.refresh()
        advanceUntilIdle()
        val content = assertIs<NewsUiState.Content>(restarted.state.value)
        assertEquals(2, content.items.size)
        assertEquals(savedAt, content.offlineSince)
    }

    @Test
    fun unreadableSavedCopyIsIgnored() = newsTest {
        val viewModel = viewModel(MapSettings("cache.news" to "{broken"))
        viewModel.refresh()
        advanceUntilIdle()
        assertIs<NewsUiState.Content>(viewModel.state.value)
    }

    @Test
    fun returningToTheScreenReloadsOnlyOldNews() = newsTest {
        val viewModel = viewModel(MapSettings())
        viewModel.refreshIfStale()
        advanceUntilIdle()
        viewModel.refreshIfStale()
        advanceUntilIdle()
        assertEquals(1, requests)

        now += 11.minutes
        viewModel.refreshIfStale()
        advanceUntilIdle()
        assertEquals(2, requests)
    }

    @Test
    fun athensTimeFollowsDaylightSaving() {
        // Clocks went back at 01:00 UTC on 25 October 2026.
        assertEquals("25/10/2026, 03:59", Instant.parse("2026-10-25T00:59:00Z").athensDateTime())
        assertEquals("25/10/2026, 03:00", Instant.parse("2026-10-25T01:00:00Z").athensDateTime())
        assertEquals("17/12/2026, 14:00", now.athensDateTime())
    }

    @Test
    fun agesPickTheRightUnit() {
        assertEquals(Age.JustNow, (now + 5.minutes).ageAt(now))
        assertEquals(Age.JustNow, (now - 59.seconds).ageAt(now))
        assertEquals(Age.Minutes(59), (now - 59.minutes).ageAt(now))
        assertEquals(Age.Hours(1), (now - 1.hours).ageAt(now))
        assertEquals(Age.Days(6), (now - 6.days).ageAt(now))
        assertEquals(Age.Old, (now - 7.days).ageAt(now))
    }

}
