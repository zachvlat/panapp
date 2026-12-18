package com.zachvlat.panapp.data.model

import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** Generated `assets/news.json`. */
@Serializable
data class News(
    val sources: List<NewsSource>,
    val items: List<NewsItem>,
)

@Serializable
data class NewsSource(
    val id: String,
    val name: String,
)

@Serializable
data class NewsItem(
    val id: String,
    val sourceId: String,
    val title: String,
    val summary: String? = null,
    val url: String,
    val imageUrl: String? = null,
    val publishedAt: Instant,
)
