package com.zachvlat.panapp.ui.roster

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.core.cache.ResourceLoader
import com.zachvlat.panapp.data.RosterRepository
import com.zachvlat.panapp.data.model.Roster
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

class RosterViewModel(repository: RosterRepository, clock: Clock) : ViewModel() {
    private val roster = ResourceLoader(viewModelScope, clock, staleAfter = 1.hours, repository::roster)

    val state: StateFlow<Resource<Roster>> = roster.state

    fun refresh() = roster.refresh()

    fun refreshIfStale() = roster.refreshIfStale()
}
