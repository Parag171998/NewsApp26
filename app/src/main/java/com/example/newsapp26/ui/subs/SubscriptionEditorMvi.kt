package com.example.newsapp26.ui.subs

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.newsapp26.data.repo.NewsRepository
import com.example.newsapp26.data.repo.SubscriptionRepository
import com.example.newsapp26.domain.CadenceRules
import com.example.newsapp26.domain.model.Cadence
import com.example.newsapp26.domain.model.CreateSubscriptionRequest
import com.example.newsapp26.domain.model.FilterOption
import com.example.newsapp26.domain.model.NewsSubscription
import com.example.newsapp26.domain.model.PatchSubscriptionRequest
import com.example.newsapp26.ui.common.MviViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubscriptionEditorUiState(
    val isEdit: Boolean = false,
    val subscriptionId: String? = null,
    val name: String = "",
    val selectedCategories: Set<String> = emptySet(),
    val categoryOptions: List<FilterOption> = emptyList(),
    val cadence: Cadence = Cadence.DAILY,
    val cadenceMinute: Int = 0,
    val cadenceTime: String = "09:00:00",
    val cadenceDayOfWeek: Int = 0,
    val cadenceDayOfMonth: Int = 1,
    val cadenceMonth: Int = 1,
    val timezone: String = "Asia/Kolkata",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
    val baseline: NewsSubscription? = null,
)

sealed interface SubscriptionEditorEvent {
    data object Load : SubscriptionEditorEvent
    data class NameChanged(val value: String) : SubscriptionEditorEvent
    data class CategoryToggled(val value: String) : SubscriptionEditorEvent
    data class CadenceChanged(val cadence: Cadence) : SubscriptionEditorEvent
    data class MinuteChanged(val value: Int) : SubscriptionEditorEvent
    data class TimeChanged(val value: String) : SubscriptionEditorEvent
    data class DayOfWeekChanged(val value: Int) : SubscriptionEditorEvent
    data class DayOfMonthChanged(val value: Int) : SubscriptionEditorEvent
    data class MonthChanged(val value: Int) : SubscriptionEditorEvent
    data class TimezoneChanged(val value: String) : SubscriptionEditorEvent
    data object Save : SubscriptionEditorEvent
}

sealed interface SubscriptionEditorEffect {
    data object Saved : SubscriptionEditorEffect
    data class ShowMessage(val message: String) : SubscriptionEditorEffect
}

