package com.zachvlat.panapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.zachvlat.panapp.ui.language.AppLanguage
import com.zachvlat.panapp.ui.language.LanguageStore
import com.zachvlat.panapp.ui.shell.AppShell
import com.zachvlat.panapp.ui.theme.AppTheme
import com.zachvlat.panapp.ui.theme.ThemeStore
import org.koin.compose.koinInject

/**
 * @param onNavReady runs once the navigation graph exists; the web build binds browser history here
 */
@Composable
fun App(
    onDarkThemeChange: (Boolean) -> Unit = {},
    onNavReady: suspend (NavController) -> Unit = {},
) {
    val themeStore = koinInject<ThemeStore>()
    val languageStore = koinInject<LanguageStore>()
    val theme by themeStore.choice.collectAsStateWithLifecycle()
    val language by languageStore.choice.collectAsStateWithLifecycle()

    AppLanguage(language) {
        AppTheme(theme) { dark ->
            LaunchedEffect(dark) { onDarkThemeChange(dark) }
            AppShell(onNavReady)
        }
    }
}
