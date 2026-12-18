package com.zachvlat.panapp.ui.standings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.data.model.LeagueStandings
import com.zachvlat.panapp.data.model.StandingRow
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.standings_basketball
import com.zachvlat.panapp.resources.standings_draws
import com.zachvlat.panapp.resources.standings_empty
import com.zachvlat.panapp.resources.standings_football
import com.zachvlat.panapp.resources.standings_losses
import com.zachvlat.panapp.resources.standings_played
import com.zachvlat.panapp.resources.standings_points
import com.zachvlat.panapp.resources.standings_rank
import com.zachvlat.panapp.resources.standings_team
import com.zachvlat.panapp.resources.standings_wins
import com.zachvlat.panapp.ui.components.ErrorState
import com.zachvlat.panapp.ui.components.MessageState
import com.zachvlat.panapp.ui.components.OfflineBanner
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun StandingsScreen(viewModel: StandingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf("football") }
    LifecycleStartEffect(viewModel) {
        viewModel.refreshIfStale()
        onStopOrDispose { }
    }

    Box(Modifier.fillMaxSize()) {
        val saved = state.data
        when {
            saved == null && state.loading ->
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            saved == null ->
                ErrorState(viewModel::refresh, Modifier.align(Alignment.Center))
            else -> {
                Column(Modifier.fillMaxSize()) {
                    if (state.failed) OfflineBanner(saved.savedAt)
                    Row(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selected == "football",
                            onClick = { selected = "football" },
                            label = { Text(stringResource(Res.string.standings_football)) },
                        )
                        FilterChip(
                            selected = selected == "basketball",
                            onClick = { selected = "basketball" },
                            label = { Text(stringResource(Res.string.standings_basketball)) },
                        )
                    }
                    val league = saved.value.leagues.firstOrNull { it.id == selected }
                        ?: saved.value.leagues.firstOrNull()
                    if (league?.rows.isNullOrEmpty()) {
                        MessageState(stringResource(Res.string.standings_empty))
                    } else {
                        StandingTable(league!!)
                    }
                }
            }
        }
    }
}

@Composable
private fun StandingTable(league: LeagueStandings) {
    val football = league.id == "football"
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item { TableLine(football, header = true) }
        items(league.rows, key = { "${it.rank}-${it.team}" }) { row -> TableLine(football, row = row) }
    }
}

@Composable
private fun TableLine(football: Boolean, header: Boolean = false, row: StandingRow? = null) {
    val color = when {
        header -> MaterialTheme.colorScheme.secondaryContainer
        row?.ours == true -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    Surface(Modifier.fillMaxWidth(), color = color) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Cell(stringResource(Res.string.standings_rank), if (header) null else row?.rank?.toString(), Modifier.width(32.dp), showValue = !header)
            Cell(stringResource(Res.string.standings_team), if (header) null else row?.team, Modifier.weight(1f), showValue = !header)
            Cell(stringResource(Res.string.standings_played), if (header) null else row?.played?.toString(), Modifier.width(38.dp), showValue = !header)
            Cell(stringResource(Res.string.standings_wins), if (header) null else row?.wins?.toString(), Modifier.width(38.dp), showValue = !header)
            if (football) {
                Cell(stringResource(Res.string.standings_draws), if (header) null else row?.draws?.toString(), Modifier.width(38.dp), showValue = !header)
            }
            Cell(stringResource(Res.string.standings_losses), if (header) null else row?.losses?.toString(), Modifier.width(38.dp), showValue = !header)
            if (football) {
                Cell(
                    stringResource(Res.string.standings_points),
                    if (header) null else row?.points?.toString(),
                    Modifier.width(38.dp),
                    bold = true,
                    showValue = !header,
                )
            }
        }
    }
}

@Composable
private fun Cell(
    label: String,
    value: String?,
    modifier: Modifier,
    bold: Boolean = false,
    showValue: Boolean = true,
) = Column(modifier) {
    Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
    if (showValue) {
        Text(
            value ?: "–",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
