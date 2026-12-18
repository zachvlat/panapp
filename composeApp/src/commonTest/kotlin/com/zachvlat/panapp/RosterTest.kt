package com.zachvlat.panapp

import com.zachvlat.panapp.core.network.AppJson
import com.zachvlat.panapp.data.model.Player
import com.zachvlat.panapp.data.model.Roster
import com.zachvlat.panapp.data.model.byPosition
import com.zachvlat.panapp.data.model.greekPercent
import com.zachvlat.panapp.data.model.matching
import com.zachvlat.panapp.data.model.medianAge
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Two players in the shape the generated roster.json has. */
private const val SAMPLE = """{"generatedAt":"2026-12-17T12:00:00.000Z","sources":[{"id":"football","ok":true}],"players":[
{"id":"football-1-inaki-pena","sport":"football","name":"Iñaki Peña","number":1,"position":"GK","positionDetail":"Goalkeeper","nationality":"Spain","isGreek":false,"age":27,"heightCm":184,"foot":"right","marketValue":"€4.0M","contractEnds":"2029-06-30","photoUrl":"https://img.a.transfermarkt.technology/a.png"},
{"id":"basketball-7-brancou-badio","sport":"basketball","name":"Brancou Badio","number":7,"position":"G","positionDetail":"G","nationality":null,"isGreek":false,"age":27,"heightCm":191,"foot":null,"marketValue":null,"contractEnds":null,"photoUrl":null}]}"""

class RosterTest {
    private val sample = AppJson.decodeFromString(Roster.serializer(), SAMPLE).players

    private fun player(id: String, position: String? = null, age: Int? = null, greek: Boolean = false) =
        Player(id, "football", id, position = position, age = age, isGreek = greek)

    private fun List<Player>.numbers() = map { it.number }

    @Test
    fun readsTheGeneratedFile() {
        assertEquals(listOf("Iñaki Peña", "Brancou Badio"), sample.map { it.name })
        assertEquals("2029-06-30", sample[0].contractEnds)
        assertNull(sample[1].nationality)
    }

    @Test
    fun searchFindsNamesAndNumbers() {
        assertEquals(sample, sample.matching("  "))
        assertEquals(listOf<Int?>(1), sample.matching("peña").numbers())
        assertEquals(listOf<Int?>(1), sample.matching("Inaki Pena ").numbers())
        assertEquals(listOf<Int?>(7), sample.matching("7").numbers())
        assertEquals(emptyList(), sample.matching("17"))
        // The sport is part of the id, but not of the name.
        assertEquals(emptyList(), sample.matching("ball"))
    }

    @Test
    fun greekLettersFindLatinNames() {
        val names = listOf(
            "kostas-sloukas", "konstantinos-kotsaris", "lefteris-mantzoukas", "p-kalaitzakis", "n-rogkavopoulos",
            "pavlos-pantelidis", "triantafyllos-tsapras", "isaac-bonga", "davide-calabria", "facundo-pellistri",
            "levi-garcia", "mathias-lessort", "kendrick-nunn", "nigel-hayes-davis", "guerschon-yabusele",
        )
        val greek = mapOf(
            "kendrick-nunn" to "Κέντρικ Ναν",
            "nigel-hayes-davis" to "Νάιτζελ Χέιζ-Ντέιβις",
            "guerschon-yabusele" to "Γκερσόν Γιαμπουσέλε",
        )
        val team = names.map { player("football-1-$it").copy(nameEl = greek[it]) }
        fun find(query: String) = team.matching(query).map { it.id.removePrefix("football-1-") }

        mapOf(
            "Σλούκας" to "kostas-sloukas",
            "ΣΛΟΥΚΑΣ" to "kostas-sloukas",
            "σλο" to "kostas-sloukas",
            "Σλούκας Κώστας" to "kostas-sloukas",
            "Κωνσταν" to "konstantinos-kotsaris",
            "Κωνσταντίνος" to "konstantinos-kotsaris",
            "Λευτέρης" to "lefteris-mantzoukas",
            "Μαντζούκας" to "lefteris-mantzoukas",
            "Καλαϊτζάκης" to "p-kalaitzakis",
            "Ρογκαβόπουλος" to "n-rogkavopoulos",
            "Παύλος Παντελίδης" to "pavlos-pantelidis",
            "Τριαντάφυλλος" to "triantafyllos-tsapras",
            "Μπόνγκα" to "isaac-bonga",
            "Καλάμπρια" to "davide-calabria",
            "Φακούντο" to "facundo-pellistri",
            "Γκαρσία" to "levi-garcia",
            "Λεσόρ" to "mathias-lessort",
            "Ναν" to "kendrick-nunn",
            "Χέιζ-Ντέιβις" to "nigel-hayes-davis",
            "Γιαμπουσέλε" to "guerschon-yabusele",
        ).forEach { (query, name) -> assertEquals(listOf(name), find(query), query) }
        assertEquals(emptyList(), find("Διαμαντίδης"))
    }

    @Test
    fun groupsFollowTheFieldAndKeepUnknownPositions() {
        val groups = listOf(player("a", "FW"), player("b", "??"), player("c", "GK"), player("d"), player("e", "FW")).byPosition()
        assertEquals(listOf("GK", "FW", null), groups.map { it.first })
        assertEquals(listOf("a", "e"), groups[1].second.map { it.id })
        assertEquals(listOf("b", "d"), groups[2].second.map { it.id })
    }

    @Test
    fun summaryFigures() {
        val team = listOf(player("a", age = 20, greek = true), player("b", age = 37), player("c", age = 23), player("d"))
        assertEquals(25, team.greekPercent())
        assertEquals(23, team.medianAge())
        assertEquals(22, team.filter { it.age != 37 }.medianAge()) // 21.5
        assertEquals(0, emptyList<Player>().greekPercent())
        assertNull(emptyList<Player>().medianAge())
    }
}
