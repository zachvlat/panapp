package com.zachvlat.panapp

import com.russhwolf.settings.MapSettings
import com.zachvlat.panapp.ui.shell.Section
import com.zachvlat.panapp.ui.theme.ThemeChoice
import com.zachvlat.panapp.ui.theme.ThemeStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShellTest {
    @Test
    fun themeSurvivesRestart() {
        val settings = MapSettings()
        assertNull(ThemeStore(settings).choice.value)
        ThemeStore(settings).select(ThemeChoice.Amoled)
        assertEquals(ThemeChoice.Amoled, ThemeStore(settings).choice.value)
    }

    @Test
    fun unknownStoredThemeFollowsTheSystem() {
        assertNull(ThemeStore(MapSettings("theme" to "Sepia")).choice.value)
    }

    @Test
    fun addressesOpenTheirSection() {
        Section.entries.forEach { assertEquals(it, Section.fromPath(it.path)) }
        assertEquals(Section.Calendar, Section.fromPath("/fixtures/"))
        assertEquals(Section.Home, Section.fromPath("/nope"))
    }
}
