package com.zachvlat.panapp.ui.theme

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeChoice { Light, Dark, Amoled, Dynamic }

/** Remembers the theme. Null means the user has not picked one, so the app follows the system. */
class ThemeStore(private val settings: Settings) {
    private val _choice = MutableStateFlow(
        ThemeChoice.entries.find { it.name == settings.getStringOrNull(KEY) },
    )
    val choice: StateFlow<ThemeChoice?> = _choice.asStateFlow()

    fun select(choice: ThemeChoice) {
        settings.putString(KEY, choice.name)
        _choice.value = choice
    }

    private companion object {
        const val KEY = "theme"
    }
}
