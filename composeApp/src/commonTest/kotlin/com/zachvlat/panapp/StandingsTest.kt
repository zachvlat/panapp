package com.zachvlat.panapp

import com.russhwolf.settings.MapSettings
import com.zachvlat.panapp.core.cache.JsonCache
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.core.network.createHttpClient
import com.zachvlat.panapp.data.StandingsRepository
import com.zachvlat.panapp.data.model.Standings
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

// The real feeds repeat every key as MP/W/...; those unknown copies must not break decoding.
private const val FOOTBALL = """[{"header":{"standing_name":"Κανονική Περίοδος"},"body":{"participant":[
{"team_name":"Παναθηναϊκός","rank":1,"columns":[{"mp":14,"MP":14},{"won":13,"W":13},{"draw":0,"D":0},{"lost":1,"L":1},{"pts":39,"Pts":39}]},
{"team_name":"ΑΕΚ","rank":2,"columns":[{"mp":13,"MP":13},{"won":10,"W":10},{"draw":2,"D":2},{"lost":1,"L":1},{"pts":32,"Pts":32}]}]}}]"""

private const val BASKETBALL = """[{"header":{"standing_name":"Regular Season"},"body":{"participant":[
{"team_name":"Panathinaikos AKTOR Athens","rank":2,"columns":[{"mp":17,"MP":17},{"won":13,"W":13},{"lost":4,"L":4},{"points_ratio":"1.10"},{"pct":"76.47"}]}]}}]"""

class StandingsTest {
    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-18T12:00:00Z")
    }

    @Test
    fun readsBothGazzettaFeeds() = runTest {
        val engine = MockEngine(
            MockEngineConfig().apply {
                addHandler {
                    val body = if (it.url.toString().contains("2186")) FOOTBALL else BASKETBALL
                    respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
                }
            },
        )
        val repository = StandingsRepository(createHttpClient(engine), JsonCache(MapSettings(), clock))

        val emissions = repository.standings().take(2).toList()
        val fresh = assertNotNull(emissions.last().data).value
        assertEquals(2, fresh.leagues.size)
        assertEquals("football", fresh.leagues[0].id)
        assertEquals("basketball", fresh.leagues[1].id)

        val pao = fresh.leagues[0].rows.first()
        assertEquals(1, pao.rank)
        assertEquals(14, pao.played)
        assertEquals(13, pao.wins)
        assertEquals(0, pao.draws)
        assertEquals(1, pao.losses)
        assertEquals(39, pao.points)
        assertFalse(pao.ours.not())

        val basket = fresh.leagues[1].rows.first()
        assertEquals(2, basket.rank)
        assertEquals(17, basket.played)
        assertEquals(13, basket.wins)
        assertNull(basket.draws)
        assertNull(basket.points)
        assertFalse(basket.ours.not())
    }
}
