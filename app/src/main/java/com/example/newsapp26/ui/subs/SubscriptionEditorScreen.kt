package com.example.newsapp26.ui.subs

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.newsapp26.domain.CadenceRules
import com.example.newsapp26.domain.model.Cadence
import com.example.newsapp26.ui.common.ErrorState
import com.example.newsapp26.ui.common.LoadingState
import com.example.newsapp26.ui.preview.NewsPreviewTheme
import com.example.newsapp26.ui.preview.PreviewData

@Composable
fun SubscriptionEditorScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: SubscriptionEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SubscriptionEditorEffect.Saved -> {
                    Log.d("DebugAlerts", "UI effect Saved → calling onSaved()")
                    onSaved()
                }
                is SubscriptionEditorEffect.ShowMessage -> {
                    Log.d("DebugAlerts", "UI effect ShowMessage: ${effect.message}")
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    SubscriptionEditorContent(
        state = state,
        onBack = onBack,
        onEvent = viewModel::onEvent,
        snackbarHostState = snackbarHostState,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubscriptionEditorContent(
    state: SubscriptionEditorUiState,
    onBack: () -> Unit,
    onEvent: (SubscriptionEditorEvent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEdit) "Edit subscription" else "New subscription") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when {
            state.isLoading -> LoadingState(modifier = Modifier.padding(padding))
            state.error != null && state.categoryOptions.isEmpty() -> ErrorState(
                message = state.error ?: "Error",
                onRetry = { onEvent(SubscriptionEditorEvent.Load) },
                modifier = Modifier.padding(padding),
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = { onEvent(SubscriptionEditorEvent.NameChanged(it)) },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Text("Categories")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.categoryOptions.forEach { option ->
                        FilterChip(
                            selected = option.value in state.selectedCategories,
                            onClick = { onEvent(SubscriptionEditorEvent.CategoryToggled(option.value)) },
                            label = { Text(option.label) },
                        )
                    }
                }
                CadenceDropdown(
                    selected = state.cadence,
                    onSelected = { onEvent(SubscriptionEditorEvent.CadenceChanged(it)) },
                )
                if (CadenceRules.showsMinute(state.cadence)) {
                    OutlinedTextField(
                        value = state.cadenceMinute.toString(),
                        onValueChange = {
                            it.toIntOrNull()?.let { m ->
                                onEvent(SubscriptionEditorEvent.MinuteChanged(m))
                            }
                        },
                        label = { Text("Minute (0-59)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (CadenceRules.showsTime(state.cadence)) {
                    OutlinedTextField(
                        value = state.cadenceTime,
                        onValueChange = { onEvent(SubscriptionEditorEvent.TimeChanged(it)) },
                        label = { Text("Time (HH:mm:ss)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (CadenceRules.showsDayOfWeek(state.cadence)) {
                    OutlinedTextField(
                        value = state.cadenceDayOfWeek.toString(),
                        onValueChange = {
                            it.toIntOrNull()?.let { d ->
                                onEvent(SubscriptionEditorEvent.DayOfWeekChanged(d))
                            }
                        },
                        label = { Text("Day of week (0=Mon … 6=Sun)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (CadenceRules.showsDayOfMonth(state.cadence)) {
                    OutlinedTextField(
                        value = state.cadenceDayOfMonth.toString(),
                        onValueChange = {
                            it.toIntOrNull()?.let { d ->
                                onEvent(SubscriptionEditorEvent.DayOfMonthChanged(d))
                            }
                        },
                        label = { Text("Day of month (1-28)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (CadenceRules.showsMonth(state.cadence)) {
                    OutlinedTextField(
                        value = state.cadenceMonth.toString(),
                        onValueChange = {
                            it.toIntOrNull()?.let { m ->
                                onEvent(SubscriptionEditorEvent.MonthChanged(m))
                            }
                        },
                        label = { Text("Month (1-12)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TimezoneDropdown(
                    selected = state.timezone,
                    onSelected = { onEvent(SubscriptionEditorEvent.TimezoneChanged(it)) },
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onEvent(SubscriptionEditorEvent.Save) },
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (state.isSaving) "Saving…" else "Save")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CadenceDropdown(selected: Cadence, onSelected: (Cadence) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.apiValue,
            onValueChange = {},
            readOnly = true,
            label = { Text("Cadence") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Cadence.entries.forEach { cadence ->
                DropdownMenuItem(
                    text = { Text(cadence.apiValue) },
                    onClick = {
                        onSelected(cadence)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimezoneDropdown(selected: String, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text("Timezone") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CadenceRules.commonTimezones.forEach { tz ->
                DropdownMenuItem(
                    text = { Text(tz) },
                    onClick = {
                        onSelected(tz)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Preview(name = "Editor – create", showBackground = true, showSystemUi = true)
@Composable
private fun SubscriptionEditorCreatePreview() {
    NewsPreviewTheme {
        SubscriptionEditorContent(
            state = SubscriptionEditorUiState(
                isEdit = false,
                name = "Incident alert",
                selectedCategories = setOf("incidents_and_breaches"),
                categoryOptions = PreviewData.categoryOptions,
                cadence = Cadence.WEEKLY,
                cadenceTime = "09:00:00",
                cadenceDayOfWeek = 0,
                timezone = "Asia/Kolkata",
                isLoading = false,
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Editor – edit", showBackground = true, showSystemUi = true)
@Composable
private fun SubscriptionEditorEditPreview() {
    NewsPreviewTheme {
        SubscriptionEditorContent(
            state = SubscriptionEditorUiState(
                isEdit = true,
                subscriptionId = PreviewData.subscription.id,
                name = PreviewData.subscription.name,
                selectedCategories = PreviewData.subscription.categories.toSet(),
                categoryOptions = PreviewData.categoryOptions,
                cadence = PreviewData.subscription.cadence,
                cadenceTime = PreviewData.subscription.cadenceTime ?: "09:00:00",
                cadenceDayOfWeek = PreviewData.subscription.cadenceDayOfWeek ?: 0,
                timezone = PreviewData.subscription.timezone,
                isLoading = false,
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Editor – loading", showBackground = true)
@Composable
private fun SubscriptionEditorLoadingPreview() {
    NewsPreviewTheme {
        SubscriptionEditorContent(
            state = SubscriptionEditorUiState(isLoading = true),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Editor – error", showBackground = true)
@Composable
private fun SubscriptionEditorErrorPreview() {
    NewsPreviewTheme {
        SubscriptionEditorContent(
            state = SubscriptionEditorUiState(
                isLoading = false,
                error = "Failed to load filter options",
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Editor – saving", showBackground = true)
@Composable
private fun SubscriptionEditorSavingPreview() {
    NewsPreviewTheme {
        SubscriptionEditorContent(
            state = SubscriptionEditorUiState(
                isEdit = false,
                name = "Hourly scan",
                selectedCategories = setOf("ransomware_activity"),
                categoryOptions = PreviewData.categoryOptions,
                cadence = Cadence.HOURLY,
                cadenceMinute = 15,
                isLoading = false,
                isSaving = true,
            ),
            onBack = {},
            onEvent = {},
        )
    }
}
