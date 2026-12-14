package com.example.newsapp26.ui.story

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.newsapp26.domain.model.NewsStory
import com.example.newsapp26.ui.common.ErrorState
import com.example.newsapp26.ui.common.LoadingState
import com.example.newsapp26.ui.preview.NewsPreviewTheme
import com.example.newsapp26.ui.preview.PreviewData

@Composable
fun StoryDetailScreen(
    onBack: () -> Unit,
    viewModel: StoryDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is StoryDetailEffect.OpenUrl -> {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(effect.url)))
                }
            }
        }
    }
    StoryDetailContent(
        state = state,
        onBack = onBack,
        onEvent = viewModel::onEvent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryDetailContent(
    state: StoryDetailUiState,
    onBack: () -> Unit,
    onEvent: (StoryDetailEvent) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Story") },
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
                onRetry = { onEvent(StoryDetailEvent.Retry) },
                modifier = Modifier.padding(padding),
            )
            state.story != null -> {
                StoryBody(
                    story = state.story!!,
                    onOpenSource = { onEvent(StoryDetailEvent.OpenSource) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                )
            }
        }
    }
}

@Composable
private fun StoryBody(
    story: NewsStory,
    onOpenSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(story.sectionLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))
        Text(story.title, style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(story.publishedTs.replace('T', ' ').take(19), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text("At a glance", style = MaterialTheme.typography.titleMedium)
        Text(story.atAGlance, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(12.dp))
        Text("Summary", style = MaterialTheme.typography.titleMedium)
        Text(story.summary, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(12.dp))
        Text("How the attack works", style = MaterialTheme.typography.titleMedium)
        Text(story.howTheAttackWorks, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(12.dp))
        Text("Observation", style = MaterialTheme.typography.titleMedium)
        Text(story.icounterObservation, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(12.dp))
        MetaLine("Actors", story.actorNames)
        MetaLine("Sectors", story.targetSectors)
        MetaLine("Countries", story.targetCountries)
        MetaLine("CVEs", story.cves)
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onOpenSource,
            modifier = Modifier.fillMaxWidth(),
            enabled = story.sourceUrl.isNotBlank(),
        ) {
            Text("Open source")
        }
    }
}

@Composable
private fun MetaLine(label: String, values: List<String>) {
    if (values.isEmpty()) return
    Text("$label: ${values.joinToString()}", style = MaterialTheme.typography.bodyMedium)
    Spacer(modifier = Modifier.height(4.dp))
}

@Preview(name = "Story – loaded", showBackground = true, showSystemUi = true)
@Composable
private fun StoryDetailLoadedPreview() {
    NewsPreviewTheme {
        StoryDetailContent(
            state = StoryDetailUiState(story = PreviewData.story, isLoading = false),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Story – loading", showBackground = true)
@Composable
private fun StoryDetailLoadingPreview() {
    NewsPreviewTheme {
        StoryDetailContent(
            state = StoryDetailUiState(isLoading = true),
            onBack = {},
            onEvent = {},
        )
    }
}

@Preview(name = "Story – error", showBackground = true)
@Composable
private fun StoryDetailErrorPreview() {
    NewsPreviewTheme {
        StoryDetailContent(
            state = StoryDetailUiState(isLoading = false, error = "Failed to load story"),
            onBack = {},
            onEvent = {},
        )
    }
}
