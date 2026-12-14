package com.example.newsapp26.ui.push

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.newsapp26.ui.common.EmptyState
import com.example.newsapp26.ui.common.ErrorState
import com.example.newsapp26.ui.common.LoadingState
import com.example.newsapp26.ui.feed.NewsCardItem
import com.example.newsapp26.ui.preview.NewsPreviewTheme
import com.example.newsapp26.ui.preview.PreviewData

@Composable
fun WindowMatchesScreen(
    onBack: () -> Unit,
    onOpenStory: (String) -> Unit,
    viewModel: WindowMatchesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is WindowMatchesEffect.OpenStory -> onOpenStory(effect.activityKey)
            }
        }
    }
    WindowMatchesContent(
        state = state,
        onBack = onBack,
        onEvent = viewModel::onEvent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WindowMatchesContent(
    state: WindowMatchesUiState,
    onBack: () -> Unit,
    onEvent: (WindowMatchesEvent) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notification stories") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingState(modifier = Modifier.padding(padding))
            state.error != null -> ErrorState(
                message = state.error ?: "Error",
                onRetry = { onEvent(WindowMatchesEvent.Retry) },
                modifier = Modifier.padding(padding),
            )
            state.items.isEmpty() -> EmptyState(
                title = "No stories",
                message = "This notification window has no matches.",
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
                    state.window?.let { window ->
                        Text(
                            "Window ${window.id.take(8)}… · ${window.matchedCount} matched · ${window.sentAt.take(19)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.items, key = { it.activityKey }) { card ->
                    NewsCardItem(card) {
                        onEvent(WindowMatchesEvent.StoryClicked(card.activityKey))
                    }
                }
            }
        }
    }
}

@Preview(name = "Window matches – loaded", showBackground = true, showSystemUi = true)
@Composable
private fun WindowMatchesLoadedPreview() {
    NewsPreviewTheme {
        WindowMatchesContent(
            state = WindowMatchesUiState(
                window = PreviewData.window,
                items = PreviewData.cards,
                isLoading = false,
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Window matches – loading", showBackground = true)
@Composable
private fun WindowMatchesLoadingPreview() {
    NewsPreviewTheme {
        WindowMatchesContent(
            state = WindowMatchesUiState(isLoading = true),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Window matches – empty", showBackground = true)
@Composable
private fun WindowMatchesEmptyPreview() {
    NewsPreviewTheme {
        WindowMatchesContent(
            state = WindowMatchesUiState(
                window = PreviewData.window.copy(matchedCount = 0),
                items = emptyList(),
                isLoading = false,
            ),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Window matches – error", showBackground = true)
@Composable
private fun WindowMatchesErrorPreview() {
    NewsPreviewTheme {
        WindowMatchesContent(
            state = WindowMatchesUiState(
                isLoading = false,
                error = "Failed to load notification stories",
            ),
            onBack = {},
            onEvent = {},
        )
    }
}
