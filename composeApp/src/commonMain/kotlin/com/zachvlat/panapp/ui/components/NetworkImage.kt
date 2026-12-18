package com.zachvlat.panapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.zachvlat.panapp.resources.Res
import com.zachvlat.panapp.resources.crest
import org.jetbrains.compose.resources.painterResource

/** A cropped picture over the crest, which stays visible while it loads or when there is none. */
@Composable
fun NetworkImage(url: String?, contentDescription: String?, modifier: Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.primaryContainer), Alignment.Center) {
        Icon(
            painterResource(Res.drawable.crest),
            contentDescription = null,
            Modifier.fillMaxSize(0.5f),
            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.4f),
        )
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
