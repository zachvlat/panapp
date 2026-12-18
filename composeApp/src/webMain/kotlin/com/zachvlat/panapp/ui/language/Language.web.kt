@file:OptIn(ExperimentalWasmJsInterop::class)

package com.zachvlat.panapp.ui.language

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

// Compose reads navigator.languages at start and again on every languagechange event.
// Deleting our own property uncovers the browser's value.
internal actual fun applyLanguage(tag: String?): Unit = js(
    """{
        if (tag) Object.defineProperty(navigator, 'languages', { value: [tag], configurable: true });
        else delete navigator.languages;
        document.documentElement.lang = /^en\b/i.test(navigator.languages[0] || '') ? 'en' : 'el';
        window.dispatchEvent(new Event('languagechange'));
    }""",
)
