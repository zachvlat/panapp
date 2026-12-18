package com.zachvlat.panapp.data.model

import com.zachvlat.panapp.core.time.Athens
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Generated `assets/games.json`: the file `scripts/build-games.mjs` writes. */
@Serializable
data class Fixtures(
    val season: String? = null,
    val generatedAt: Instant? = null,
    val sources: List<FixtureSource> = emptyList(),
    val games: List<Game> = emptyList(),
)

@Serializable
data class FixtureSource(val id: String, val name: String = id, val ok: Boolean = true)

/** Goals or points of the home and away side, in that order (not ours first). */
@Serializable
data class Score(val home: Int, val away: Int)

@Serializable
data class GameSourceLink(val id: String? = null, val url: String? = null)

/**
 * Text fields stay strings, so a value the generator adds later does not break the app.
 *
 * @property start Athens wall-clock time, without an offset
 * @property home Panathinaikos plays at home
 * @property conflict the date is provisional (the sources disagree or it clashes with another game)
 */
@Serializable
data class Game(
    val id: String,
    val order: Int = 0,
    val department: String = "",
    val sport: String = "",
    val squad: String? = null,
    val club: String? = null,
    val competition: String = "",
    val round: String? = null,
    val home: Boolean = true,
    val opponent: String = "",
    val venue: String? = null,
    val start: LocalDateTime,
    val timeConfirmed: Boolean = true,
    val status: String = "scheduled",
    val score: Score? = null,
    val conflict: Boolean = false,
    val source: GameSourceLink? = null,
)

/** Calendar entries assume this length; the file has no duration (MIGRATION.md D6). */
const val GAME_MINUTES = 120

val Game.date: LocalDate get() = start.date

val Game.startsAt: Instant get() = start.toInstant(Athens)

/**
 * The generator cannot score every past game (MIGRATION.md §2.4), so the date decides too.
 * A game without a confirmed time counts as past from the next day.
 */
fun Game.isPast(now: Instant): Boolean = when {
    status == "played" || score != null -> true
    timeConfirmed -> now >= startsAt + GAME_MINUTES.minutes
    else -> now.toLocalDateTime(Athens).date > date
}

/** Departments in menu order. The amateur one only appears once the file has such games (D8). */
val DEPARTMENTS = listOf("football", "basketball", "amateur")

fun List<Game>.sorted(): List<Game> = sortedWith(compareBy({ it.start }, { it.order }))

fun List<Game>.inDepartment(department: String?): List<Game> =
    if (department == null) this else filter { it.department == department }

fun List<Game>.upcoming(now: Instant): List<Game> = filterNot { it.isPast(now) }

/** The first game after [day], for a day without games. */
fun List<Game>.nextAfter(day: LocalDate): Game? = sorted().firstOrNull { it.date > day }

/** Monday-first weeks covering [month]'s days; null pads the days of other months. */
fun monthGrid(year: Int, month: Int): List<List<LocalDate?>> {
    val first = LocalDate(year, month, 1)
    val days = generateSequence(first) { it.plus(DatePeriod(days = 1)) }.takeWhile { it.month == first.month }.toList()
    val cells = List<LocalDate?>(first.dayOfWeek.ordinal) { null } + days
    return cells.chunked(7).map { it + List(7 - it.size) { null } }
}
