package com.zachvlat.panapp.ui.news

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zachvlat.panapp.core.platform.rememberShare
import com.zachvlat.panapp.core.time.Age
import com.zachvlat.panapp.core.time.ageAt
import com.zachvlat.panapp.core.time.athensDate
import com.zachvlat.panapp.core.time.athensDateTime
import com.zachvlat.panapp.data.model.NewsItem
import com.zachvlat.panapp.data.model.NewsSource
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.days_ago
import com.zachvlat.panapp.resources.hours_ago
import com.zachvlat.panapp.resources.ic_more
import com.zachvlat.panapp.resources.ic_refresh
import com.zachvlat.panapp.resources.ic_share
import com.zachvlat.panapp.resources.just_now
import com.zachvlat.panapp.resources.link_copied
import com.zachvlat.panapp.resources.minutes_ago
import com.zachvlat.panapp.resources.more_options
import com.zachvlat.panapp.resources.news_all_sources
import com.zachvlat.panapp.resources.news_empty
import com.zachvlat.panapp.resources.refresh
import com.zachvlat.panapp.resources.share
import com.zachvlat.panapp.ui.components.ErrorState
import com.zachvlat.panapp.ui.components.MessageState
import com.zachvlat.panapp.ui.components.NetworkImage
import com.zachvlat.panapp.ui.components.OfflineBanner
import com.zachvlat.panapp.ui.components.Skeleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val GAP = 12.dp
private val THUMBNAIL = 96.dp

@Composable
fun NewsScreen(viewModel: NewsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.refreshIfStale()
        onStopOrDispose { }
    }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copied = stringResource(Res.string.link_copied)
    val share = rememberShare(onCopied = { scope.launch { snackbar.showSnackbar(copied) } })

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = columnsFor(maxWidth)
        when (val current = state) {
            NewsUiState.Loading -> NewsSkeleton(columns)
            NewsUiState.Error -> ErrorState(viewModel::refresh)
            is NewsUiState.Content -> NewsContent(
                state = current,
                columns = columns,
                onSelectSource = viewModel::selectSource,
                onRefresh = viewModel::refresh,
                onShare = { share(it.title, it.url) },
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

/** The Expo app's breakpoints. */
private fun columnsFor(width: Dp): Int = when {
    width > 900.dp -> 3
    width > 600.dp -> 2
    else -> 1
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewsContent(
    state: NewsUiState.Content,
    columns: Int,
    onSelectSource: (String?) -> Unit,
    onRefresh: () -> Unit,
    onShare: (NewsItem) -> Unit,
) = Column(Modifier.fillMaxSize()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SourceFilter(state.sources, state.selectedSource, onSelectSource, Modifier.weight(1f))
        // Pulling needs a touch screen, so there is a button too.
        IconButton(onRefresh, enabled = !state.refreshing) {
            Icon(painterResource(Res.drawable.ic_refresh), stringResource(Res.string.refresh))
        }
    }
    state.offlineSince?.let { OfflineBanner(it) }
    PullToRefreshBox(state.refreshing, onRefresh, Modifier.fillMaxSize()) {
        if (state.items.isEmpty()) {
            MessageState(stringResource(Res.string.news_empty))
        } else {
            // A new filter starts at the top.
            key(state.selectedSource) { NewsGrid(state, columns, onShare) }
        }
    }
}

@Composable
private fun SourceFilter(
    sources: List<NewsSource>,
    selected: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier,
) = LazyRow(
    modifier,
    contentPadding = PaddingValues(horizontal = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    item {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(Res.string.news_all_sources)) },
        )
    }
    items(sources, key = { it.id }) { source ->
        FilterChip(
            selected = source.id == selected,
            onClick = { onSelect(source.id) },
            label = { Text(source.name) },
        )
    }
}

