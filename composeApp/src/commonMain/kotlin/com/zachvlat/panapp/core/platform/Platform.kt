package com.zachvlat.panapp.core.platform

import androidx.compose.runtime.Composable
import com.zachvlat.panapp.core.calendar.CalendarEvent

/**
 * Opens the system share sheet. Browsers without one copy the link instead.
 *
 * @param onCopied runs when the link was copied, so the screen can say so
 */
@Composable
expect fun rememberShare(onCopied: () -> Unit): (text: String, url: String) -> Unit

/**
 * Android opens the calendar app's new-event screen; browsers download an .ics file.
 * The function returns false when there is nowhere to add it.
 */
@Composable
expect fun rememberAddToCalendar(): (CalendarEvent) -> Boolean
