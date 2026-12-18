package com.zachvlat.panapp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import androidx.navigation.ExperimentalBrowserHistoryApi
import androidx.navigation.NavController
import androidx.navigation.bindToBrowserNavigation
import com.zachvlat.panapp.core.network.ApiConfig
import com.zachvlat.panapp.di.initKoin
import com.zachvlat.panapp.ui.shell.Section
import kotlinx.browser.window
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin(ApiConfig("https://raw.githubusercontent.com/zachvlat/panapp/master/assets"))
    ComposeViewport { App(onNavReady = ::bindAddressBar) }
}

/** Opens the section in the address, then keeps the address and back/forward in step with the app. */
@OptIn(ExperimentalBrowserHistoryApi::class, ExperimentalWasmJsInterop::class)
private suspend fun bindAddressBar(navController: NavController) {
    val section = Section.fromPath(window.location.pathname)
    if (section != Section.Home) navController.navigate(section.route)

    // The library appends each path to the address it finds at this point, so start from the root.
    window.history.replaceState(null, "", "/")
    navController.bindToBrowserNavigation { entry -> Section.of(entry.destination).path.drop(1) }
}