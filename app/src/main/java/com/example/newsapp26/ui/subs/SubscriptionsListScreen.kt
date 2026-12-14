package com.example.newsapp26.ui.subs

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.newsapp26.domain.CadenceRules
import com.example.newsapp26.domain.model.NewsSubscription
import com.example.newsapp26.ui.common.EmptyState
import com.example.newsapp26.ui.common.ErrorState
import com.example.newsapp26.ui.common.LoadingState
import com.example.newsapp26.ui.preview.NewsPreviewTheme
import com.example.newsapp26.ui.preview.PreviewData

@Composable
fun SubscriptionsListScreen(
    onOpenDetail: (String) -> Unit,
    onOpenEdit: (String) -> Unit,
    onOpenCreate: () -> Unit,
    viewModel: SubscriptionsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Reload when returning from create/edit (ViewModel may be retained via launchSingleTop).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        Log.d("DebugAlerts", "List ON_RESUME → Load")
        viewModel.onEvent(SubscriptionsListEvent.Load)
    }

    LaunchedEffect(state.items.size, state.isLoading) {
        Log.d(
            "DebugAlerts",
            "List UI compose items=${state.items.size} loading=${state.isLoading} " +
                "names=${state.items.map { it.name }}",
        )
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SubscriptionsListEffect.NavigateToDetail -> onOpenDetail(effect.id)
                is SubscriptionsListEffect.NavigateToEdit -> onOpenEdit(effect.id)
                SubscriptionsListEffect.NavigateToCreate -> onOpenCreate()
                is SubscriptionsListEffect.ShowSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = effect.actionLabel,
                    )
                    if (result == SnackbarResult.ActionPerformed && effect.undoSubscription != null) {
                        viewModel.onEvent(SubscriptionsListEvent.UndoDelete(effect.undoSubscription))
                    }
                }
            }
        }
    }

    SubscriptionsListContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onEvent = viewModel::onEvent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsListContent(
    state: SubscriptionsListUiState,
    onEvent: (SubscriptionsListEvent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { onEvent(SubscriptionsListEvent.CreateClicked) }) {
                Icon(Icons.Default.Add, contentDescription = "Create subscription")
            }
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingState(modifier = Modifier.padding(padding))
            state.error != null && state.items.isEmpty() -> ErrorState(
                message = state.error ?: "Error",
                onRetry = { onEvent(SubscriptionsListEvent.Retry) },
                modifier = Modifier.padding(padding),
            )
            state.items.isEmpty() -> EmptyState(
                title = "No subscriptions",
                message = "Create a filter to get scheduled alerts.",
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.items, key = { it.id }) { sub ->
                    SubscriptionRow(
                        subscription = sub,
                        onClick = { onEvent(SubscriptionsListEvent.ItemClicked(sub.id)) },
                        onEdit = { onEvent(SubscriptionsListEvent.EditClicked(sub.id)) },
                        onDelete = { onEvent(SubscriptionsListEvent.DeleteRequested(sub.id)) },
                        onPauseChange = { paused ->
                            onEvent(SubscriptionsListEvent.PauseToggled(sub.id, paused))
                        },
                    )
                }
            }
        }
    }

    state.pendingDeleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { onEvent(SubscriptionsListEvent.DeleteDismissed) },
            title = { Text("Delete subscription?") },
            text = { Text("This soft-deletes the subscription. You can undo shortly after.") },
            confirmButton = {
                TextButton(onClick = { onEvent(SubscriptionsListEvent.DeleteConfirmed(id)) }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(SubscriptionsListEvent.DeleteDismissed) }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
fun SubscriptionRow(
    subscription: NewsSubscription,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPauseChange: (Boolean) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    subscription.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                }
            }
            Text(CadenceRules.readableSummary(subscription), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Next: ${CadenceRules.formatNextFire(subscription.nextFireAt, subscription.timezone)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (subscription.isPaused) "Paused" else "Active", modifier = Modifier.weight(1f))
                Switch(
                    checked = !subscription.isPaused,
                    onCheckedChange = { active -> onPauseChange(!active) },
                )
            }
        }
    }
}

@Preview(name = "Subs list – loaded", showBackground = true, showSystemUi = true)
@Composable
private fun SubscriptionsListLoadedPreview() {
    NewsPreviewTheme {
        SubscriptionsListContent(
            state = SubscriptionsListUiState(
                items = PreviewData.subscriptions,
                isLoading = false,
            ),
            onEvent = {},
        )
    }
}

@Preview(name = "Subs list – loading", showBackground = true)
@Composable
private fun SubscriptionsListLoadingPreview() {
    NewsPreviewTheme {
        SubscriptionsListContent(
            state = SubscriptionsListUiState(isLoading = true),
            onEvent = {},
        )
    }
}

@Preview(name = "Subs list – empty", showBackground = true)
@Composable
private fun SubscriptionsListEmptyPreview() {
    NewsPreviewTheme {
        SubscriptionsListContent(
            state = SubscriptionsListUiState(isLoading = false, items = emptyList()),
            onEvent = {},
        )
    }
}

@Preview(name = "Subs list – error", showBackground = true)
@Composable
private fun SubscriptionsListErrorPreview() {
    NewsPreviewTheme {
        SubscriptionsListContent(
            state = SubscriptionsListUiState(isLoading = false, error = "Failed to load subscriptions"),
            onEvent = {},
        )
    }
}

@Preview(name = "Subs list – delete dialog", showBackground = true)
@Composable
private fun SubscriptionsListDeleteDialogPreview() {
    NewsPreviewTheme {
        SubscriptionsListContent(
            state = SubscriptionsListUiState(
                items = PreviewData.subscriptions,
                isLoading = false,
                pendingDeleteId = PreviewData.subscription.id,
            ),
            onEvent = {},
        )
    }
}

@Preview(name = "Subscription row", showBackground = true)
@Composable
private fun SubscriptionRowPreview() {
    NewsPreviewTheme {
        SubscriptionRow(
            subscription = PreviewData.subscription,
            onClick = {},
            onEdit = {},
            onDelete = {},
            onPauseChange = {},
        )
    }
}
