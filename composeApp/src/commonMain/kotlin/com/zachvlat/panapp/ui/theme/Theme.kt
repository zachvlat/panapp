package com.zachvlat.panapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** Material You colors from the wallpaper, or null where the platform has none. */
@Composable
expect fun dynamicColors(dark: Boolean): ColorScheme?

expect val supportsDynamicColors: Boolean

/** What a missing or unsupported choice looks like on this device right now. */
@Composable
fun effectiveTheme(choice: ThemeChoice?): ThemeChoice {
    val system = if (isSystemInDarkTheme()) ThemeChoice.Dark else ThemeChoice.Light
    return choice?.takeIf { it != ThemeChoice.Dynamic || supportsDynamicColors } ?: system
}

@Composable
fun AppTheme(choice: ThemeChoice?, content: @Composable (dark: Boolean) -> Unit) {
    val theme = effectiveTheme(choice)
    val dark = when (theme) {
        ThemeChoice.Light -> false
        ThemeChoice.Dark, ThemeChoice.Amoled -> true
        ThemeChoice.Dynamic -> isSystemInDarkTheme()
    }
    val brandColors = if (dark) DarkColors else LightColors
    val colors = when (theme) {
        ThemeChoice.Amoled -> AmoledColors
        ThemeChoice.Dynamic -> dynamicColors(dark) ?: brandColors
        else -> brandColors
    }
    MaterialTheme(colorScheme = colors, typography = appTypography()) { content(dark) }
}
