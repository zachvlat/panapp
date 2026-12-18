package com.zachvlat.panapp.ui.standings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.core.cache.ResourceLoader
import com.zachvlat.panapp.data.StandingsRepository
import com.zachvlat.panapp.data.model.Standings
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

class StandingsViewModel(repository: StandingsRepository, clock: Clock) : ViewModel() {
    private val standings = ResourceLoader(viewModelScope, clock, staleAfter = 1.hours, repository::standings)

    val state: StateFlow<Resource<Standings>> = standings.state

    fun refresh() = standings.refresh()

    fun refreshIfStale() = standings.refreshIfStale()
}
