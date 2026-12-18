package com.zachvlat.panapp.core.cache

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration

/** The loading logic every screen's ViewModel shares. */
class ResourceLoader<T>(
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val staleAfter: Duration,
    private val load: () -> Flow<Resource<T>>,
) {
    private val mutableState = MutableStateFlow(Resource<T>())
    private var loading: Job? = null

    val state: StateFlow<Resource<T>> = mutableState.asStateFlow()

    fun refresh() {
        if (loading?.isActive == true) return
        loading = scope.launch {
            load().collect { update ->
                // Without storage there is no saved copy, but what is on screen must stay.
                mutableState.value = update.copy(data = update.data ?: mutableState.value.data)
            }
        }
    }

    /** Called whenever the screen comes back into view. */
    fun refreshIfStale() {
        val savedAt = mutableState.value.data?.savedAt
        if (savedAt == null || clock.now() - savedAt > staleAfter) refresh()
    }
}
