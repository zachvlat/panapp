package com.zachvlat.panapp.ui.fixtures

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.core.cache.ResourceLoader
import com.zachvlat.panapp.data.FixturesRepository
import com.zachvlat.panapp.data.model.Fixtures
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class FixturesViewModel(repository: FixturesRepository, private val clock: Clock) : ViewModel() {
    private val fixtures = ResourceLoader(viewModelScope, clock, staleAfter = 1.hours, repository::fixtures)

    val state: StateFlow<Resource<Fixtures>> = fixtures.state

    fun now(): Instant = clock.now()

    fun refresh() = fixtures.refresh()

    fun refreshIfStale() = fixtures.refreshIfStale()
}
