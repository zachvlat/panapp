package com.zachvlat.panapp.ui.language

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Language(val tag: String) { Greek("el"), English("en") }

/** Remembers the language. Null means automatic: the language of the phone or browser. */
class LanguageStore(private val settings: Settings) {
    private val _choice = MutableStateFlow(
        Language.entries.find { it.tag == settings.getStringOrNull(KEY) },
    )
    val choice: StateFlow<Language?> = _choice.asStateFlow()

    fun select(choice: Language?) {
        if (choice == null) settings.remove(KEY) else settings.putString(KEY, choice.tag)
        _choice.value = choice
    }

    private companion object {
        const val KEY = "language"
    }
}

/** Makes [tag] the language that string resources use, or the system's language again when null. */
internal expect fun applyLanguage(tag: String?)

private val LocalLanguageChoice = staticCompositionLocalOf<Language?> { null }

/**
 * String resources do not notice a language change by themselves. A static composition local
 * redraws everything below it, and unlike `key` it keeps the open screen and its state.
 */
@Composable
fun AppLanguage(choice: Language?, content: @Composable () -> Unit) {
    remember(choice) { applyLanguage(choice?.tag) }
    CompositionLocalProvider(LocalLanguageChoice provides choice, content = content)
}
