@file:OptIn(ExperimentalWasmJsInterop::class)

package com.zachvlat.panapp.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js
import kotlin.time.Clock
import com.zachvlat.panapp.core.calendar.CalendarEvent
import com.zachvlat.panapp.core.calendar.toIcs

@Composable
actual fun rememberShare(onCopied: () -> Unit): (text: String, url: String) -> Unit {
    val copied by rememberUpdatedState(onCopied)
    return remember {
        { text, url -> if (canShare()) share(text, url) { copied() } else copy(url) { copied() } }
    }
}

private fun canShare(): Boolean = js("typeof navigator.share === 'function'")

// AbortError means the user closed the share sheet. Any other failure falls back to copying.
private fun share(text: String, url: String, onCopied: () -> Unit): Unit = js(
    """navigator.share({ title: text, url: url }).catch(function (e) {
        if (e.name !== 'AbortError') return navigator.clipboard.writeText(url).then(function () { onCopied(); });
    }).catch(function (e) { console.warn(e); })""",
)

private fun copy(url: String, onCopied: () -> Unit): Unit = js(
    """navigator.clipboard.writeText(url).then(function () { onCopied(); }).catch(function (e) { console.warn(e); })""",
)

@Composable
actual fun rememberAddToCalendar(): (CalendarEvent) -> Boolean = remember {
    { event ->
        download(event.toIcs(Clock.System.now()), "${event.uid}.ics")
        true
    }
}

private fun download(text: String, fileName: String): Unit = js(
    """(function () {
        var url = URL.createObjectURL(new Blob([text], { type: 'text/calendar;charset=utf-8' }));
        var link = document.createElement('a');
        link.href = url;
        link.download = fileName;
        document.body.appendChild(link);
        link.click();
        link.remove();
        setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
    })()""",
)
