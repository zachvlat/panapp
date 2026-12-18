package com.zachvlat.panapp.ui.fixtures

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.core.platform.rememberAddToCalendar
import com.zachvlat.panapp.core.platform.rememberShare
import com.zachvlat.panapp.core.time.Athens
import com.zachvlat.panapp.core.time.athensDateTime
import com.zachvlat.panapp.data.model.DEPARTMENTS
import com.zachvlat.panapp.data.model.Fixtures
import com.zachvlat.panapp.data.model.Game
import com.zachvlat.panapp.data.model.date
import com.zachvlat.panapp.data.model.inDepartment
import com.zachvlat.panapp.data.model.isPast
import com.zachvlat.panapp.data.model.monthGrid
import com.zachvlat.panapp.data.model.nextAfter
import com.zachvlat.panapp.data.model.sorted
import com.zachvlat.panapp.data.model.upcoming
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.fixtures_all
import com.zachvlat.panapp.resources.fixtures_all_departments
import com.zachvlat.panapp.resources.fixtures_count
import com.zachvlat.panapp.resources.fixtures_day_empty
import com.zachvlat.panapp.resources.fixtures_empty
import com.zachvlat.panapp.resources.fixtures_month
import com.zachvlat.panapp.resources.fixtures_next_game
import com.zachvlat.panapp.resources.fixtures_next_month
import com.zachvlat.panapp.resources.fixtures_previous_month
import com.zachvlat.panapp.resources.fixtures_season
import com.zachvlat.panapp.resources.fixtures_today
import com.zachvlat.panapp.resources.fixtures_upcoming
import com.zachvlat.panapp.resources.fixtures_updated
import com.zachvlat.panapp.resources.ic_chevron_left
import com.zachvlat.panapp.resources.ic_chevron_right
import com.zachvlat.panapp.resources.ic_refresh
import com.zachvlat.panapp.resources.link_copied
import com.zachvlat.panapp.resources.no_calendar_app
import com.zachvlat.panapp.resources.refresh
import com.zachvlat.panapp.resources.weekdays_short
import com.zachvlat.panapp.ui.components.ErrorState
import com.zachvlat.panapp.ui.components.MessageState
import com.zachvlat.panapp.ui.components.OfflineBanner
import com.zachvlat.panapp.ui.components.Skeleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Shared links lead here; the site has no page per game. */
private const val FIXTURES_URL = "https://green-portal.vercel.app/fixtures"
private val MAX_WIDTH = 720.dp

private enum class View(val label: StringResource) {
    Upcoming(Res.string.fixtures_upcoming),
    All(Res.string.fixtures_all),
    Month(Res.string.fixtures_month),
}

