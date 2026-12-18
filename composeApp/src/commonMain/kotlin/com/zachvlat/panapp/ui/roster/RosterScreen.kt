package com.zachvlat.panapp.ui.roster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.data.model.Player
import com.zachvlat.panapp.data.model.Roster
import com.zachvlat.panapp.data.model.byPosition
import com.zachvlat.panapp.data.model.greekPercent
import com.zachvlat.panapp.data.model.matching
import com.zachvlat.panapp.data.model.medianAge
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.ic_close
import com.zachvlat.panapp.resources.ic_refresh
import com.zachvlat.panapp.resources.ic_search
import com.zachvlat.panapp.resources.refresh
import com.zachvlat.panapp.resources.roster_count
import com.zachvlat.panapp.resources.roster_greek_share
import com.zachvlat.panapp.resources.roster_median_age
import com.zachvlat.panapp.resources.roster_no_match
import com.zachvlat.panapp.resources.roster_search
import com.zachvlat.panapp.resources.roster_search_clear
import com.zachvlat.panapp.resources.sport_basketball
import com.zachvlat.panapp.resources.sport_football
import com.zachvlat.panapp.ui.components.ErrorState
import com.zachvlat.panapp.ui.components.MessageState
import com.zachvlat.panapp.ui.components.OfflineBanner
import com.zachvlat.panapp.ui.components.Skeleton
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val GAP = 12.dp
private val CARD_MIN_WIDTH = 140.dp
private const val PHOTO_RATIO = 3f / 4f

private val sports = listOf(
    "football" to Res.string.sport_football,
    "basketball" to Res.string.sport_basketball,
)

@Composable
fun RosterScreen(viewModel: RosterViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.refreshIfStale()
        onStopOrDispose { }
    }

    val roster = state.data?.value
    when {
        roster != null -> RosterContent(roster, state, viewModel::refresh)
        state.loading -> RosterSkeleton()
        else -> ErrorState(viewModel::refresh)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RosterContent(roster: Roster, state: Resource<Roster>, onRefresh: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var openPlayerId by rememberSaveable { mutableStateOf<String?>(null) }
    val pager = rememberPagerState { sports.size }
    val scope = rememberCoroutineScope()
    // The id is the list key, so a duplicate in the source must not get through.
    val players = remember(roster) { roster.players.distinctBy { it.id } }
    val found = remember(players, query) { players.matching(query) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            SearchField(query, { query = it }, Modifier.weight(1f))
            IconButton(onRefresh, enabled = !state.loading) {
                Icon(painterResource(Res.drawable.ic_refresh), stringResource(Res.string.refresh))
            }
        }
        PrimaryTabRow(pager.currentPage) {
            sports.forEachIndexed { index, (sport, label) ->
                // While searching, the counts tell which tab has the matches.
                val count = if (query.isBlank()) "" else " (${found.count { it.sport == sport }})"
                Tab(
                    selected = pager.currentPage == index,
                    onClick = { scope.launch { pager.animateScrollToPage(index) } },
                    text = { Text(stringResource(label) + count) },
                )
            }
        }
        if (state.failed) state.data?.let { OfflineBanner(it.savedAt) }
        PullToRefreshBox(state.loading, onRefresh, Modifier.fillMaxSize()) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                val sport = sports[page].first
                val team = remember(players) { players.filter { it.sport == sport } }
                val shown = remember(found) { found.filter { it.sport == sport } }
                when {
                    team.isEmpty() -> ErrorState(onRefresh)
                    shown.isEmpty() -> MessageState(stringResource(Res.string.roster_no_match))
                    // A new search starts at the top.
                    else -> key(query) { PlayerGrid(team, shown, query.isBlank()) { openPlayerId = it.id } }
                }
            }
        }
    }

    players.find { it.id == openPlayerId }?.let { player ->
        PlayerSheet(player, onDismiss = { openPlayerId = null })
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, modifier: Modifier) = OutlinedTextField(
    value = query,
    onValueChange = onChange,
    modifier = modifier,
    placeholder = { Text(stringResource(Res.string.roster_search)) },
    leadingIcon = { Icon(painterResource(Res.drawable.ic_search), contentDescription = null) },
    trailingIcon = {
        if (query.isNotEmpty()) {
            IconButton(onClick = { onChange("") }) {
                Icon(painterResource(Res.drawable.ic_close), stringResource(Res.string.roster_search_clear))
            }
        }
    },
    singleLine = true,
    shape = MaterialTheme.shapes.extraLarge,
)

@Composable
private fun PlayerGrid(
    team: List<Player>,
    shown: List<Player>,
    showSummary: Boolean,
    onOpen: (Player) -> Unit,
) = LazyVerticalGrid(
    columns = GridCells.Adaptive(CARD_MIN_WIDTH),
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(GAP),
    verticalArrangement = Arrangement.spacedBy(GAP),
) {
    if (showSummary) {
        item(key = "summary", span = { GridItemSpan(maxLineSpan) }) { Summary(team) }
    }
    shown.byPosition().forEach { (position, group) ->
        stickyHeader(key = "header-$position", contentType = "header") {
            Text(
                groupName(position),
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(vertical = 8.dp)
                    .semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        items(group, key = { it.id }, contentType = { "player" }) { PlayerCard(it) { onOpen(it) } }
    }
}

@Composable
private fun Summary(team: List<Player>) = Row(
    Modifier.fillMaxWidth().padding(top = GAP),
    Arrangement.spacedBy(GAP),
) {
    Figure(team.size.toString(), Res.string.roster_count, Modifier.weight(1f))
    Figure("${team.greekPercent()}%", Res.string.roster_greek_share, Modifier.weight(1f))
    team.medianAge()?.let { Figure(it.toString(), Res.string.roster_median_age, Modifier.weight(1f)) }
}

@Composable
private fun Figure(value: String, label: StringResource, modifier: Modifier) = Column(
    modifier.semantics(mergeDescendants = true) {},
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Text(value, style = MaterialTheme.typography.headlineSmall)
    Text(
        stringResource(label),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun PlayerCard(player: Player, onClick: () -> Unit) = Card(
    onClick,
    Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
) {
    Box {
        PlayerPhoto(player, Modifier.fillMaxWidth().aspectRatio(PHOTO_RATIO))
        if (player.photoUrl != null && player.number != null) {
            Surface(
                Modifier.align(Alignment.BottomStart).padding(8.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primary,
            ) {
                Text(
                    player.number.toString(),
                    Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
    Column(Modifier.padding(12.dp)) {
        // Always two lines high, so the cards of a row match.
        Text(
            player.displayName(),
            style = MaterialTheme.typography.titleSmall,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        CardDetail(player.positionText())
        CardDetail(player.nationalityText())
    }
}

@Composable
private fun CardDetail(text: String?) = Text(
    text.orEmpty(),
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
)

@Composable
private fun RosterSkeleton() = LazyVerticalGrid(
    columns = GridCells.Adaptive(CARD_MIN_WIDTH),
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    horizontalArrangement = Arrangement.spacedBy(GAP),
    verticalArrangement = Arrangement.spacedBy(GAP),
    userScrollEnabled = false,
) {
    items(12) { Skeleton(Modifier.fillMaxWidth().aspectRatio(0.6f)) }
}
