package com.zachvlat.panapp

import com.zachvlat.panapp.core.calendar.CalendarEvent
import com.zachvlat.panapp.core.calendar.fold
import com.zachvlat.panapp.core.calendar.toIcs
import com.zachvlat.panapp.core.network.AppJson
import com.zachvlat.panapp.data.model.Fixtures
import com.zachvlat.panapp.data.model.Score
import com.zachvlat.panapp.data.model.inDepartment
import com.zachvlat.panapp.data.model.isPast
import com.zachvlat.panapp.data.model.monthGrid
import com.zachvlat.panapp.data.model.nextAfter
import com.zachvlat.panapp.data.model.startsAt
import com.zachvlat.panapp.data.model.upcoming
import com.zachvlat.panapp.ui.fixtures.encodeQuery
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

// Two games as the generator writes them, plus a field it may add later.
private const val SAMPLE = """{
  "season": "2026-27",
  "generatedAt": "2026-12-17T11:33:59.658Z",
  "generator": "scripts/build-games.mjs",
  "sources": [{ "id": "uefa-v5", "name": "UEFA", "games": 12, "ok": true }],
  "games": [
    {"id":"football-2026-07-23-a-paksi","order":0,"department":"football","sport":"football","squad":"men","club":"PAE",
     "competition":"Conference League","round":"2ος προκριματικός γύρος (1ος αγώνας)","home":false,"opponent":"Paksi",
     "venue":null,"start":"2026-07-23T21:00","timeConfirmed":true,"status":"played","score":{"home":1,"away":2},
     "conflict":false,"source":{"id":"uefa-v5","url":"https://match.uefa.com/v5/matches?matchId=2048845"}},
    {"id":"basketball-2026-10-25-h-x","order":1,"department":"basketball","sport":"basketball","squad":"men","club":"KAE",
     "competition":"EuroLeague","round":null,"home":true,"opponent":"Real Madrid","venue":"Telekom Center",
     "start":"2026-10-25T21:15","timeConfirmed":false,"status":"scheduled","score":null,"conflict":true,
     "source":{"id":"euroleague-api","url":"https://example.invalid"},"newField":1}
  ]
}"""

class FixturesTest {
    private val fixtures = AppJson.decodeFromString(Fixtures.serializer(), SAMPLE)
    private val played = fixtures.games[0]
    private val tba = fixtures.games[1]

    @Test
    fun decodesTheGeneratorFile() {
        assertEquals("2026-27", fixtures.season)
        assertEquals(Instant.parse("2026-12-17T11:33:59.658Z"), fixtures.generatedAt)
        assertEquals(2, fixtures.games.size)
        assertEquals(Score(1, 2), played.score)
        assertFalse(played.home)
        assertEquals(LocalDateTime(2026, 10, 25, 21, 15), tba.start)
        assertNull(tba.score)
        assertTrue(tba.conflict)
    }

    @Test
    fun athensTimeFollowsSummerTime() {
        // Summer time ends on 25 October 2026: +3 before, +2 after.
        assertEquals(Instant.parse("2026-07-23T18:00:00Z"), played.startsAt)
        assertEquals(Instant.parse("2026-10-25T19:15:00Z"), tba.startsAt)
        assertEquals(Instant.parse("2026-10-24T18:00:00Z"), played.copy(start = LocalDateTime(2026, 10, 24, 21, 0)).startsAt)
    }

    @Test
    fun pastByScoreOrDate() {
        val scheduled = played.copy(status = "scheduled", score = null)
        assertTrue(played.isPast(Instant.parse("2026-01-01T00:00:00Z")))
        assertFalse(scheduled.isPast(Instant.parse("2026-07-23T19:59:00Z")))
        assertTrue(scheduled.isPast(Instant.parse("2026-07-23T20:00:00Z")))
        // Without a time, the game counts until the end of its day in Athens.
        assertFalse(tba.isPast(Instant.parse("2026-10-25T21:59:00Z")))
        assertTrue(tba.isPast(Instant.parse("2026-10-25T22:00:00Z")))
    }

    @Test
    fun filtersAndCounts() {
        val now = Instant.parse("2026-09-01T00:00:00Z")
        assertEquals(listOf(tba), fixtures.games.upcoming(now))
        assertEquals(listOf(played), fixtures.games.inDepartment("football"))
        assertEquals(2, fixtures.games.inDepartment(null).size)
        assertEquals(0, fixtures.games.inDepartment("amateur").size)
        assertEquals(tba, fixtures.games.nextAfter(LocalDate(2026, 8, 1)))
        assertNull(fixtures.games.nextAfter(LocalDate(2026, 10, 25)))
    }

    @Test
    fun monthGridStartsOnMonday() {
        val weeks = monthGrid(2026, 12) // 1 December 2026 is a Tuesday
        assertEquals(5, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        assertNull(weeks[0][0])
        assertEquals(LocalDate(2026, 12, 1), weeks[0][1])
        assertEquals(LocalDate(2026, 12, 31), weeks[4][3])
        assertEquals(31, weeks.flatten().count { it != null })
    }

    @Test
    fun icsInAthensTime() {
        val event = CalendarEvent(
            uid = "basketball-2026-12-20-h-x",
            title = "Παναθηναϊκός – Real Madrid",
            start = LocalDateTime(2026, 12, 20, 21, 15),
            minutes = 120,
            allDay = false,
            location = "Telekom Center, Athens",
            description = "EuroLeague; round 17",
        )
        val ics = event.toIcs(Instant.parse("2026-12-18T10:00:00Z"))
        assertTrue(ics.split("\n").dropLast(1).all { it.endsWith("\r") })
        assertContains(ics, "DTSTART;TZID=Europe/Athens:20261220T211500")
        assertContains(ics, "DTEND;TZID=Europe/Athens:20261220T231500")
        assertContains(ics, "DTSTAMP:20261218T100000Z")
        assertContains(ics, "LOCATION:Telekom Center\\, Athens")
        assertContains(ics, "DESCRIPTION:EuroLeague\\; round 17")
        assertContains(ics, "TZID:Europe/Athens")

        val allDay = event.copy(allDay = true).toIcs(Instant.parse("2026-12-18T10:00:00Z"))
        assertContains(allDay, "DTSTART;VALUE=DATE:20261220")
        assertContains(allDay, "DTEND;VALUE=DATE:20261221")
    }

    @Test
    fun foldsLongLinesByBytes() {
        val line = "SUMMARY:" + "Παναθηναϊκός ".repeat(10)
        val parts = fold(line).split("\r\n")
        assertTrue(parts.size > 1)
        assertTrue(parts.all { it.encodeToByteArray().size <= 75 })
        assertEquals(line, parts.first() + parts.drop(1).joinToString("") { it.drop(1) })
    }

    @Test
    fun mapsQueryIsEncoded() {
        assertEquals("ABC%20%CE%91-1", encodeQuery("ABC Α-1"))
    }
}
