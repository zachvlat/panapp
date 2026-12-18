package com.zachvlat.panapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.noto_sans_bold
import com.zachvlat.panapp.resources.noto_sans_medium
import com.zachvlat.panapp.resources.noto_sans_regular
import org.jetbrains.compose.resources.Font

/** Bundled because the web canvas has no system fonts, so Greek would render as boxes. */
@Composable
internal fun appTypography(): Typography {
    val family = FontFamily(
        Font(Res.font.noto_sans_regular, FontWeight.Normal),
        Font(Res.font.noto_sans_medium, FontWeight.Medium),
        Font(Res.font.noto_sans_bold, FontWeight.Bold),
    )
    return remember(family) {
        with(Typography()) {
            copy(
                displayLarge = displayLarge.copy(fontFamily = family),
                displayMedium = displayMedium.copy(fontFamily = family),
                displaySmall = displaySmall.copy(fontFamily = family),
                headlineLarge = headlineLarge.copy(fontFamily = family),
                headlineMedium = headlineMedium.copy(fontFamily = family),
                headlineSmall = headlineSmall.copy(fontFamily = family),
                titleLarge = titleLarge.copy(fontFamily = family),
                titleMedium = titleMedium.copy(fontFamily = family),
                titleSmall = titleSmall.copy(fontFamily = family),
                bodyLarge = bodyLarge.copy(fontFamily = family),
                bodyMedium = bodyMedium.copy(fontFamily = family),
                bodySmall = bodySmall.copy(fontFamily = family),
                labelLarge = labelLarge.copy(fontFamily = family),
                labelMedium = labelMedium.copy(fontFamily = family),
                labelSmall = labelSmall.copy(fontFamily = family),
            )
        }
    }
}
