package com.zachvlat.panapp.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val Shamrock = Color(0xFF00793F)

internal val LightColors = lightColorScheme(
    primary = Shamrock,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF00210D),
    inversePrimary = Color(0xFF66BB6A),
    secondary = Color(0xFF3F6B45),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFEBD0),
    onSecondaryContainer = Color(0xFF0B2010),
    tertiary = Color(0xFF35684B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB8EFCB),
    onTertiaryContainer = Color(0xFF002111),
    background = Color(0xFFF6FBF3),
    onBackground = Color(0xFF181D17),
    surface = Color(0xFFF6FBF3),
    onSurface = Color(0xFF181D17),
    surfaceVariant = Color(0xFFDCE5D8),
    onSurfaceVariant = Color(0xFF414941),
    surfaceTint = Shamrock,
    inverseSurface = Color(0xFF2D322B),
    inverseOnSurface = Color(0xFFEDF2EA),
    outline = Color(0xFF717970),
    outlineVariant = Color(0xFFC1C9BE),
    surfaceBright = Color(0xFFF6FBF3),
    surfaceDim = Color(0xFFD6DCD3),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F5ED),
    surfaceContainer = Color(0xFFEAF0E7),
    surfaceContainerHigh = Color(0xFFE5EAE2),
    surfaceContainerHighest = Color(0xFFDFE4DC),
)

/** The Expo app's palette: primary, secondary, tertiary, background and cards are its exact colors. */
internal val DarkColors = darkColorScheme(
    primary = Color(0xFF66BB6A),
    onPrimary = Color(0xFF00390F),
    primaryContainer = Color(0xFF1D5E38),
    onPrimaryContainer = Color(0xFFC8E6C9),
    inversePrimary = Shamrock,
    secondary = Color(0xFFA5D6A7),
    onSecondary = Color(0xFF0F3816),
    secondaryContainer = Color(0xFF2E5A26),
    onSecondaryContainer = Color(0xFFC8E6C9),
    tertiary = Color(0xFFC8E6C9),
    onTertiary = Color(0xFF1B3A1E),
    tertiaryContainer = Color(0xFF35513A),
    onTertiaryContainer = Color(0xFFD7F5DA),
    background = Color(0xFF162211),
    onBackground = Color.White,
    surface = Color(0xFF162211),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF3A4A36),
    onSurfaceVariant = Color(0xFFC2CDBD),
    surfaceTint = Color(0xFF66BB6A),
    inverseSurface = Color(0xFFE1E8DC),
    inverseOnSurface = Color(0xFF263023),
    outline = Color(0xFF8C9887),
    outlineVariant = Color(0xFF42513D),
    surfaceBright = Color(0xFF3B4D36),
    surfaceDim = Color(0xFF162211),
    surfaceContainerLowest = Color(0xFF10190C),
    surfaceContainerLow = Color(0xFF1A2915),
    surfaceContainer = Color(0xFF1E2F1A),
    surfaceContainerHigh = Color(0xFF25381F),
    surfaceContainerHighest = Color(0xFF2E4328),
)

internal val AmoledColors = DarkColors.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceBright = Color(0xFF2B3826),
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0F08),
    surfaceContainer = Color(0xFF0F170C),
    surfaceContainerHigh = Color(0xFF172113),
    surfaceContainerHighest = Color(0xFF1F2B1A),
)
