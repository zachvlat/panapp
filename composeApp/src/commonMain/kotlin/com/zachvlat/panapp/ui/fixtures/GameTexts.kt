package com.zachvlat.panapp.ui.fixtures

import androidx.compose.runtime.Composable
import com.zachvlat.panapp.core.calendar.CalendarEvent
import com.zachvlat.panapp.data.model.GAME_MINUTES
import com.zachvlat.panapp.data.model.Game
import com.zachvlat.panapp.resources.*
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

// The generator writes some values in Greek and some in English. A value without a translation is shown as it came.

private val departments = mapOf(
    "football" to Res.string.sport_football,
    "basketball" to Res.string.sport_basketball,
    "amateur" to Res.string.sport_amateur,
)

private val clubs = mapOf("PAE" to Res.string.club_pae, "KAE" to Res.string.club_kae, "AO" to Res.string.club_ao)

private val squads = mapOf("men" to Res.string.squad_men, "women" to Res.string.squad_women)

private val competitions = mapOf("Κύπελλο Ελλάδας" to Res.string.competition_greek_cup)

private val qualifying = Regex("""(\d+)ος προκριματικός γύρος \((\d+)ος αγώνας\)""")
private val playoffs = Regex("""Play-Offs \((\d+)ος αγώνας\)""")

@Composable
fun departmentName(department: String): String = departments[department]?.let { stringResource(it) } ?: department

fun sportIcon(sport: String): DrawableResource =
    if (sport == "basketball") Res.drawable.ic_basketball else Res.drawable.ic_football

@Composable
fun Game.competitionText(): String = competitions[competition]?.let { stringResource(it) } ?: competition

@Composable
fun Game.roundText(): String? {
    val round = round ?: return null
    qualifying.matchEntire(round)?.let { return stringResource(Res.string.round_qualifying, it.groupValues[1], it.groupValues[2]) }
    playoffs.matchEntire(round)?.let { return stringResource(Res.string.round_playoffs, it.groupValues[1]) }
    if (round == "Κανονική σεζόν") return stringResource(Res.string.round_regular_season)
    return round
}

@Composable
fun Game.teamText(): String? {
    val club = club?.let { clubs[it]?.let { name -> stringResource(name) } ?: it }
    val squad = squad?.let { squads[it]?.let { name -> stringResource(name) } ?: it }
    return listOfNotNull(club, squad).joinToString(" · ").ifEmpty { null }
}

/** In playing order: the home side first. */
@Composable
fun Game.matchTitle(): String {
    val us = stringResource(Res.string.team_name)
    return if (home) "$us – $opponent" else "$opponent – $us"
}

fun Game.scoreText(): String? = score?.let { "${it.home} – ${it.away}" }

@Composable
fun Game.timeText(): String =
    if (timeConfirmed) "${start.hour.pad()}:${start.minute.pad()}" else stringResource(Res.string.fixtures_tba)

// On the web, string arrays load asynchronously and are empty on the first frame.
@Composable
fun weekdayShort(date: LocalDate): String =
    stringArrayResource(Res.array.weekdays_short).getOrElse(date.dayOfWeek.ordinal) { "" }

@Composable
fun monthTitle(year: Int, month: Int): String =
    "${stringArrayResource(Res.array.months).getOrElse(month - 1) { "" }} $year"

/** "Σάβ 20/12/2026" */
@Composable
fun longDate(date: LocalDate): String =
    "${weekdayShort(date)} ${date.day.pad()}/${(date.month.ordinal + 1).pad()}/${date.year}"

@Composable
fun Game.calendarEvent(): CalendarEvent = CalendarEvent(
    uid = id,
    title = matchTitle(),
    start = start,
    minutes = GAME_MINUTES,
    allDay = !timeConfirmed,
    location = venue,
    description = listOfNotNull(competitionText(), roundText()).joinToString(" · "),
)

@Composable
fun Game.shareText(): String = listOf(
    matchTitle(),
    "${longDate(start.date)} ${timeText()}",
    competitionText(),
).joinToString(" · ")

private fun Int.pad() = toString().padStart(2, '0')
