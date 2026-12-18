package com.zachvlat.panapp.core.time

import kotlinx.datetime.TimeZone

internal actual fun loadAthensZone(): TimeZone = TimeZone.of("Europe/Athens")