@Composable
fun FixturesScreen(viewModel: FixturesViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.refreshIfStale()
        onStopOrDispose { }
    }

    val fixtures = state.data?.value
    when {
        fixtures != null -> FixturesContent(fixtures, state, viewModel)
        state.loading -> FixturesSkeleton()
        else -> ErrorState(viewModel::refresh)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FixturesContent(fixtures: Fixtures, state: Resource<Fixtures>, viewModel: FixturesViewModel) {
    // Games end while the screen is open, so the time moves on.
    val now by produceState(viewModel.now()) {
        while (true) {
            delay(1.minutes)
            value = viewModel.now()
        }
    }
    var department by rememberSaveable { mutableStateOf<String?>(null) }
    var view by rememberSaveable { mutableStateOf(View.Upcoming) }
    var openGameId by rememberSaveable { mutableStateOf<String?>(null) }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copied = stringResource(Res.string.link_copied)
    val noCalendar = stringResource(Res.string.no_calendar_app)
    val share = rememberShare(onCopied = { scope.launch { snackbar.showSnackbar(copied) } })
    val addToCalendar = rememberAddToCalendar()

    // The id is the list key, so a duplicate in the file must not get through.
    val games = remember(fixtures) { fixtures.games.distinctBy { it.id }.sorted() }
    val inView = if (view == View.Upcoming) games.upcoming(now) else games
    val shown = inView.inDepartment(department)
    val departments = DEPARTMENTS.filter { d -> games.any { it.department == d } }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LazyRow(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = department == null,
                            onClick = { department = null },
                            label = { Text("${stringResource(Res.string.fixtures_all_departments)} (${inView.size})") },
                        )
                    }
                    items(departments) { d ->
                        FilterChip(
                            selected = department == d,
                            onClick = { department = d },
                            label = { Text("${departmentName(d)} (${inView.count { it.department == d }})") },
                        )
                    }
                }
                IconButton(viewModel::refresh, enabled = !state.loading) {
                    Icon(painterResource(Res.drawable.ic_refresh), stringResource(Res.string.refresh))
                }
            }
            SingleChoiceSegmentedButtonRow(
                Modifier.fillMaxWidth().widthIn(max = MAX_WIDTH).padding(horizontal = 16.dp, vertical = 4.dp)
                    .align(Alignment.CenterHorizontally),
            ) {
                View.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = view == option,
                        onClick = { view = option },
                        shape = SegmentedButtonDefaults.itemShape(index, View.entries.size),
                        label = { Text(stringResource(option.label), maxLines = 1) },
                    )
                }
            }
            if (state.failed) state.data?.let { OfflineBanner(it.savedAt) }
            PullToRefreshBox(state.loading, viewModel::refresh, Modifier.fillMaxSize()) {
                // A new filter or view starts at its own place.
                key(view, department) {
                    if (view == View.Month) {
                        MonthView(shown, fixtures, now, onOpen = { openGameId = it.id })
                    } else {
                        Agenda(shown, fixtures, now, scrollToNow = view == View.All, onOpen = { openGameId = it.id })
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    games.find { it.id == openGameId }?.let { game ->
        val event = game.calendarEvent()
        val text = game.shareText()
        GameSheet(
            game = game,
            past = game.isPast(now),
            onAddToCalendar = { if (!addToCalendar(event)) scope.launch { snackbar.showSnackbar(noCalendar) } },
            onShare = { share(text, FIXTURES_URL) },
            onDismiss = { openGameId = null },
        )
    }
}

/** Months with sticky headers; the date shows on the first game of each day. */
@Composable
private fun Agenda(games: List<Game>, fixtures: Fixtures, now: Instant, scrollToNow: Boolean, onOpen: (Game) -> Unit) {
    if (games.isEmpty()) {
        MessageState(stringResource(Res.string.fixtures_empty))
        return
    }
    val months = remember(games) { games.groupBy { it.date.year to it.date.month.ordinal + 1 } }
    // "All" opens on the next game, with the played ones above it.
    val firstIndex = remember(games) {
        if (!scrollToNow) return@remember 0
        var index = 0
        for (group in months.values) {
            index++ // header
            for (game in group) {
                if (!game.isPast(now)) return@remember index - 1
                index++
            }
        }
        0
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = firstIndex)

    CenteredList(listState) {
        months.forEach { (yearMonth, group) ->
            stickyHeader(key = "month-${yearMonth.first}-${yearMonth.second}", contentType = "header") {
                MonthHeader(monthTitle(yearMonth.first, yearMonth.second))
            }
            group.forEachIndexed { i, game ->
                item(key = game.id, contentType = "game") {
                    val firstOfDay = i == 0 || group[i - 1].date != game.date
                    GameRow(game, showDate = firstOfDay, past = game.isPast(now), onClick = { onOpen(game) })
                }
            }
        }
        footer(fixtures)
    }
}

@Composable
private fun MonthView(games: List<Game>, fixtures: Fixtures, now: Instant, onOpen: (Game) -> Unit) {
    val today = remember { now.toLocalDateTime(Athens).date }
    var month by rememberSaveable { mutableStateOf(today.year * 12 + today.month.ordinal) }
    var selected by rememberSaveable { mutableStateOf(today.toString()) }
    val year = month / 12
    val monthNumber = month % 12 + 1
    val selectedDay = LocalDate.parse(selected)
    val byDay = remember(games) { games.groupBy { it.date } }
    val dayGames = byDay[selectedDay].orEmpty()

    CenteredList(rememberLazyListState()) {
        item(key = "month-bar") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month-- }) {
                    Icon(painterResource(Res.drawable.ic_chevron_left), stringResource(Res.string.fixtures_previous_month))
                }
                // Tapping the title goes back to today, as in the old app.
                TextButton(
                    onClick = {
                        month = today.year * 12 + today.month.ordinal
                        selected = today.toString()
                    },
                    Modifier.weight(1f),
                ) {
                    Text(monthTitle(year, monthNumber), style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = { month++ }) {
                    Icon(painterResource(Res.drawable.ic_chevron_right), stringResource(Res.string.fixtures_next_month))
                }
            }
        }
        item(key = "grid") {
            MonthGrid(year, monthNumber, today, selectedDay, byDay) { selected = it.toString() }
        }
        item(key = "day") { MonthHeader(longDate(selectedDay) + if (selectedDay == today) " · " + stringResource(Res.string.fixtures_today) else "") }
        if (dayGames.isEmpty()) {
            item(key = "empty") {
                Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(Res.string.fixtures_day_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    games.nextAfter(selectedDay)?.let { next ->
                        TextButton(onClick = {
                            month = next.date.year * 12 + next.date.month.ordinal
                            selected = next.date.toString()
                        }) { Text(stringResource(Res.string.fixtures_next_game)) }
                    }
                }
            }
        } else {
            items(dayGames, key = { it.id }) { game ->
                GameRow(game, showDate = false, past = game.isPast(now), onClick = { onOpen(game) })
            }
        }
        footer(fixtures)
    }
}