@Composable
private fun NewsGrid(state: NewsUiState.Content, columns: Int, onShare: (NewsItem) -> Unit) {
    val now by produceState(Clock.System.now()) {
        while (true) {
            delay(1.minutes)
            value = Clock.System.now()
        }
    }
    val sourceNames = remember(state.sources) { state.sources.associate { it.id to it.name } }
    val byline: @Composable (NewsItem) -> String = { item ->
        listOfNotNull(sourceNames[item.sourceId], item.publishedAt.ageText(now)).joinToString(" · ")
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier.fillMaxSize(),
        state = rememberLazyGridState(),
        contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(GAP),
        verticalArrangement = Arrangement.spacedBy(GAP),
    ) {
        // A fixed key: after a refresh at the top, the list stays on the new first article.
        item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
            val item = state.items.first()
            HeroCard(item, byline(item), wide = columns > 1, onShare)
        }
        items(state.items.drop(1), key = { it.id }) { item ->
            ArticleRow(item, byline(item), onShare)
        }
    }
}

@Composable
private fun HeroCard(item: NewsItem, byline: String, wide: Boolean, onShare: (NewsItem) -> Unit) =
    ArticleCard(item, onShare) { menu ->
        Box {
            NetworkImage(item.imageUrl, null, Modifier.matchParentSize())
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(0.2f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.9f)),
                ),
            )
            // The picture sets the height, unless large text needs more.
            Box(Modifier.fillMaxWidth().aspectRatio(if (wide) 21f / 9f else 16f / 9f))
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                Row(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, top = 48.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(
                        Modifier.weight(1f).padding(bottom = 12.dp),
                        Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            item.title,
                            style = if (wide) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (wide && item.summary != null) {
                            Text(
                                item.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(byline, style = MaterialTheme.typography.labelMedium)
                    }
                    menu()
                }
            }
        }
    }

@Composable
private fun ArticleRow(item: NewsItem, byline: String, onShare: (NewsItem) -> Unit) =
    ArticleCard(item, onShare) { menu ->
        Row(Modifier.padding(start = 12.dp, top = 12.dp, end = 12.dp)) {
            Column(Modifier.weight(1f).padding(end = 12.dp), Arrangement.spacedBy(4.dp)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                item.summary?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            NetworkImage(item.imageUrl, null, Modifier.size(THUMBNAIL).clip(MaterialTheme.shapes.small))
        }
        Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                byline,
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            menu()
        }
    }

/** Tap opens the article. Long press opens the same menu as the button. */
@Composable
private fun ArticleCard(
    item: NewsItem,
    onShare: (NewsItem) -> Unit,
    content: @Composable (menu: @Composable () -> Unit) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        Modifier.fillMaxWidth().clip(CardDefaults.shape).combinedClickable(
            onLongClickLabel = stringResource(Res.string.more_options),
            onLongClick = { menuOpen = true },
            onClick = {
                try {
                    uriHandler.openUri(item.url)
                } catch (_: IllegalArgumentException) { // No browser on this device
                }
            },
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        content {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(painterResource(Res.drawable.ic_more), stringResource(Res.string.more_options))
                }
                DropdownMenu(menuOpen, onDismissRequest = { menuOpen = false }) {
                    Text(
                        item.publishedAt.athensDateTime(),
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.share)) },
                        onClick = {
                            menuOpen = false
                            onShare(item)
                        },
                        leadingIcon = { Icon(painterResource(Res.drawable.ic_share), contentDescription = null) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NewsSkeleton(columns: Int) = LazyVerticalGrid(
    columns = GridCells.Fixed(columns),
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    horizontalArrangement = Arrangement.spacedBy(GAP),
    verticalArrangement = Arrangement.spacedBy(GAP),
    userScrollEnabled = false,
) {
    item(span = { GridItemSpan(maxLineSpan) }) {
        Skeleton(Modifier.fillMaxWidth().aspectRatio(if (columns > 1) 21f / 9f else 16f / 9f))
    }
    items(6) { Skeleton(Modifier.fillMaxWidth().height(140.dp)) }
}

@Composable
private fun Instant.ageText(now: Instant): String = when (val age = ageAt(now)) {
    Age.JustNow -> stringResource(Res.string.just_now)
    is Age.Minutes -> pluralStringResource(Res.plurals.minutes_ago, age.count, age.count)
    is Age.Hours -> pluralStringResource(Res.plurals.hours_ago, age.count, age.count)
    is Age.Days -> pluralStringResource(Res.plurals.days_ago, age.count, age.count)
    Age.Old -> athensDate()
}
