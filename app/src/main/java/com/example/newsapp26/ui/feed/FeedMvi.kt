package com.example.newsapp26.ui.feed

import androidx.lifecycle.viewModelScope
import com.example.newsapp26.data.repo.NewsRepository
import com.example.newsapp26.domain.model.NewsCard
import com.example.newsapp26.domain.model.Section
import com.example.newsapp26.ui.common.MviViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FeedUiState(
    val sections: List<Section> = emptyList(),
    val selectedSectionKey: String? = null,
    val query: String = "",
    val items: List<NewsCard> = emptyList(),
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNext: Boolean = false,
    val offset: Int = 0,
    val error: String? = null,
)

sealed interface FeedEvent {
    data object Load : FeedEvent
    data object Refresh : FeedEvent
    data object LoadMore : FeedEvent
    data object Retry : FeedEvent
    data class QueryChanged(val query: String) : FeedEvent
    data class SectionSelected(val sectionKey: String?) : FeedEvent
    data class StoryClicked(val activityKey: String) : FeedEvent
}

sealed interface FeedEffect {
    data class NavigateToStory(val activityKey: String) : FeedEffect
}

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val newsRepository: NewsRepository,
) : MviViewModel<FeedUiState, FeedEvent, FeedEffect>(FeedUiState()) {

    private val queryFlow = MutableSharedFlow<String>(extraBufferCapacity = 1)
    private var loadJob: Job? = null
    private val pageSize = 20

    init {
        FirebaseCrashlytics.getInstance().setCustomKey("screen", "feed")
        viewModelScope.launch {
            queryFlow
                .debounce(350)
                .distinctUntilChanged()
                .collect { q ->
                    load(reset = true, queryOverride = q)
                }
        }
        onEvent(FeedEvent.Load)
    }

    override fun onEvent(event: FeedEvent) {
        when (event) {
            FeedEvent.Load, FeedEvent.Retry -> load(reset = true)
            FeedEvent.Refresh -> load(reset = true, refreshing = true)
            FeedEvent.LoadMore -> {
                if (currentState.hasNext && !currentState.isLoadingMore && !currentState.isInitialLoading) {
                    load(reset = false)
                }
            }
            is FeedEvent.QueryChanged -> {
                reduce { copy(query = event.query) }
                queryFlow.tryEmit(event.query)
            }
            is FeedEvent.SectionSelected -> {
                reduce { copy(selectedSectionKey = event.sectionKey) }
                load(reset = true)
            }
            is FeedEvent.StoryClicked -> sendEffect(FeedEffect.NavigateToStory(event.activityKey))
        }
    }

    private fun load(
        reset: Boolean,
        refreshing: Boolean = false,
        queryOverride: String? = null,
    ) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val query = queryOverride ?: currentState.query
            val offset = if (reset) 0 else currentState.offset
            reduce {
                copy(
                    isInitialLoading = reset && items.isEmpty() && !refreshing,
                    isRefreshing = refreshing,
                    isLoadingMore = !reset,
                    error = null,
                )
            }
            try {
                if (currentState.sections.isEmpty()) {
                    val sections = newsRepository.getSections()
                    reduce { copy(sections = sections) }
                }
                val page = newsRepository.getNews(
                    limit = pageSize,
                    offset = offset,
                    sectionKey = currentState.selectedSectionKey,
                    query = query.ifBlank { null },
                )
                // Drop stale results if a newer query is in the state
                if (query != currentState.query && queryOverride == null) return@launch
                reduce {
                    copy(
                        items = if (reset) page.items else items + page.items,
                        hasNext = page.hasNext,
                        offset = offset + page.items.size,
                        isInitialLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                FirebaseCrashlytics.getInstance().recordException(e)
                reduce {
                    copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        error = e.message ?: "Failed to load news",
                    )
                }
            }
        }
    }
}
