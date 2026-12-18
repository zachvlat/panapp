package com.zachvlat.panapp.data

import com.zachvlat.panapp.core.cache.JsonCache
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.core.network.ApiConfig
import com.zachvlat.panapp.data.model.News
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.flow.Flow

class NewsRepository(
    private val client: HttpClient,
    private val api: ApiConfig,
    private val cache: JsonCache,
) {
    fun news(): Flow<Resource<News>> = cache.staleWhileRevalidate("news", News.serializer()) {
        client.get("${api.dataUrl}/news.json").body()
    }
}
