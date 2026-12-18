package com.zachvlat.panapp.ui.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.app_name
import com.zachvlat.panapp.resources.back
import com.zachvlat.panapp.resources.crest
import com.zachvlat.panapp.resources.ic_back
import com.zachvlat.panapp.ui.about.AboutScreen
import com.zachvlat.panapp.ui.fixtures.FixturesScreen
import com.zachvlat.panapp.ui.home.HomeScreen
import com.zachvlat.panapp.ui.news.NewsScreen
import com.zachvlat.panapp.ui.roster.RosterScreen
import com.zachvlat.panapp.ui.standings.StandingsScreen
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private enum class NavLayout { Bar, Rail, Drawer }

// Material's medium width, and its large width: below that a permanent drawer leaves too little room.
private val RAIL_FROM = 600.dp
private val DRAWER_FROM = 1200.dp
private val CONTENT_MAX_WIDTH = 1000.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(onNavReady: suspend (NavController) -> Unit) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val current = Section.of(entry?.destination)
    val layout = navLayout()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    // Each screen starts at its own scroll position, so the bar must be visible again.
    LaunchedEffect(current) { scrollBehavior.state.heightOffset = 0f }

    fun openTab(section: Section) {
        // Home is the start destination: its saved state is whatever was popped above it
        // (About, or the last tab), so restoring it would reopen that screen. Just go back to it.
        if (section == Section.Home) {
            navController.popBackStack<Route.Home>(inclusive = false)
            return
        }
        navController.navigate(section.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Row(Modifier.fillMaxSize()) {
        when (layout) {
            NavLayout.Bar -> Unit
            NavLayout.Rail -> SideRail(current, ::openTab)
            NavLayout.Drawer -> SideDrawer(current, ::openTab)
        }
        Scaffold(
            modifier = Modifier.weight(1f).nestedScroll(scrollBehavior.nestedScrollConnection),
            contentWindowInsets = contentInsets(layout),
            topBar = {
                TopAppBar(
                    title = { Title(current, showCrest = layout != NavLayout.Drawer) },
                    navigationIcon = {
                        if (current == Section.About) {
                            BackButton { navController.popBackStack() }
                        }
                    },
                    actions = {
                        if (current != Section.About) {
                            IconButton(onClick = { navController.navigate(Route.About) { launchSingleTop = true } }) {
                                SectionIcon(Section.About, stringResource(Section.About.label))
                            }
                        }
                    },
                    windowInsets = contentInsets(layout).only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
                    scrollBehavior = scrollBehavior,
                )
            },
            bottomBar = { if (layout == NavLayout.Bar) BottomBar(current, ::openTab) },
        ) { padding ->
            Box(
                Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                NavHost(navController, Route.Home, Modifier.widthIn(max = CONTENT_MAX_WIDTH)) {
                    composable<Route.Home> { HomeScreen() }
                    composable<Route.News> { NewsScreen() }
                    composable<Route.Roster> { RosterScreen() }
                    composable<Route.Standings> { StandingsScreen() }
                    composable<Route.Calendar> { FixturesScreen() }
                    composable<Route.About> { AboutScreen() }
                }
                // After NavHost, which creates the graph.
                LaunchedEffect(navController) { onNavReady(navController) }
            }
        }
    }
}

@Composable
private fun navLayout(): NavLayout {
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    return when {
        width >= DRAWER_FROM -> NavLayout.Drawer
        width >= RAIL_FROM -> NavLayout.Rail
        else -> NavLayout.Bar
    }
}

/** The rail and drawer already cover the start edge. */
@Composable
private fun contentInsets(layout: NavLayout): WindowInsets = when (layout) {
    NavLayout.Bar -> WindowInsets.safeDrawing
    else -> WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
}

@Composable
private fun Title(current: Section, showCrest: Boolean) {
    if (current != Section.Home) {
        Text(stringResource(current.label), maxLines = 1, overflow = TextOverflow.Ellipsis)
    } else if (showCrest) {
        Brand()
    }
}

@Composable
private fun Brand(modifier: Modifier = Modifier) {
    Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Crest()
        Text(
            stringResource(Res.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun Crest() = Icon(
    painterResource(Res.drawable.crest),
    contentDescription = null,
    Modifier.size(32.dp),
    tint = MaterialTheme.colorScheme.primary,
)

@Composable
private fun BackButton(onClick: () -> Unit) = IconButton(onClick) {
    Icon(painterResource(Res.drawable.ic_back), stringResource(Res.string.back))
}

@Composable
private fun SectionIcon(section: Section, description: String? = null) =
    Icon(painterResource(section.icon), description)

@Composable
private fun BottomBar(current: Section, onSelect: (Section) -> Unit) = NavigationBar {
    Section.menu.forEach { section ->
        NavigationBarItem(
            selected = section == current,
            onClick = { onSelect(section) },
            icon = { SectionIcon(section) },
            label = {
                // Tight enough for "Βαθμολογία" in a fifth of a 360 dp phone.
                Text(
                    stringResource(section.label),
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                )
            },
        )
    }
}

@Composable
private fun SideRail(current: Section, onSelect: (Section) -> Unit) = NavigationRail(
    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
) {
    Section.menu.forEach { section ->
        NavigationRailItem(
            selected = section == current,
            onClick = { onSelect(section) },
            icon = { SectionIcon(section) },
            label = { Text(stringResource(section.label), maxLines = 1) },
        )
    }
}

@Composable
private fun SideDrawer(current: Section, onSelect: (Section) -> Unit) = PermanentDrawerSheet(
    Modifier.width(280.dp),
    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainer,
) {
    Brand(Modifier.padding(horizontal = 28.dp, vertical = 16.dp))
    Section.menu.forEach { section ->
        NavigationDrawerItem(
            label = { Text(stringResource(section.label)) },
            selected = section == current,
            onClick = { onSelect(section) },
            modifier = Modifier.padding(horizontal = 12.dp),
            icon = { SectionIcon(section) },
        )
    }
    Spacer(Modifier.weight(1f))
}
