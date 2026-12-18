package com.zachvlat.panapp.ui.roster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zachvlat.panapp.data.model.Player
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.player_age
import com.zachvlat.panapp.resources.player_contract
import com.zachvlat.panapp.resources.player_foot
import com.zachvlat.panapp.resources.player_height
import com.zachvlat.panapp.resources.player_height_cm
import com.zachvlat.panapp.resources.player_nationality
import com.zachvlat.panapp.resources.player_number
import com.zachvlat.panapp.resources.player_position
import com.zachvlat.panapp.resources.player_value
import com.zachvlat.panapp.ui.components.Fact
import com.zachvlat.panapp.ui.components.NetworkImage
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSheet(player: Player, onDismiss: () -> Unit) = ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PlayerPhoto(player, Modifier.size(width = 120.dp, height = 160.dp).clip(MaterialTheme.shapes.medium))
        Text(
            player.displayName(),
            Modifier.padding(top = 16.dp, bottom = 8.dp),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Fact(Res.string.player_number, player.number?.toString())
        Fact(Res.string.player_position, player.positionText())
        Fact(Res.string.player_nationality, player.nationalityText())
        Fact(Res.string.player_age, player.age?.toString())
        Fact(Res.string.player_height, player.heightCm?.let { stringResource(Res.string.player_height_cm, it) })
        Fact(Res.string.player_foot, player.footText())
        Fact(Res.string.player_value, player.marketValue)
        Fact(Res.string.player_contract, player.contractEnds?.split('-')?.reversed()?.joinToString("/"))
    }
}

/** The basketball source has no photos, so those players get their shirt number instead. */
@Composable
fun PlayerPhoto(player: Player, modifier: Modifier) {
    if (player.photoUrl != null || player.number == null) {
        NetworkImage(player.photoUrl, null, modifier)
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.primaryContainer), Alignment.Center) {
            Text(
                player.number.toString(),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