@HiltViewModel
class SubscriptionEditorViewModel @Inject constructor(
    private val newsRepository: NewsRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val savedStateHandle: SavedStateHandle,
) : MviViewModel<SubscriptionEditorUiState, SubscriptionEditorEvent, SubscriptionEditorEffect>(
    initialStateFrom(savedStateHandle),
) {

    init {
        FirebaseCrashlytics.getInstance().setCustomKey("screen", "subscription_editor")
        onEvent(SubscriptionEditorEvent.Load)
    }

    override fun onEvent(event: SubscriptionEditorEvent) {
        when (event) {
            SubscriptionEditorEvent.Load -> load()
            is SubscriptionEditorEvent.NameChanged -> {
                reduce { copy(name = event.value) }
                persistForm()
            }
            is SubscriptionEditorEvent.CategoryToggled -> {
                reduce {
                    val next = selectedCategories.toMutableSet()
                    if (!next.add(event.value)) next.remove(event.value)
                    copy(selectedCategories = next)
                }
                persistForm()
            }
            is SubscriptionEditorEvent.CadenceChanged -> {
                reduce { copy(cadence = event.cadence) }
                persistForm()
            }
            is SubscriptionEditorEvent.MinuteChanged -> {
                reduce { copy(cadenceMinute = event.value.coerceIn(0, 59)) }
                persistForm()
            }
            is SubscriptionEditorEvent.TimeChanged -> {
                reduce { copy(cadenceTime = normalizeTime(event.value)) }
                persistForm()
            }
            is SubscriptionEditorEvent.DayOfWeekChanged -> {
                reduce { copy(cadenceDayOfWeek = event.value.coerceIn(0, 6)) }
                persistForm()
            }
            is SubscriptionEditorEvent.DayOfMonthChanged -> {
                reduce { copy(cadenceDayOfMonth = event.value.coerceIn(1, 28)) }
                persistForm()
            }
            is SubscriptionEditorEvent.MonthChanged -> {
                reduce { copy(cadenceMonth = event.value.coerceIn(1, 12)) }
                persistForm()
            }
            is SubscriptionEditorEvent.TimezoneChanged -> {
                reduce { copy(timezone = event.value) }
                persistForm()
            }
            SubscriptionEditorEvent.Save -> save()
        }
    }

    private fun load() {
        viewModelScope.launch {
            reduce { copy(isLoading = true, error = null) }
            try {
                val options = newsRepository.getFilterOptions("categories")
                val id = savedStateHandle.get<String>("subscriptionId")
                if (id.isNullOrBlank() || id == "new") {
                    reduce {
                        copy(
                            isEdit = false,
                            categoryOptions = options,
                            isLoading = false,
                        )
                    }
                } else if (currentState.baseline == null && currentState.name.isBlank()) {
                    val sub = subscriptionRepository.get(id)
                    reduce {
                        copy(
                            isEdit = true,
                            subscriptionId = id,
                            name = sub.name,
                            selectedCategories = sub.categories.toSet(),
                            categoryOptions = options,
                            cadence = sub.cadence,
                            cadenceMinute = sub.cadenceMinute ?: 0,
                            cadenceTime = sub.cadenceTime ?: "09:00:00",
                            cadenceDayOfWeek = sub.cadenceDayOfWeek ?: 0,
                            cadenceDayOfMonth = sub.cadenceDayOfMonth ?: 1,
                            cadenceMonth = sub.cadenceMonth ?: 1,
                            timezone = sub.timezone,
                            baseline = sub,
                            isLoading = false,
                        )
                    }
                    persistForm()
                } else {
                    reduce {
                        copy(
                            isEdit = true,
                            subscriptionId = id,
                            categoryOptions = options,
                            isLoading = false,
                        )
                    }
                }
            } catch (e: Exception) {
                FirebaseCrashlytics.getInstance().recordException(e)
                reduce { copy(isLoading = false, error = e.message ?: "Failed to load") }
            }
        }
    }

    private fun save() {
        val state = currentState
        Log.d(
            TAG,
            "Save tapped isEdit=${state.isEdit} name='${state.name}' " +
                "categories=${state.selectedCategories} cadence=${state.cadence.apiValue}",
        )
        if (state.name.isBlank()) {
            Log.w(TAG, "Save blocked: Name is required")
            sendEffect(SubscriptionEditorEffect.ShowMessage("Name is required"))
            return
        }
        if (state.selectedCategories.isEmpty()) {
            Log.w(TAG, "Save blocked: Select at least one category")
            sendEffect(SubscriptionEditorEffect.ShowMessage("Select at least one category"))
            return
        }
        if (!CadenceRules.requiredFieldsValid(
                state.cadence,
                state.cadenceMinute,
                state.cadenceTime,
                state.cadenceDayOfWeek,
                state.cadenceDayOfMonth,
                state.cadenceMonth,
            )
        ) {
            Log.w(TAG, "Save blocked: Cadence fields are incomplete cadence=${state.cadence.apiValue}")
            sendEffect(SubscriptionEditorEffect.ShowMessage("Cadence fields are incomplete"))
            return
        }
        viewModelScope.launch {
            reduce { copy(isSaving = true) }
            try {
                if (state.isEdit && state.subscriptionId != null) {
                    val patch = buildPatch(state)
                    Log.d(TAG, "PATCH subscription id=${state.subscriptionId}")
                    subscriptionRepository.patch(state.subscriptionId, patch)
                    Log.d(TAG, "PATCH success id=${state.subscriptionId}")
                } else {
                    Log.d(TAG, "POST create subscription name='${state.name.trim()}'")
                    val created = subscriptionRepository.create(
                        CreateSubscriptionRequest(
                            name = state.name.trim(),
                            categories = state.selectedCategories.toList(),
                            cadence = state.cadence,
                            cadenceMinute = state.cadenceMinute.takeIf { state.cadence == Cadence.HOURLY },
                            cadenceTime = state.cadenceTime.takeIf {
                                state.cadence in listOf(Cadence.DAILY, Cadence.WEEKLY, Cadence.MONTHLY, Cadence.YEARLY)
                            },
                            cadenceDayOfWeek = state.cadenceDayOfWeek.takeIf { state.cadence == Cadence.WEEKLY },
                            cadenceDayOfMonth = state.cadenceDayOfMonth.takeIf {
                                state.cadence == Cadence.MONTHLY || state.cadence == Cadence.YEARLY
                            },
                            cadenceMonth = state.cadenceMonth.takeIf { state.cadence == Cadence.YEARLY },
                            timezone = state.timezone,
                        ),
                    )
                    Log.d(TAG, "POST create success id=${created.id} name='${created.name}'")
                }
                reduce { copy(isSaving = false) }
                Log.d(TAG, "Sending Saved effect (navigate back)")
                sendEffect(SubscriptionEditorEffect.Saved)
            } catch (e: Exception) {
                Log.e(TAG, "Save failed: ${e.message}", e)
                FirebaseCrashlytics.getInstance().recordException(e)
                reduce { copy(isSaving = false) }
                sendEffect(SubscriptionEditorEffect.ShowMessage(e.message ?: "Save failed"))
            }
        }
    }

    private fun buildPatch(state: SubscriptionEditorUiState): PatchSubscriptionRequest {
        val baseline = state.baseline
        return PatchSubscriptionRequest(
            name = state.name.trim().takeIf { baseline == null || it != baseline.name },
            categories = state.selectedCategories.toList().takeIf {
                baseline == null || it.toSet() != baseline.categories.toSet()
            },
            cadence = state.cadence.takeIf { baseline == null || it != baseline.cadence },
            cadenceMinute = state.cadenceMinute.takeIf {
                state.cadence == Cadence.HOURLY && (baseline == null || it != baseline.cadenceMinute || state.cadence != baseline.cadence)
            },
            cadenceTime = state.cadenceTime.takeIf {
                CadenceRules.showsTime(state.cadence) &&
                    (baseline == null || it != baseline.cadenceTime || state.cadence != baseline.cadence)
            },
            cadenceDayOfWeek = state.cadenceDayOfWeek.takeIf {
                state.cadence == Cadence.WEEKLY &&
                    (baseline == null || it != baseline.cadenceDayOfWeek || state.cadence != baseline.cadence)
            },
            cadenceDayOfMonth = state.cadenceDayOfMonth.takeIf {
                CadenceRules.showsDayOfMonth(state.cadence) &&
                    (baseline == null || it != baseline.cadenceDayOfMonth || state.cadence != baseline.cadence)
            },
            cadenceMonth = state.cadenceMonth.takeIf {
                state.cadence == Cadence.YEARLY &&
                    (baseline == null || it != baseline.cadenceMonth || state.cadence != baseline.cadence)
            },
            timezone = state.timezone.takeIf { baseline == null || it != baseline.timezone },
        ).let { patch ->
            // API requires cadence fields together when cadence changes
            if (patch.cadence != null) {
                patch.copy(
                    cadenceMinute = state.cadenceMinute.takeIf { state.cadence == Cadence.HOURLY },
                    cadenceTime = state.cadenceTime.takeIf { CadenceRules.showsTime(state.cadence) },
                    cadenceDayOfWeek = state.cadenceDayOfWeek.takeIf { state.cadence == Cadence.WEEKLY },
                    cadenceDayOfMonth = state.cadenceDayOfMonth.takeIf { CadenceRules.showsDayOfMonth(state.cadence) },
                    cadenceMonth = state.cadenceMonth.takeIf { state.cadence == Cadence.YEARLY },
                )
            } else patch
        }
    }

    private fun persistForm() {
        val s = currentState
        savedStateHandle["form_name"] = s.name
        savedStateHandle["form_categories"] = s.selectedCategories.toList()
        savedStateHandle["form_cadence"] = s.cadence.apiValue
        savedStateHandle["form_minute"] = s.cadenceMinute
        savedStateHandle["form_time"] = s.cadenceTime
        savedStateHandle["form_dow"] = s.cadenceDayOfWeek
        savedStateHandle["form_dom"] = s.cadenceDayOfMonth
        savedStateHandle["form_month"] = s.cadenceMonth
        savedStateHandle["form_tz"] = s.timezone
    }

    companion object {
        private const val TAG = "DebugAlerts"

        private fun initialStateFrom(handle: SavedStateHandle): SubscriptionEditorUiState {
            val id = handle.get<String>("subscriptionId")
            return SubscriptionEditorUiState(
                isEdit = !id.isNullOrBlank() && id != "new",
                subscriptionId = id?.takeIf { it != "new" },
                name = handle["form_name"] ?: "",
                selectedCategories = (handle.get<List<String>>("form_categories") ?: emptyList()).toSet(),
                cadence = Cadence.fromApi(handle["form_cadence"] ?: Cadence.DAILY.apiValue),
                cadenceMinute = handle["form_minute"] ?: 0,
                cadenceTime = handle["form_time"] ?: "09:00:00",
                cadenceDayOfWeek = handle["form_dow"] ?: 0,
                cadenceDayOfMonth = handle["form_dom"] ?: 1,
                cadenceMonth = handle["form_month"] ?: 1,
                timezone = handle["form_tz"] ?: "Asia/Kolkata",
                isLoading = true,
            )
        }

        private fun normalizeTime(value: String): String {
            val parts = value.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
            val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            val s = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            return "%02d:%02d:%02d".format(h, m, s)
        }
    }
}
