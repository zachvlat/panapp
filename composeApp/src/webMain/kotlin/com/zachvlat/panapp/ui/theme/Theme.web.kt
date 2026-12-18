package com.zachvlat.panapp.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

actual val supportsDynamicColors: Boolean = false

@Composable
actual fun dynamicColors(dark: Boolean): ColorScheme? = null
