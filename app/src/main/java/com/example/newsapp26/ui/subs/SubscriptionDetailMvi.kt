package com.example.newsapp26.ui.subs

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.newsapp26.data.repo.SubscriptionRepository
import com.example.newsapp26.domain.model.NewsCard
import com.example.newsapp26.domain.model.NewsSubscription
import com.example.newsapp26.ui.common.MviViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubscriptionDetailUiState(
    val subscription: NewsSubscription? = null,
    val matches: List<NewsCard> = emptyList(),
    val isLoading: Boolean = true,
    val subscriptionError: String? = null,
    val matchesError: String? = null,
)

sealed interface SubscriptionDetailEvent {
    data object Load : SubscriptionDetailEvent
    data object Retry : SubscriptionDetailEvent
    data class MatchClicked(val activityKey: String) : SubscriptionDetailEvent
    data object EditClicked : SubscriptionDetailEvent
}

sealed interface SubscriptionDetailEffect {
    data class OpenMatch(val subscriptionId: String, val activityKey: String) : SubscriptionDetailEffect
    data class OpenEdit(val subscriptionId: String) : SubscriptionDetailEffect
}

@HiltViewModel
class SubscriptionDetailViewModel @Inject constructor(
    private val repository: SubscriptionRepository,
    savedStateHandle: SavedStateHandle,
) : MviViewModel<SubscriptionDetailUiState, SubscriptionDetailEvent, SubscriptionDetailEffect>(
    SubscriptionDetailUiState(),
) {
    private val subscriptionId: String = checkNotNull(savedStateHandle["subscriptionId"])

    init {
        FirebaseCrashlytics.getInstance().setCustomKey("screen", "subscription_detail")
        FirebaseCrashlytics.getInstance().setCustomKey("subscription_id", subscriptionId)
        onEvent(SubscriptionDetailEvent.Load)
    }

    override fun onEvent(event: SubscriptionDetailEvent) {
        when (event) {
            SubscriptionDetailEvent.Load, SubscriptionDetailEvent.Retry -> load()
            is SubscriptionDetailEvent.MatchClicked ->
                sendEffect(SubscriptionDetailEffect.OpenMatch(subscriptionId, event.activityKey))
            SubscriptionDetailEvent.EditClicked ->
                sendEffect(SubscriptionDetailEffect.OpenEdit(subscriptionId))
        }
    }

    private fun load() {
        viewModelScope.launch {
            reduce { copy(isLoading = true, subscriptionError = null, matchesError = null) }
            val subDeferred = async {
                runCatching { repository.get(subscriptionId) }
            }
            val matchesDeferred = async {
                runCatching { repository.matches(subscriptionId) }
            }
            val subResult = subDeferred.await()
            val matchesResult = matchesDeferred.await()
            reduce {
                copy(
                    isLoading = false,
                    subscription = subResult.getOrNull() ?: subscription,
                    subscriptionError = subResult.exceptionOrNull()?.message,
                    matches = matchesResult.getOrNull()?.items ?: matches,
                    matchesError = matchesResult.exceptionOrNull()?.message,
                )
            }
            subResult.exceptionOrNull()?.let { FirebaseCrashlytics.getInstance().recordException(it) }
            matchesResult.exceptionOrNull()?.let { FirebaseCrashlytics.getInstance().recordException(it) }
        }
    }
}
