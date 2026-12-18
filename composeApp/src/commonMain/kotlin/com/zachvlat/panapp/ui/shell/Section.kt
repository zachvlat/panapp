package com.zachvlat.panapp.ui.shell

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.ic_calendar
import com.zachvlat.panapp.resources.ic_home
import com.zachvlat.panapp.resources.ic_info
import com.zachvlat.panapp.resources.ic_news
import com.zachvlat.panapp.resources.ic_roster
import com.zachvlat.panapp.resources.ic_standings
import com.zachvlat.panapp.resources.section_about
import com.zachvlat.panapp.resources.section_calendar
import com.zachvlat.panapp.resources.section_home
import com.zachvlat.panapp.resources.section_news
import com.zachvlat.panapp.resources.section_roster
import com.zachvlat.panapp.resources.section_standings
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

sealed interface Route {
    @Serializable data object Home : Route
    @Serializable data object News : Route
    @Serializable data object Roster : Route
    @Serializable data object Standings : Route
    @Serializable data object Calendar : Route
    @Serializable data object About : Route
}

/** @property path the web address of the section */
enum class Section(
    val route: Route,
    val path: String,
    val label: StringResource,
    val icon: DrawableResource,
) {
    Home(Route.Home, "/", Res.string.section_home, Res.drawable.ic_home),
    News(Route.News, "/news", Res.string.section_news, Res.drawable.ic_news),
    Roster(Route.Roster, "/roster", Res.string.section_roster, Res.drawable.ic_roster),
    Standings(Route.Standings, "/standings", Res.string.section_standings, Res.drawable.ic_standings),
    Calendar(Route.Calendar, "/fixtures", Res.string.section_calendar, Res.drawable.ic_calendar),
    About(Route.About, "/about", Res.string.section_about, Res.drawable.ic_info),
    ;

    companion object {
        /** About opens from the top bar instead. */
        val menu = entries - About

        /** Unknown addresses open Home. */
        fun fromPath(path: String): Section = entries.find { it.path == path.trimEnd('/') } ?: Home

        fun of(destination: NavDestination?): Section =
            entries.find { destination?.hasRoute(it.route::class) == true } ?: Home
    }
}
