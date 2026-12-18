package com.zachvlat.panapp.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zachvlat.panapp.core.time.Athens
import com.zachvlat.panapp.core.time.athensDateTime
import com.zachvlat.panapp.data.model.Fixtures
import com.zachvlat.panapp.data.model.Game
import com.zachvlat.panapp.data.model.NewsItem
import com.zachvlat.panapp.data.model.isPast
import com.zachvlat.panapp.data.model.sorted
import com.zachvlat.panapp.data.model.startsAt
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.error_loading
import com.zachvlat.panapp.resources.fixtures_provisional
import com.zachvlat.panapp.resources.home_no_game
import com.zachvlat.panapp.resources.home_no_news
import com.zachvlat.panapp.resources.home_next_games
import com.zachvlat.panapp.resources.home_today_news
import com.zachvlat.panapp.resources.sport_basketball
import com.zachvlat.panapp.resources.sport_football
import com.zachvlat.panapp.resources.team_name
import com.zachvlat.panapp.ui.components.ErrorState
import com.zachvlat.panapp.ui.components.NetworkImage
import com.zachvlat.panapp.ui.components.OfflineBanner
import com.zachvlat.panapp.ui.components.Skeleton
import com.zachvlat.panapp.ui.fixtures.FixturesViewModel
import com.zachvlat.panapp.ui.news.NewsUiState
import com.zachvlat.panapp.ui.news.NewsViewModel
import kotlinx.coroutines.delay
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val SPORTS = listOf(
    "football" to Res.string.sport_football,
    "basketball" to Res.string.sport_basketball,
)

@Composable
fun HomeScreen(
    newsViewModel: NewsViewModel = koinViewModel(),
    fixturesViewModel: FixturesViewModel = koinViewModel(),
) {
    val fixturesState by fixturesViewModel.state.collectAsStateWithLifecycle()
    val newsState by newsViewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(newsViewModel, fixturesViewModel) {
        newsViewModel.refreshIfStale()
        fixturesViewModel.refreshIfStale()
        onStopOrDispose { }
    }

    // Games pass while the screen is open, and the news day rolls over.
    val now by produceState(fixturesViewModel.now()) {
        while (true) {
            delay(1.minutes)
            value = fixturesViewModel.now()
        }
    }
    val onRefresh = {
        newsViewModel.refresh()
        fixturesViewModel.refresh()
    }
    val fixtures = fixturesState.data?.value
    val news = newsState as? NewsUiState.Content
    val offlineSince = listOfNotNull(
        fixturesState.data?.savedAt?.takeIf { fixturesState.failed },
        news?.offlineSince,
    ).firstOrNull()

    when {
        fixtures == null && news == null -> when {
            fixturesState.loading || newsState == NewsUiState.Loading -> HomeSkeleton()
            else -> ErrorState(onRefresh)
        }
        else -> HomeContent(fixtures, news, now, offlineSince)
    }
}

@Composable
private fun HomeContent(
    fixtures: Fixtures?,
    news: NewsUiState.Content?,
    now: Instant,
    offlineSince: Instant?,
) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
    if (offlineSince != null) OfflineBanner(offlineSince)

    SectionTitle(stringResource(Res.string.home_next_games))
    val pager = rememberPagerState { SPORTS.size }
    HorizontalPager(pager, Modifier.fillMaxWidth()) { page ->
        val (sport, label) = SPORTS[page]
        val game = fixtures?.games
            ?.filter { it.department == sport && !it.isPast(now) }
            ?.sorted()
            ?.firstOrNull()
        GameCard(game, stringResource(label), stringResource(Res.string.team_name))
    }
    PagerDots(pager.currentPage)

    SectionTitle(stringResource(Res.string.home_today_news))
    if (news == null) {
        Text(
            stringResource(Res.string.error_loading),
            Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        val today = now.toLocalDateTime(Athens).date
        val items = news.items
            .filter { it.publishedAt.toLocalDateTime(Athens).date == today }
            .sortedByDescending { it.publishedAt }
            .take(5)
        if (items.isEmpty()) {
            Text(
                stringResource(Res.string.home_no_news),
                Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            items.forEach { item ->
                NewsCard(item, news.sources.firstOrNull { it.id == item.sourceId }?.name ?: item.sourceId)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) = Text(
    text,
    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    style = MaterialTheme.typography.titleMedium,
    color = MaterialTheme.colorScheme.primary,
)

@Composable
private fun PagerDots(current: Int) = Row(
    Modifier.fillMaxWidth().padding(vertical = 8.dp),
    Arrangement.Center,
    Alignment.CenterVertically,
) {
    repeat(SPORTS.size) { index ->
        Box(
            Modifier
                .padding(2.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(
                    if (index == current) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
        )
    }
}

@Composable
private fun GameCard(game: Game?, sport: String, club: String) = Card(
    Modifier.fillMaxWidth().height(180.dp).padding(horizontal = 16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
) {
    if (game == null) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            Text(
                stringResource(Res.string.home_no_game),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        Column(Modifier.fillMaxSize().padding(16.dp), Arrangement.spacedBy(4.dp)) {
            Text(
                sport,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                listOfNotNull(game.competition.takeIf { it.isNotBlank() }, game.round).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (game.home) "$club – ${game.opponent}" else "${game.opponent} – $club",
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                game.startsAt.athensDateTime(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            game.venue?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (game.conflict) {
                Text(
                    stringResource(Res.string.fixtures_provisional),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun NewsCard(item: NewsItem, source: String) {
    val uriHandler = LocalUriHandler.current
    Card(
        onClick = {
            try {
                uriHandler.openUri(item.url)
            } catch (_: IllegalArgumentException) { // No browser on this device
            }
        },
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp), Arrangement.spacedBy(4.dp)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "$source · ${item.publishedAt.athensDateTime()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            NetworkImage(item.imageUrl, null, Modifier.size(72.dp).clip(MaterialTheme.shapes.small))
        }
    }
}

@Composable
private fun HomeSkeleton() = Column(Modifier.fillMaxSize().padding(16.dp), Arrangement.spacedBy(12.dp)) {
    repeat(SPORTS.size) { Skeleton(Modifier.fillMaxWidth().height(180.dp)) }
    repeat(3) { Skeleton(Modifier.fillMaxWidth().height(72.dp)) }
}
