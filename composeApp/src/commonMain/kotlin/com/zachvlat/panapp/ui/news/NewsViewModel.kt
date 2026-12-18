package com.zachvlat.panapp.ui.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zachvlat.panapp.core.cache.Resource
import com.zachvlat.panapp.core.cache.ResourceLoader
import com.zachvlat.panapp.data.NewsRepository
import com.zachvlat.panapp.data.model.News
import com.zachvlat.panapp.data.model.NewsItem
import com.zachvlat.panapp.data.model.NewsSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

sealed interface NewsUiState {
    data object Loading : NewsUiState
    data object Error : NewsUiState

    /**
     * @property selectedSource null shows every source
     * @property offlineSince when the shown articles were saved, if a fresh copy could not be loaded
     */
    data class Content(
        val sources: List<NewsSource>,
        val selectedSource: String?,
        val items: List<NewsItem>,
        val refreshing: Boolean,
        val offlineSince: Instant?,
    ) : NewsUiState
}

class NewsViewModel(repository: NewsRepository, clock: Clock) : ViewModel() {
    // As long as the proxy caches its answer.
    private val news = ResourceLoader(viewModelScope, clock, staleAfter = 10.minutes, repository::news)
    private val selectedSource = MutableStateFlow<String?>(null)

    val state: StateFlow<NewsUiState> = combine(news.state, selectedSource, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, NewsUiState.Loading)

    fun selectSource(id: String?) {
        selectedSource.value = id
    }

    fun refresh() = news.refresh()

    fun refreshIfStale() = news.refreshIfStale()
}

private fun toUiState(news: Resource<News>, selected: String?): NewsUiState {
    val data = news.data ?: return if (news.loading) NewsUiState.Loading else NewsUiState.Error
    return NewsUiState.Content(
        sources = data.value.sources,
        selectedSource = selected,
        items = data.value.items.filter { selected == null || it.sourceId == selected },
        refreshing = news.loading,
        offlineSince = data.savedAt.takeIf { news.failed },
    )
}
