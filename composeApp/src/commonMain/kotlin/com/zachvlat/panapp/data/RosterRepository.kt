package com.zachvlat.panapp.data

import com.zachvlat.panapp.core.cache.JsonCache
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.core.network.ApiConfig
import com.zachvlat.panapp.data.model.Roster
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.flow.Flow

class RosterRepository(
    private val client: HttpClient,
    private val api: ApiConfig,
    private val cache: JsonCache,
) {
    fun roster(): Flow<Resource<Roster>> = cache.staleWhileRevalidate("roster", Roster.serializer()) {
        client.get("${api.dataUrl}/roster.json").body()
    }
}
