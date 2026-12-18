package com.zachvlat.panapp.data.model

private const val GREEK = "αβγδεζηθικλμνξοπρσςτυφχψωάέήίόύώϊϋΐΰ"
private val LATIN = listOf(
    "a", "v", "g", "d", "e", "z", "i", "t", "i", "k", "l", "m", "n", "ks", "o", "p", "r", "s", "s", "t", "y", "f", "h",
    "ps", "o", "a", "e", "i", "i", "o", "y", "o", "i", "y", "i", "y",
)

/** Applied in order to both alphabets, until each spelling of a name gives the same letters. */
private val SOUND_RULES = listOf(
    "ch" to "h", "ph" to "f", "th" to "t",
    "c(?=[eiy])" to "s", "[cq]" to "k",
    "m[pb]" to "b", "n[td]" to "d", "g[kg]" to "g",
    "ou" to "o", "[uw]" to "o", "[yj]" to "i",
    "x" to "ks", "z" to "s", "f" to "v",
    "(.)\\1+" to "$1",
).map { (pattern, replacement) -> Regex(pattern) to replacement }

internal fun hasGreekLetters(text: String): Boolean = text.lowercase().any { it in GREEK }

/**
 * Finds names in Latin letters from a query in Greek letters. Words may come in any order.
 * @param plainName the name in unaccented lowercase Latin letters
 */
internal fun List<Player>.matchingGreek(query: String, plainName: (Player) -> String): List<Player> {
    val names = map { player ->
        // The Greek name covers spellings the rules cannot guess, e.g. Nunn, Ναν.
        "${plainName(player)} ${player.nameEl.orEmpty()}".soundKeys().joinToString(" ")
    }

    fun find(text: String): List<Player> {
        val words = text.soundKeys()
        if (words.isEmpty()) return emptyList()
        return filterIndexed { i, _ -> words.all { it in names[i] } }
    }
    // "Κωνσταν" may be on its way to "Κωνσταντίνος", where ντ is one sound.
    return find(query).ifEmpty { if (query.last().lowercaseChar() in "μνγ") find(query.dropLast(1)) else emptyList() }
}

private fun String.soundKeys() = split(' ', '-').map(::soundKey).filter { it.isNotEmpty() }

private fun soundKey(word: String): String {
    val greek = word.lowercase().filterNot { it in '̀'..'ͯ' }
    val latin = buildString {
        greek.forEachIndexed { i, c ->
            val index = GREEK.indexOf(c)
            when {
                index < 0 -> append(c)
                c in "υύ" && i > 0 && greek[i - 1] in "αε" -> append('v')
                c in "υύ" && i > 0 && greek[i - 1] == 'ο' -> append('u')
                else -> append(LATIN[index])
            }
        }
    }
    return SOUND_RULES.fold(latin) { text, (pattern, replacement) -> text.replace(pattern, replacement) }
}
