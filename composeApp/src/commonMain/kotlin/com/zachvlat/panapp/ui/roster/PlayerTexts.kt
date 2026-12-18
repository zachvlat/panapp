package com.zachvlat.panapp.ui.roster

import androidx.compose.runtime.Composable
import com.zachvlat.panapp.data.model.Player
import com.zachvlat.panapp.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// The sources write in English. A value we have no translation for is shown as it came.

private val groups = mapOf(
    "GK" to Res.string.group_goalkeepers,
    "DF" to Res.string.group_defenders,
    "MF" to Res.string.group_midfielders,
    "FW" to Res.string.group_attackers,
    "G" to Res.string.group_guards,
    "F" to Res.string.group_forwards,
    "C" to Res.string.group_centers,
)

private val positions = mapOf(
    "Goalkeeper" to Res.string.position_goalkeeper,
    "Centre-Back" to Res.string.position_centre_back,
    "Left-Back" to Res.string.position_left_back,
    "Right-Back" to Res.string.position_right_back,
    "Defensive Midfield" to Res.string.position_defensive_midfield,
    "Central Midfield" to Res.string.position_central_midfield,
    "Left Midfield" to Res.string.position_left_midfield,
    "Right Midfield" to Res.string.position_right_midfield,
    "Attacking Midfield" to Res.string.position_attacking_midfield,
    "Left Winger" to Res.string.position_left_winger,
    "Right Winger" to Res.string.position_right_winger,
    "Centre-Forward" to Res.string.position_centre_forward,
    "G" to Res.string.position_guard,
    "F" to Res.string.position_forward,
    "PF" to Res.string.position_power_forward,
    "C" to Res.string.position_center,
    "F/C" to Res.string.position_forward_center,
)

private val feet = mapOf(
    "right" to Res.string.foot_right,
    "left" to Res.string.foot_left,
    "both" to Res.string.foot_both,
)

private val countries = mapOf(
    "Argentina" to Res.string.country_argentina,
    "Croatia" to Res.string.country_croatia,
    "Denmark" to Res.string.country_denmark,
    "France" to Res.string.country_france,
    "Germany" to Res.string.country_germany,
    "Greece" to Res.string.country_greece,
    "Iceland" to Res.string.country_iceland,
    "Italy" to Res.string.country_italy,
    "Morocco" to Res.string.country_morocco,
    "Netherlands" to Res.string.country_netherlands,
    "Nigeria" to Res.string.country_nigeria,
    "North Macedonia" to Res.string.country_north_macedonia,
    "Spain" to Res.string.country_spain,
    "Trinidad and Tobago" to Res.string.country_trinidad_and_tobago,
    "United States" to Res.string.country_united_states,
    "Uruguay" to Res.string.country_uruguay,
    "Zambia" to Res.string.country_zambia,
)

@Composable
fun Player.displayName(): String =
    nameEl?.takeIf { stringResource(Res.string.language_tag) == "el" } ?: name

@Composable
fun groupName(position: String?): String = stringResource(groups[position] ?: Res.string.group_other)

@Composable
fun Player.positionText(): String? = positionDetail?.translated(positions)

@Composable
fun Player.nationalityText(): String? = nationality?.translated(countries)

@Composable
fun Player.footText(): String? = foot?.translated(feet)

@Composable
private fun String.translated(names: Map<String, StringResource>): String =
    names[this]?.let { stringResource(it) } ?: this
