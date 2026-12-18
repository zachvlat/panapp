@file:OptIn(ExperimentalWasmJsInterop::class)

package com.zachvlat.panapp.core.time

import kotlinx.datetime.TimeZone
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsModule

@JsModule("@js-joda/timezone")
private external object TimeZoneDatabase : JsAny

internal actual fun loadAthensZone(): TimeZone {
    @Suppress("UNUSED_VARIABLE", "unused")
    val loaded = TimeZoneDatabase // Using it is what pulls the data into the bundle
    return TimeZone.of("Europe/Athens")
}
