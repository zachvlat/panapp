package com.zachvlat.panapp.core.cache

import com.russhwolf.settings.Settings
import com.zachvlat.panapp.core.network.AppJson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant

@Serializable
data class Cached<T>(val savedAt: Instant, val value: T)

/**
 * @property data newest copy we have, fresh or saved
 * @property failed the last attempt to get a fresh copy did not work
 */
data class Resource<T>(
    val data: Cached<T>? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
)

/** Keeps the last good answer of each endpoint, so the app opens at once and works offline. */
class JsonCache(private val settings: Settings, private val clock: Clock) {

    /** Emits the saved copy at once, then the fresh one. */
    fun <T> staleWhileRevalidate(
        key: String,
        serializer: KSerializer<T>,
        fetch: suspend () -> T,
    ): Flow<Resource<T>> = flow {
        val saved = read(key, serializer)
        emit(Resource(saved))

        val fresh = try {
            Cached(clock.now(), fetch())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) { // In browsers Ktor reports network failures as Error, not Exception
            null
        }
        if (fresh != null) write(key, serializer, fresh)
        emit(Resource(fresh ?: saved, loading = false, failed = fresh == null))
    }

    /** A copy saved by an older version may no longer decode; then it counts as missing. */
    private fun <T> read(key: String, serializer: KSerializer<T>): Cached<T>? = runCatching {
        settings.getStringOrNull(PREFIX + key)?.let { AppJson.decodeFromString(Cached.serializer(serializer), it) }
    }.getOrNull()

    /** Browser storage can be full or blocked; the app then just works without a saved copy. */
    private fun <T> write(key: String, serializer: KSerializer<T>, value: Cached<T>) {
        try {
            settings.putString(PREFIX + key, AppJson.encodeToString(Cached.serializer(serializer), value))
        } catch (_: Throwable) {
        }
    }

    private companion object {
        const val PREFIX = "cache."
    }
}
