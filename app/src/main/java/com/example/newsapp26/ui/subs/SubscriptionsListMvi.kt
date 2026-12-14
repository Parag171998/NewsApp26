package com.example.newsapp26.ui.subs

import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.newsapp26.data.repo.SubscriptionRepository
import com.example.newsapp26.domain.model.NewsSubscription
import com.example.newsapp26.domain.model.PatchSubscriptionRequest
import com.example.newsapp26.ui.common.MviViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

data class SubscriptionsListUiState(
    val items: List<NewsSubscription> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val pendingDeleteId: String? = null,
)

sealed interface SubscriptionsListEvent {
    data object Load : SubscriptionsListEvent
    data object Retry : SubscriptionsListEvent
    data class PauseToggled(val id: String, val paused: Boolean) : SubscriptionsListEvent
    data class DeleteRequested(val id: String) : SubscriptionsListEvent
    data class DeleteConfirmed(val id: String) : SubscriptionsListEvent
    data object DeleteDismissed : SubscriptionsListEvent
    data class UndoDelete(val subscription: NewsSubscription) : SubscriptionsListEvent
    data object CreateClicked : SubscriptionsListEvent
    data class ItemClicked(val id: String) : SubscriptionsListEvent
    data class EditClicked(val id: String) : SubscriptionsListEvent
}

sealed interface SubscriptionsListEffect {
    data class NavigateToDetail(val id: String) : SubscriptionsListEffect
    data class NavigateToEdit(val id: String) : SubscriptionsListEffect
    data object NavigateToCreate : SubscriptionsListEffect
    data class ShowSnackbar(
        val message: String,
        val actionLabel: String? = null,
        val undoSubscription: NewsSubscription? = null,
    ) : SubscriptionsListEffect
}

@HiltViewModel
class SubscriptionsListViewModel @Inject constructor(
    private val repository: SubscriptionRepository,
) : MviViewModel<SubscriptionsListUiState, SubscriptionsListEvent, SubscriptionsListEffect>(
    SubscriptionsListUiState(),
) {
    private val pauseMutex = Mutex()
    private var pauseJob: Job? = null
    private val lastDesiredPaused = mutableMapOf<String, Boolean>()
    private val deletedCache = mutableMapOf<String, NewsSubscription>()

    init {
        Log.d(TAG, "SubscriptionsListViewModel init → Load")
        FirebaseCrashlytics.getInstance().setCustomKey("screen", "subscriptions_list")
        onEvent(SubscriptionsListEvent.Load)
    }

    override fun onEvent(event: SubscriptionsListEvent) {
        when (event) {
            SubscriptionsListEvent.Load, SubscriptionsListEvent.Retry -> load()
            is SubscriptionsListEvent.PauseToggled -> togglePause(event.id, event.paused)
            is SubscriptionsListEvent.DeleteRequested -> reduce { copy(pendingDeleteId = event.id) }
            SubscriptionsListEvent.DeleteDismissed -> reduce { copy(pendingDeleteId = null) }
            is SubscriptionsListEvent.DeleteConfirmed -> delete(event.id)
            is SubscriptionsListEvent.UndoDelete -> undoDelete(event.subscription)
            SubscriptionsListEvent.CreateClicked -> sendEffect(SubscriptionsListEffect.NavigateToCreate)
            is SubscriptionsListEvent.ItemClicked -> sendEffect(SubscriptionsListEffect.NavigateToDetail(event.id))
            is SubscriptionsListEvent.EditClicked -> sendEffect(SubscriptionsListEffect.NavigateToEdit(event.id))
        }
    }

    private fun load() {
        viewModelScope.launch {
            Log.d(TAG, "list Load start (current items=${currentState.items.size})")
            reduce { copy(isLoading = true, error = null) }
            try {
                val page = repository.list()
                Log.d(
                    TAG,
                    "list Load success count=${page.count} items=${page.items.size} " +
                        "names=${page.items.map { it.name }}",
                )
                reduce { copy(items = page.items, isLoading = false, error = null) }
            } catch (e: Exception) {
                Log.e(TAG, "list Load failed: ${e.message}", e)
                FirebaseCrashlytics.getInstance().recordException(e)
                reduce { copy(isLoading = false, error = e.message ?: "Failed to load subscriptions") }
            }
        }
    }

    private fun togglePause(id: String, paused: Boolean) {
        lastDesiredPaused[id] = paused
        val previous = currentState.items.firstOrNull { it.id == id } ?: return
        reduce {
            copy(items = items.map { if (it.id == id) it.copy(isPaused = paused) else it })
        }
        pauseJob = viewModelScope.launch {
            pauseMutex.withLock {
                val desired = lastDesiredPaused[id] ?: return@withLock
                try {
                    val updated = repository.patch(id, PatchSubscriptionRequest(isPaused = desired))
                    if (lastDesiredPaused[id] == desired) {
                        reduce {
                            copy(items = items.map { if (it.id == id) updated else it })
                        }
                    }
                } catch (e: Exception) {
                    FirebaseCrashlytics.getInstance().recordException(e)
                    val latest = lastDesiredPaused[id]
                    if (latest == desired) {
                        reduce {
                            copy(items = items.map { if (it.id == id) previous else it })
                        }
                        sendEffect(SubscriptionsListEffect.ShowSnackbar("Could not update pause state"))
                    }
                }
            }
        }
    }

    private fun delete(id: String) {
        val existing = currentState.items.firstOrNull { it.id == id } ?: return
        deletedCache[id] = existing
        reduce {
            copy(
                items = items.filterNot { it.id == id },
                pendingDeleteId = null,
            )
        }
        viewModelScope.launch {
            try {
                repository.delete(id)
                sendEffect(
                    SubscriptionsListEffect.ShowSnackbar(
                        message = "Subscription deleted",
                        actionLabel = "Undo",
                        undoSubscription = existing,
                    ),
                )
            } catch (e: Exception) {
                FirebaseCrashlytics.getInstance().recordException(e)
                reduce { copy(items = (items + existing).sortedByDescending { it.createdAt }) }
                sendEffect(SubscriptionsListEffect.ShowSnackbar("Delete failed"))
            }
        }
    }

    private fun undoDelete(subscription: NewsSubscription) {
        // Soft-delete cannot be undone via API; recreate from cached fields.
        viewModelScope.launch {
            try {
                val created = repository.create(
                    com.example.newsapp26.domain.model.CreateSubscriptionRequest(
                        name = subscription.name,
                        categories = subscription.categories,
                        actors = subscription.actors,
                        ransomwareFamilies = subscription.ransomwareFamilies,
                        products = subscription.products,
                        tools = subscription.tools,
                        techniques = subscription.techniques,
                        vendors = subscription.vendors,
                        targetSectors = subscription.targetSectors,
                        targetCountries = subscription.targetCountries,
                        cadence = subscription.cadence,
                        cadenceMinute = subscription.cadenceMinute,
                        cadenceTime = subscription.cadenceTime,
                        cadenceDayOfWeek = subscription.cadenceDayOfWeek,
                        cadenceDayOfMonth = subscription.cadenceDayOfMonth,
                        cadenceMonth = subscription.cadenceMonth,
                        timezone = subscription.timezone,
                    ),
                )
                reduce { copy(items = listOf(created) + items) }
            } catch (e: Exception) {
                FirebaseCrashlytics.getInstance().recordException(e)
                sendEffect(SubscriptionsListEffect.ShowSnackbar("Undo failed"))
            }
        }
    }

    private companion object {
        const val TAG = "DebugAlerts"
    }
}
