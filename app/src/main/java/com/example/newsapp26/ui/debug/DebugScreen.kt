package com.example.newsapp26.ui.debug

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.newsapp26.ui.preview.NewsPreviewTheme

@Composable
fun DebugScreen(
    viewModel: DebugViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is DebugEffect.CopyText -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(effect.label, effect.text))
                    snackbarHostState.showSnackbar("Copied ${effect.label}")
                }
            }
        }
    }

    DebugScreenContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onEvent = viewModel::onEvent,
    )
}

@Composable
fun DebugScreenContent(
    state: DebugUiState,
    onEvent: (DebugEvent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SnackbarHost(snackbarHostState)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Debug", style = MaterialTheme.typography.headlineSmall)
            Text("Backend: ${state.backend}")
            Text("Access token: ${state.accessTokenPreview}")

            Text("Latency: ${state.latencyMs} ms")
            Slider(
                value = state.latencyMs.toFloat(),
                onValueChange = { onEvent(DebugEvent.LatencyChanged(it.toLong())) },
                valueRange = 0f..5_000f,
            )

            ToggleRow("Force 401", state.force401) {
                onEvent(DebugEvent.Force401Changed(it))
            }
            ToggleRow("Force 500", state.force500) {
                onEvent(DebugEvent.Force500Changed(it))
            }
            ToggleRow("Force timeout", state.forceTimeout) {
                onEvent(DebugEvent.ForceTimeoutChanged(it))
            }

            OutlinedButton(
                onClick = { onEvent(DebugEvent.ExpireToken) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Expire access token now")
            }

            Text("FCM token", style = MaterialTheme.typography.titleMedium)
            Text(state.fcmToken.ifBlank { "(loading)" }, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = { onEvent(DebugEvent.CopyToken) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.fcmToken.isNotBlank(),
            ) {
                Text("Copy FCM token")
            }

            Text("Registered device id", style = MaterialTheme.typography.titleMedium)
            Text(state.deviceId.ifBlank { "(not registered yet)" }, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = { onEvent(DebugEvent.CopyDeviceId) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.deviceId.isNotBlank(),
            ) {
                Text("Copy device id")
            }

            Button(
                onClick = { onEvent(DebugEvent.ForceCrash) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Force test crash")
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Preview(name = "Debug – ready", showBackground = true, showSystemUi = true)
@Composable
private fun DebugScreenReadyPreview() {
    NewsPreviewTheme {
        DebugScreenContent(
            state = DebugUiState(
                latencyMs = 300,
                force401 = false,
                force500 = true,
                forceTimeout = false,
                fcmToken = "fcm_preview_token_abcdefghijklmnopqrstuvwxyz",
                deviceId = "device-preview-1234",
                backend = "fake",
                accessTokenPreview = "eyJhbGciOiJIUzI1NiIs…",
            ),
            onEvent = {},
        )
    }
}

@Preview(name = "Debug – loading tokens", showBackground = true)
@Composable
private fun DebugScreenLoadingPreview() {
    NewsPreviewTheme {
        DebugScreenContent(
            state = DebugUiState(
                fcmToken = "",
                deviceId = "",
                backend = "fake",
                accessTokenPreview = "",
            ),
            onEvent = {},
        )
    }
}
