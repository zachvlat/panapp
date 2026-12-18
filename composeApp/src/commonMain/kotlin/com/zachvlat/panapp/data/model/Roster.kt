package com.zachvlat.panapp.data.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** Generated `assets/roster.json`. A sport whose source is down keeps its previous players. */
@Serializable
data class Roster(val players: List<Player>)

/**
 * @property nameEl the name in Greek letters, when the proxy knows it
 * @property sport "football" or "basketball"
 * @property position GK, DF, MF or FW in football; G, F or C in basketball
 * @property positionDetail the position as the source spells it
 * @property nationality country name in English
 * @property contractEnds yyyy-MM-dd
 */
@Serializable
data class Player(
    val id: String,
    val sport: String,
    val name: String,
    val nameEl: String? = null,
    val number: Int? = null,
    val position: String? = null,
    val positionDetail: String? = null,
    val nationality: String? = null,
    val isGreek: Boolean = false,
    val age: Int? = null,
    val heightCm: Int? = null,
    val foot: String? = null,
    val marketValue: String? = null,
    val contractEnds: String? = null,
    val photoUrl: String? = null,
)

private val POSITION_ORDER = listOf("GK", "DF", "MF", "FW", "G", "F", "C")

/** Players by position, from the back of the team to the front. Unknown positions come last. */
fun List<Player>.byPosition(): List<Pair<String?, List<Player>>> =
    groupBy { player -> player.position.takeIf { it in POSITION_ORDER } }
        .toList()
        .sortedBy { (position, _) -> if (position == null) Int.MAX_VALUE else POSITION_ORDER.indexOf(position) }

/** Matches the start of the shirt number, or any part of the name in Latin or Greek letters, accents or not. */
fun List<Player>.matching(query: String): List<Player> {
    val text = query.trim()
    return when {
        text.isEmpty() -> this
        text.all { it.isDigit() } -> filter { it.number?.toString()?.startsWith(text) == true }
        hasGreekLetters(text) -> matchingGreek(text) { it.plainName() }
        else -> filter { it.name.contains(text, ignoreCase = true) || it.plainName().contains(text, ignoreCase = true) }
    }
}

/** The id ends with the name in plain letters, e.g. "football-1-inaki-pena". */
private fun Player.plainName() = id.removePrefix("$sport-").replace('-', ' ')

fun List<Player>.greekPercent(): Int =
    if (isEmpty()) 0 else (count { it.isGreek } * 100.0 / size).roundToInt()

/** Rounded to whole years. */
fun List<Player>.medianAge(): Int? {
    val ages = mapNotNull { it.age }.sorted()
    if (ages.isEmpty()) return null
    return ((ages[(ages.size - 1) / 2] + ages[ages.size / 2]) / 2.0).roundToInt()
}
