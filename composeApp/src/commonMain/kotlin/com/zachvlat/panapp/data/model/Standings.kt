package com.zachvlat.panapp.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One table per sport, keyed by the id used in the UI. */
@Serializable
data class Standings(val leagues: List<LeagueStandings> = emptyList())

@Serializable
data class LeagueStandings(val id: String, val rows: List<StandingRow> = emptyList())

@Serializable
data class StandingRow(
    val rank: Int,
    val team: String,
    val played: Int? = null,
    val wins: Int? = null,
    val draws: Int? = null,
    val losses: Int? = null,
    val points: Int? = null,
    val ours: Boolean = false,
)

/** The Gazzetta feed is an array with one element. */
@Serializable
data class StandingsFeed(val body: StandingsBody)

@Serializable
data class StandingsBody(val participant: List<StandingParticipant> = emptyList())

@Serializable
data class StandingParticipant(
    @SerialName("team_name") val teamName: String,
    val rank: Int,
    val columns: List<StandingColumn> = emptyList(),
)

/** The feed repeats every key in capital letters; AppJson ignores those unknown copies. */
@Serializable
data class StandingColumn(
    val mp: Int? = null,
    val won: Int? = null,
    val draw: Int? = null,
    val lost: Int? = null,
    val pts: Int? = null,
)
