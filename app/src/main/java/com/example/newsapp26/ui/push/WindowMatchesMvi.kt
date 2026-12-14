package com.example.newsapp26.ui.push

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.newsapp26.data.repo.SubscriptionRepository
import com.example.newsapp26.domain.model.NewsCard
import com.example.newsapp26.domain.model.PushWindow
import com.example.newsapp26.ui.common.MviViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WindowMatchesUiState(
    val window: PushWindow? = null,
    val items: List<NewsCard> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

sealed interface WindowMatchesEvent {
    data object Load : WindowMatchesEvent
    data object Retry : WindowMatchesEvent
    data class StoryClicked(val activityKey: String) : WindowMatchesEvent
}

sealed interface WindowMatchesEffect {
    data class OpenStory(val activityKey: String) : WindowMatchesEffect
}

@HiltViewModel
class WindowMatchesViewModel @Inject constructor(
    private val repository: SubscriptionRepository,
    savedStateHandle: SavedStateHandle,
) : MviViewModel<WindowMatchesUiState, WindowMatchesEvent, WindowMatchesEffect>(WindowMatchesUiState()) {

    private val subscriptionId: String = checkNotNull(savedStateHandle["subscriptionId"])
    private val windowId: String = checkNotNull(savedStateHandle["windowId"])

    init {
        FirebaseCrashlytics.getInstance().setCustomKey("screen", "window_matches")
        FirebaseCrashlytics.getInstance().setCustomKey("subscription_id", subscriptionId)
        FirebaseCrashlytics.getInstance().setCustomKey("window_id", windowId)
        onEvent(WindowMatchesEvent.Load)
    }

    override fun onEvent(event: WindowMatchesEvent) {
        when (event) {
            WindowMatchesEvent.Load, WindowMatchesEvent.Retry -> load()
            is WindowMatchesEvent.StoryClicked -> sendEffect(WindowMatchesEffect.OpenStory(event.activityKey))
        }
    }

    private fun load() {
        viewModelScope.launch {
            reduce { copy(isLoading = true, error = null) }
            try {
                val result = repository.windowMatches(subscriptionId, windowId)
                reduce {
                    copy(
                        window = result.window,
                        items = result.page.items,
                        isLoading = false,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                FirebaseCrashlytics.getInstance().recordException(e)
                reduce { copy(isLoading = false, error = e.message ?: "Failed to load notification stories") }
            }
        }
    }
}
