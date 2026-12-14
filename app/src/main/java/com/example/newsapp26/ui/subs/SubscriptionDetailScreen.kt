package com.example.newsapp26.ui.subs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.newsapp26.domain.CadenceRules
import com.example.newsapp26.ui.common.EmptyState
import com.example.newsapp26.ui.common.ErrorState
import com.example.newsapp26.ui.common.LoadingState
import com.example.newsapp26.ui.feed.NewsCardItem
import com.example.newsapp26.ui.preview.NewsPreviewTheme
import com.example.newsapp26.ui.preview.PreviewData

@Composable
fun SubscriptionDetailScreen(
    onBack: () -> Unit,
    onOpenMatch: (subscriptionId: String, activityKey: String) -> Unit,
    onEdit: (String) -> Unit,
    viewModel: SubscriptionDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SubscriptionDetailEffect.OpenMatch -> onOpenMatch(effect.subscriptionId, effect.activityKey)
                is SubscriptionDetailEffect.OpenEdit -> onEdit(effect.subscriptionId)
            }
        }
    }
    SubscriptionDetailContent(
        state = state,
        onBack = onBack,
        onEvent = viewModel::onEvent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionDetailContent(
    state: SubscriptionDetailUiState,
    onBack: () -> Unit,
    onEvent: (SubscriptionDetailEvent) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.subscription?.name ?: "Subscription") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEvent(SubscriptionDetailEvent.EditClicked) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.isLoading && state.subscription == null && state.matches.isEmpty() ->
                LoadingState(modifier = Modifier.padding(padding))
            state.subscriptionError != null && state.subscription == null && state.matchesError != null ->
                ErrorState(
                    message = "Subscription: ${state.subscriptionError}\nMatches: ${state.matchesError}",
                    onRetry = { onEvent(SubscriptionDetailEvent.Retry) },
                    modifier = Modifier.padding(padding),
                )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    if (state.subscriptionError != null && state.subscription == null) {
                        Text(
                            "Could not load subscription: ${state.subscriptionError}",
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        state.subscription?.let { sub ->
                            Column {
                                Text(CadenceRules.readableSummary(sub), style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Next: ${CadenceRules.formatNextFire(sub.nextFireAt, sub.timezone)}",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                if (sub.isPaused) {
                                    Text("Paused", color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        }
                    }
                }
                item {
                    Text("Current matches", style = MaterialTheme.typography.titleMedium)
                    if (state.matchesError != null) {
                        Text(
                            "Matches unavailable: ${state.matchesError}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                if (state.matches.isEmpty() && state.matchesError == null) {
                    item {
                        EmptyState(
                            title = "No matches",
                            message = "Nothing matches these filters right now.",
                            modifier = Modifier.height(160.dp),
                        )
                    }
                } else {
                    items(state.matches, key = { it.activityKey }) { card ->
                        NewsCardItem(card) {
                            onEvent(SubscriptionDetailEvent.MatchClicked(card.activityKey))
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Sub detail – loaded", showBackground = true, showSystemUi = true)
@Composable
private fun SubscriptionDetailLoadedPreview() {
    NewsPreviewTheme {
        SubscriptionDetailContent(
            state = SubscriptionDetailUiState(
                subscription = PreviewData.subscription,
                matches = PreviewData.cards,
                isLoading = false,
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Sub detail – loading", showBackground = true)
@Composable
private fun SubscriptionDetailLoadingPreview() {
    NewsPreviewTheme {
        SubscriptionDetailContent(
            state = SubscriptionDetailUiState(isLoading = true),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Sub detail – no matches", showBackground = true)
@Composable
private fun SubscriptionDetailNoMatchesPreview() {
    NewsPreviewTheme {
        SubscriptionDetailContent(
            state = SubscriptionDetailUiState(
                subscription = PreviewData.subscription,
                matches = emptyList(),
                isLoading = false,
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Sub detail – error", showBackground = true)
@Composable
private fun SubscriptionDetailErrorPreview() {
    NewsPreviewTheme {
        SubscriptionDetailContent(
            state = SubscriptionDetailUiState(
                isLoading = false,
                subscriptionError = "Failed to load subscription",
                matchesError = "Failed to load matches",
            ),
            onBack = {},
            onEvent = {},
        )
    }
}
