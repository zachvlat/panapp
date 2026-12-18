package com.zachvlat.panapp.core.time

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Browsers must load the timezone database before a named zone works. */
internal expect fun loadAthensZone(): TimeZone

val Athens: TimeZone by lazy { loadAthensZone() }

private val dateFormat = LocalDateTime.Format {
    day(); char('/'); monthNumber(); char('/'); year()
}

private val dateTimeFormat = LocalDateTime.Format {
    day(); char('/'); monthNumber(); char('/'); year(); chars(", "); hour(); char(':'); minute()
}

fun Instant.athensDate(): String = dateFormat.format(toLocalDateTime(Athens))

fun Instant.athensDateTime(): String = dateTimeFormat.format(toLocalDateTime(Athens))

sealed interface Age {
    data object JustNow : Age
    data class Minutes(val count: Int) : Age
    data class Hours(val count: Int) : Age
    data class Days(val count: Int) : Age

    /** A week or more: a date says more than a count. */
    data object Old : Age
}

/** Sites sometimes publish a few minutes in the future, which also counts as just now. */
fun Instant.ageAt(now: Instant): Age {
    val age = now - this
    return when {
        age < 1.minutes -> Age.JustNow
        age < 1.hours -> Age.Minutes(age.inWholeMinutes.toInt())
        age < 1.days -> Age.Hours(age.inWholeHours.toInt())
        age < 7.days -> Age.Days(age.inWholeDays.toInt())
        else -> Age.Old
    }
}
