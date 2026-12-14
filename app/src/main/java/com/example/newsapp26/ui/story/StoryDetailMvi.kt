package com.example.newsapp26.ui.story

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.newsapp26.data.repo.NewsRepository
import com.example.newsapp26.data.repo.SubscriptionRepository
import com.example.newsapp26.domain.model.NewsStory
import com.example.newsapp26.ui.common.MviViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject

data class StoryDetailUiState(
    val story: NewsStory? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
)

sealed interface StoryDetailEvent {
    data object Load : StoryDetailEvent
    data object Retry : StoryDetailEvent
    data object OpenSource : StoryDetailEvent
}

sealed interface StoryDetailEffect {
    data class OpenUrl(val url: String) : StoryDetailEffect
}

@HiltViewModel
class StoryDetailViewModel @Inject constructor(
    private val newsRepository: NewsRepository,
    private val subscriptionRepository: SubscriptionRepository,
    savedStateHandle: SavedStateHandle,
) : MviViewModel<StoryDetailUiState, StoryDetailEvent, StoryDetailEffect>(StoryDetailUiState()) {

    private val activityKey: String = URLDecoder.decode(
        checkNotNull(savedStateHandle["activityKey"]),
        StandardCharsets.UTF_8.name(),
    )
    private val subscriptionId: String? = savedStateHandle["subscriptionId"]

    init {
        FirebaseCrashlytics.getInstance().setCustomKey("screen", "story_detail")
        onEvent(StoryDetailEvent.Load)
    }

    override fun onEvent(event: StoryDetailEvent) {
        when (event) {
            StoryDetailEvent.Load, StoryDetailEvent.Retry -> load()
            StoryDetailEvent.OpenSource -> {
                val url = currentState.story?.sourceUrl
                if (!url.isNullOrBlank()) sendEffect(StoryDetailEffect.OpenUrl(url))
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            reduce { copy(isLoading = true, error = null) }
            try {
                val story = if (subscriptionId.isNullOrBlank()) {
                    newsRepository.getStory(activityKey)
                } else {
                    subscriptionRepository.matchStory(subscriptionId, activityKey)
                }
                reduce { copy(story = story, isLoading = false, error = null) }
            } catch (e: Exception) {
                FirebaseCrashlytics.getInstance().recordException(e)
                reduce { copy(isLoading = false, error = e.message ?: "Failed to load story") }
            }
        }
    }
}
