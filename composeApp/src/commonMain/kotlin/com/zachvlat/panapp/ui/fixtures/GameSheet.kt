package com.zachvlat.panapp.ui.fixtures

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zachvlat.panapp.data.model.Game
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.add_to_calendar
import com.zachvlat.panapp.resources.fixtures_away
import com.zachvlat.panapp.resources.fixtures_home
import com.zachvlat.panapp.resources.fixtures_provisional
import com.zachvlat.panapp.resources.fixtures_time_tba
import com.zachvlat.panapp.resources.game_competition
import com.zachvlat.panapp.resources.game_date
import com.zachvlat.panapp.resources.game_ground
import com.zachvlat.panapp.resources.game_round
import com.zachvlat.panapp.resources.game_team
import com.zachvlat.panapp.resources.game_time
import com.zachvlat.panapp.resources.game_venue
import com.zachvlat.panapp.resources.ic_event
import com.zachvlat.panapp.resources.ic_open_in_new
import com.zachvlat.panapp.resources.ic_place
import com.zachvlat.panapp.resources.ic_share
import com.zachvlat.panapp.resources.open_map
import com.zachvlat.panapp.resources.open_match_page
import com.zachvlat.panapp.resources.share
import com.zachvlat.panapp.ui.components.Fact
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// Only Gazzetta links lead to a page for people; the other sources link to their JSON API.
private const val SOURCE_WITH_PAGE = "gazzetta-gr"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GameSheet(
    game: Game,
    past: Boolean,
    onAddToCalendar: (Game) -> Unit,
    onShare: (Game) -> Unit,
    onDismiss: () -> Unit,
) = ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
) {
    val uriHandler = LocalUriHandler.current
    val open: (String) -> Unit = {
        try {
            uriHandler.openUri(it)
        } catch (_: IllegalArgumentException) { // No browser on this device
        }
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painterResource(sportIcon(game.sport)),
            departmentName(game.department),
            Modifier.size(32.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            game.matchTitle(),
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        game.scoreText()?.let { Text(it, style = MaterialTheme.typography.displaySmall) }
        if (game.conflict) {
            ProvisionalBadge(Modifier.padding(top = 8.dp))
        }
        Column(Modifier.padding(top = 8.dp)) {
            Fact(Res.string.game_date, longDate(game.start.date))
            Fact(Res.string.game_time, if (game.timeConfirmed) game.timeText() else stringResource(Res.string.fixtures_time_tba))
            Fact(Res.string.game_competition, game.competitionText())
            Fact(Res.string.game_round, game.roundText())
            Fact(Res.string.game_team, game.teamText())
            Fact(Res.string.game_ground, stringResource(if (game.home) Res.string.fixtures_home else Res.string.fixtures_away))
            Fact(Res.string.game_venue, game.venue)
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            if (!past) Action(Res.drawable.ic_event, Res.string.add_to_calendar) { onAddToCalendar(game) }
            Action(Res.drawable.ic_share, Res.string.share) { onShare(game) }
            game.venue?.let { venue ->
                Action(Res.drawable.ic_place, Res.string.open_map) { open(mapsUrl(venue)) }
            }
            game.source?.url?.takeIf { game.source.id == SOURCE_WITH_PAGE }?.let { url ->
                Action(Res.drawable.ic_open_in_new, Res.string.open_match_page) { open(url) }
            }
        }
    }
}

@Composable
private fun Action(icon: DrawableResource, label: StringResource, onClick: () -> Unit) = AssistChip(
    onClick = onClick,
    label = { Text(stringResource(label)) },
    leadingIcon = { Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp)) },
)

@Composable
fun ProvisionalBadge(modifier: Modifier = Modifier) = Text(
    stringResource(Res.string.fixtures_provisional),
    modifier,
    style = MaterialTheme.typography.labelMedium,
    color = MaterialTheme.colorScheme.tertiary,
)

private fun mapsUrl(venue: String) = "https://www.google.com/maps/search/?api=1&query=" + encodeQuery(venue)

/** Percent-encodes UTF-8 bytes, as a URL query needs for Greek text. */
internal fun encodeQuery(text: String): String = buildString {
    for (byte in text.encodeToByteArray()) {
        val b = byte.toInt() and 0xFF
        val c = b.toChar()
        if (c.isLetterOrDigit() && b < 0x80 || c in "-_.~") append(c) else append('%' + b.toString(16).uppercase().padStart(2, '0'))
    }
}
