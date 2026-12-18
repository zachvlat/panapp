package com.zachvlat.panapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.coming_soon
import com.zachvlat.panapp.resources.crest
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Stands in for a screen until its phase is built. */
@Composable
fun ComingSoon() = Column(
    Modifier.fillMaxSize().padding(24.dp),
    Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    Alignment.CenterHorizontally,
) {
    Icon(
        painterResource(Res.drawable.crest),
        contentDescription = null,
        Modifier.size(96.dp),
        tint = MaterialTheme.colorScheme.primary,
    )
    Text(stringResource(Res.string.coming_soon), style = MaterialTheme.typography.titleMedium)
}
