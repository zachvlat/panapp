package com.zachvlat.panapp.core.calendar

import com.zachvlat.panapp.core.time.Athens
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * One entry for the device calendar.
 *
 * @property start Athens wall-clock time
 * @property allDay the time is not known yet, so the entry covers the whole day
 */
data class CalendarEvent(
    val uid: String,
    val title: String,
    val start: LocalDateTime,
    val minutes: Int,
    val allDay: Boolean,
    val location: String? = null,
    val description: String? = null,
) {
    val startsAt: Instant get() = start.toInstant(Athens)

    val endsAt: Instant get() = startsAt + minutes.minutes

    /** Calendars store all-day entries at UTC midnight. */
    val allDayStartUtc: Instant get() = start.date.atStartOfDayIn(TimeZone.UTC)

    val allDayEndUtc: Instant get() = start.date.plus(DatePeriod(days = 1)).atStartOfDayIn(TimeZone.UTC)
}

/** A one-event iCalendar file (RFC 5545) in Athens time, for browsers. */
fun CalendarEvent.toIcs(now: Instant): String {
    val lines = buildList {
        add("BEGIN:VCALENDAR")
        add("VERSION:2.0")
        add("PRODID:-//Green Portal//Fixtures//EL")
        add("CALSCALE:GREGORIAN")
        add("METHOD:PUBLISH")
        addAll(ATHENS_VTIMEZONE)
        add("BEGIN:VEVENT")
        add("UID:${escape(uid)}@green-portal")
        add("DTSTAMP:${now.toLocalDateTime(TimeZone.UTC).icsDateTime()}Z")
        if (allDay) {
            add("DTSTART;VALUE=DATE:${start.date.icsDate()}")
            add("DTEND;VALUE=DATE:${start.date.plus(DatePeriod(days = 1)).icsDate()}")
        } else {
            add("DTSTART;TZID=Europe/Athens:${start.icsDateTime()}")
            add("DTEND;TZID=Europe/Athens:${endsAt.toLocalDateTime(Athens).icsDateTime()}")
        }
        add("SUMMARY:${escape(title)}")
        location?.let { add("LOCATION:${escape(it)}") }
        description?.let { add("DESCRIPTION:${escape(it)}") }
        add("END:VEVENT")
        add("END:VCALENDAR")
    }
    return lines.joinToString("") { fold(it) + "\r\n" }
}

// Greece has followed the EU summer-time rule since 1981.
private val ATHENS_VTIMEZONE = listOf(
    "BEGIN:VTIMEZONE",
    "TZID:Europe/Athens",
    "BEGIN:DAYLIGHT",
    "TZOFFSETFROM:+0200",
    "TZOFFSETTO:+0300",
    "TZNAME:EEST",
    "DTSTART:19810329T030000",
    "RRULE:FREQ=YEARLY;BYMONTH=3;BYDAY=-1SU",
    "END:DAYLIGHT",
    "BEGIN:STANDARD",
    "TZOFFSETFROM:+0300",
    "TZOFFSETTO:+0200",
    "TZNAME:EET",
    "DTSTART:19811025T040000",
    "RRULE:FREQ=YEARLY;BYMONTH=10;BYDAY=-1SU",
    "END:STANDARD",
    "END:VTIMEZONE",
)

private fun Int.pad(length: Int) = toString().padStart(length, '0')

private fun LocalDate.icsDate() = year.pad(4) + month.ordinal.plus(1).pad(2) + day.pad(2)

private fun LocalDateTime.icsDateTime() = date.icsDate() + "T" + hour.pad(2) + minute.pad(2) + second.pad(2)

private fun escape(text: String) = text
    .replace("\\", "\\\\")
    .replace(";", "\\;")
    .replace(",", "\\,")
    .replace("\r\n", "\\n")
    .replace("\n", "\\n")

/** Lines longer than 75 bytes continue on the next line after a space, never inside a character. */
internal fun fold(line: String): String {
    val out = StringBuilder()
    var bytes = 0
    var i = 0
    while (i < line.length) {
        val length = if (line[i].isHighSurrogate() && i + 1 < line.length) 2 else 1
        val char = line.substring(i, i + length)
        val size = char.encodeToByteArray().size
        if (bytes + size > 75) {
            out.append("\r\n ")
            bytes = 1
        }
        out.append(char)
        bytes += size
        i += length
    }
    return out.toString()
}
