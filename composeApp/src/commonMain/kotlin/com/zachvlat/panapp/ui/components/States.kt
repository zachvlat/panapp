package com.zachvlat.panapp.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zachvlat.panapp.core.time.athensDateTime
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.crest
import com.zachvlat.panapp.resources.error_loading
import com.zachvlat.panapp.resources.offline_since
import com.zachvlat.panapp.resources.retry
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** A centered message. Scrolls, so pull to refresh and large text both work. */
@Composable
fun MessageState(text: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) = Column(
    modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
    Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    Alignment.CenterHorizontally,
) {
    Icon(
        painterResource(Res.drawable.crest),
        contentDescription = null,
        Modifier.size(96.dp),
        tint = MaterialTheme.colorScheme.primary,
    )
    Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    action()
}

@Composable
fun ErrorState(onRetry: () -> Unit, modifier: Modifier = Modifier) =
    MessageState(stringResource(Res.string.error_loading), modifier) {
        Button(onRetry) { Text(stringResource(Res.string.retry)) }
    }

/** Shown above saved content when a fresh copy could not be loaded. */
@Composable
fun OfflineBanner(since: Instant) = Surface(
    Modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.secondaryContainer,
) {
    Text(
        stringResource(Res.string.offline_since, since.athensDateTime()),
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        style = MaterialTheme.typography.bodySmall,
    )
}

/** A pulsing block in the shape of content that is still loading. */
@Composable
fun Skeleton(modifier: Modifier) {
    val alpha by rememberInfiniteTransition().animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
    )
    Box(
        modifier
            .graphicsLayer { this.alpha = alpha }
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}
