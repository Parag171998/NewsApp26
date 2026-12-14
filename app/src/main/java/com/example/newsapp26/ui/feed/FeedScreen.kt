package com.example.newsapp26.ui.feed

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.newsapp26.domain.model.NewsCard
import com.example.newsapp26.ui.common.EmptyState
import com.example.newsapp26.ui.common.ErrorState
import com.example.newsapp26.ui.common.LoadingState
import com.example.newsapp26.ui.preview.NewsPreviewTheme
import com.example.newsapp26.ui.preview.PreviewData
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun FeedScreen(
    onOpenStory: (String) -> Unit,
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is FeedEffect.NavigateToStory -> onOpenStory(effect.activityKey)
            }
        }
    }
    FeedScreenContent(
        state = state,
        onEvent = viewModel::onEvent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreenContent(
    state: FeedUiState,
    onEvent: (FeedEvent) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = { onEvent(FeedEvent.QueryChanged(it)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
            label = { Text("Search news") },
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = state.selectedSectionKey == null,
                    onClick = { onEvent(FeedEvent.SectionSelected(null)) },
                    label = { Text("All") },
                )
            }
            items(state.sections, key = { it.key }) { section ->
                FilterChip(
                    selected = state.selectedSectionKey == section.key,
                    onClick = { onEvent(FeedEvent.SectionSelected(section.key)) },
                    label = { Text(section.label) },
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        when {
            state.isInitialLoading -> LoadingState()
            state.error != null && state.items.isEmpty() -> ErrorState(
                message = state.error ?: "Error",
                onRetry = { onEvent(FeedEvent.Retry) },
            )
            else -> {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { onEvent(FeedEvent.Refresh) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (state.items.isEmpty()) {
                        EmptyState(
                            title = "No stories",
                            message = "Try another section or search query.",
                        )
                    } else {
                        val listState = rememberLazyListState()
                        LaunchedEffect(listState) {
                            snapshotFlow {
                                val info = listState.layoutInfo
                                val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                                last >= info.totalItemsCount - 3
                            }
                                .distinctUntilChanged()
                                .collect { nearEnd ->
                                    if (nearEnd) onEvent(FeedEvent.LoadMore)
                                }
                        }
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.items, key = { it.activityKey }) { card ->
                                NewsCardItem(card) {
                                    onEvent(FeedEvent.StoryClicked(card.activityKey))
                                }
                            }
                            if (state.isLoadingMore) {
                                item {
                                    Text(
                                        "Loading more…",
                                        modifier = Modifier.padding(16.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NewsCardItem(card: NewsCard, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(card.sectionLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(card.title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(card.atAGlance, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "${card.readTimeMinutes} min · ${card.publishedTs.take(16).replace('T', ' ')}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "Feed – loaded", showBackground = true, showSystemUi = true)
@Composable
private fun FeedScreenLoadedPreview() {
    NewsPreviewTheme {
        FeedScreenContent(
            state = FeedUiState(
                sections = PreviewData.sections,
                items = PreviewData.cards,
                isInitialLoading = false,
                hasNext = true,
            ),
            onEvent = {},
        )
    }
}

@Preview(name = "Feed – loading", showBackground = true)
@Composable
private fun FeedScreenLoadingPreview() {
    NewsPreviewTheme {
        FeedScreenContent(
            state = FeedUiState(isInitialLoading = true),
            onEvent = {},
        )
    }
}

@Preview(name = "Feed – empty", showBackground = true)
@Composable
private fun FeedScreenEmptyPreview() {
    NewsPreviewTheme {
        FeedScreenContent(
            state = FeedUiState(
                sections = PreviewData.sections,
                isInitialLoading = false,
                items = emptyList(),
            ),
            onEvent = {},
        )
    }
}

@Preview(name = "Feed – error", showBackground = true)
@Composable
private fun FeedScreenErrorPreview() {
    NewsPreviewTheme {
        FeedScreenContent(
            state = FeedUiState(
                isInitialLoading = false,
                error = "Failed to load news",
            ),
            onEvent = {},
        )
    }
}

@Preview(name = "News card", showBackground = true)
@Composable
private fun NewsCardItemPreview() {
    NewsPreviewTheme {
        NewsCardItem(card = PreviewData.card, onClick = {})
    }
}
