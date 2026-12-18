package com.zachvlat.panapp.core.platform

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.zachvlat.panapp.core.calendar.CalendarEvent

@Composable
actual fun rememberShare(onCopied: () -> Unit): (text: String, url: String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text, url ->
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, text)
                .putExtra(Intent.EXTRA_TEXT, "$text\n$url")
            context.startActivity(Intent.createChooser(send, null))
        }
    }
}

@Composable
actual fun rememberAddToCalendar(): (CalendarEvent) -> Boolean {
    val context = LocalContext.current
    return remember(context) {
        { event ->
            val begin = if (event.allDay) event.allDayStartUtc else event.startsAt
            val end = if (event.allDay) event.allDayEndUtc else event.endsAt
            val insert = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin.toEpochMilliseconds())
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.toEpochMilliseconds())
                .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, event.allDay)
                .putExtra(CalendarContract.Events.TITLE, event.title)
                .putExtra(CalendarContract.Events.EVENT_TIMEZONE, if (event.allDay) "UTC" else "Europe/Athens")
            event.location?.let { insert.putExtra(CalendarContract.Events.EVENT_LOCATION, it) }
            event.description?.let { insert.putExtra(CalendarContract.Events.DESCRIPTION, it) }
            try {
                context.startActivity(insert)
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }
}