@Composable
private fun MonthGrid(
    year: Int,
    month: Int,
    today: LocalDate,
    selected: LocalDate,
    byDay: Map<LocalDate, List<Game>>,
    onSelect: (LocalDate) -> Unit,
) = Column(Modifier.fillMaxWidth()) {
    Row {
        stringArrayResource(Res.array.weekdays_short).forEach {
            Text(
                it,
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
    remember(year, month) { monthGrid(year, month) }.forEach { week ->
        Row {
            week.forEach { day ->
                Box(Modifier.weight(1f).aspectRatio(1f), Alignment.Center) {
                    if (day != null) DayCell(day, day == today, day == selected, byDay[day].orEmpty()) { onSelect(day) }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: LocalDate, isToday: Boolean, isSelected: Boolean, games: List<Game>, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .padding(2.dp)
            .clip(MaterialTheme.shapes.small)
            .background(if (isSelected) colors.primaryContainer else colors.surface.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .semantics { selected = isSelected },
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        Text(
            day.day.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = when {
                isSelected -> colors.onPrimaryContainer
                isToday -> colors.primary
                else -> colors.onSurface
            },
        )
        Row(Modifier.height(8.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) {
            // One dot per game; football and basketball in different colours.
            games.take(3).forEach { game ->
                Box(
                    Modifier.size(6.dp).clip(CircleShape)
                        .background(if (game.sport == "basketball") colors.tertiary else colors.primary),
                )
            }
        }
    }
}

@Composable
private fun GameRow(game: Game, showDate: Boolean, past: Boolean, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(vertical = 4.dp).alpha(if (past) 0.6f else 1f),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (showDate) {
            Text(weekdayShort(game.date), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(game.date.day.toString(), style = MaterialTheme.typography.titleLarge)
        }
    }
    Card(
        onClick,
        Modifier.weight(1f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(sportIcon(game.sport)),
                        departmentName(game.department),
                        Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        game.competitionText(),
                        Modifier.padding(start = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(game.matchTitle(), style = MaterialTheme.typography.titleSmall)
                game.venue?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (game.conflict) ProvisionalBadge()
            }
            Text(
                game.scoreText() ?: game.timeText(),
                Modifier.padding(start = 12.dp),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun MonthHeader(title: String) = Text(
    title,
    Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.background)
        .padding(vertical = 8.dp)
        .semantics { heading() },
    style = MaterialTheme.typography.titleMedium,
    color = MaterialTheme.colorScheme.primary,
)

/** At most [MAX_WIDTH] wide, centred on large screens. */
@Composable
private fun CenteredList(state: androidx.compose.foundation.lazy.LazyListState, content: LazyListScope.() -> Unit) =
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val side = ((maxWidth - MAX_WIDTH) / 2).coerceAtLeast(0.dp) + 16.dp
        LazyColumn(
            Modifier.fillMaxSize(),
            state = state,
            contentPadding = PaddingValues(start = side, end = side, bottom = 16.dp),
            content = content,
        )
    }

private fun LazyListScope.footer(fixtures: Fixtures) = item(key = "footer") {
    val parts = listOfNotNull(
        fixtures.generatedAt?.let { stringResource(Res.string.fixtures_updated, it.athensDateTime()) },
        fixtures.season?.let { stringResource(Res.string.fixtures_season, it) },
        pluralStringResource(Res.plurals.fixtures_count, fixtures.games.size, fixtures.games.size),
    )
    Text(
        parts.joinToString(" · "),
        Modifier.fillMaxWidth().padding(top = 24.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun FixturesSkeleton() = Column(Modifier.fillMaxSize().padding(16.dp), Arrangement.spacedBy(12.dp)) {
    Skeleton(Modifier.fillMaxWidth().height(40.dp))
    repeat(6) {
        Row {
            Spacer(Modifier.width(48.dp))
            Skeleton(Modifier.weight(1f).height(80.dp))
        }
    }
}
