package com.example.newsapp26.ui.debug

import androidx.lifecycle.viewModelScope
import com.example.newsapp26.BuildConfig
import com.example.newsapp26.data.auth.TokenProvider
import com.example.newsapp26.data.fake.DebugControls
import com.example.newsapp26.push.DeviceRegistrar
import com.example.newsapp26.ui.common.MviViewModel
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

data class DebugUiState(
    val latencyMs: Long = 300,
    val force401: Boolean = false,
    val force500: Boolean = false,
    val forceTimeout: Boolean = false,
    val fcmToken: String = "",
    val deviceId: String = "",
    val backend: String = if (BuildConfig.USE_FAKE_BACKEND) "fake" else "real",
    val accessTokenPreview: String = "",
)

sealed interface DebugEvent {
    data object Load : DebugEvent
    data class LatencyChanged(val value: Long) : DebugEvent
    data class Force401Changed(val value: Boolean) : DebugEvent
    data class Force500Changed(val value: Boolean) : DebugEvent
    data class ForceTimeoutChanged(val value: Boolean) : DebugEvent
    data object CopyToken : DebugEvent
    data object CopyDeviceId : DebugEvent
    data object ExpireToken : DebugEvent
    data object ForceCrash : DebugEvent
}

sealed interface DebugEffect {
    data class CopyText(val label: String, val text: String) : DebugEffect
}

@HiltViewModel
class DebugViewModel @Inject constructor(
    private val debugControls: DebugControls,
    private val tokenProvider: TokenProvider,
    private val deviceRegistrar: DeviceRegistrar,
) : MviViewModel<DebugUiState, DebugEvent, DebugEffect>(DebugUiState()) {

    init {
        FirebaseCrashlytics.getInstance().setCustomKey("screen", "debug")
        FirebaseCrashlytics.getInstance().setCustomKey("backend", BuildConfig.USE_FAKE_BACKEND.let { if (it) "fake" else "real" })
        onEvent(DebugEvent.Load)
        viewModelScope.launch {
            debugControls.latencyMs.collectLatest { reduce { copy(latencyMs = it) } }
        }
        viewModelScope.launch {
            debugControls.force401.collectLatest { reduce { copy(force401 = it) } }
        }
        viewModelScope.launch {
            debugControls.force500.collectLatest { reduce { copy(force500 = it) } }
        }
        viewModelScope.launch {
            debugControls.forceTimeout.collectLatest { reduce { copy(forceTimeout = it) } }
        }
        viewModelScope.launch {
            deviceRegistrar.deviceId.collectLatest { reduce { copy(deviceId = it.orEmpty()) } }
        }
        viewModelScope.launch {
            tokenProvider.accessToken.collectLatest { reduce { copy(accessTokenPreview = it.take(24) + "…") } }
        }
    }

    override fun onEvent(event: DebugEvent) {
        when (event) {
            DebugEvent.Load -> loadTokens()
            is DebugEvent.LatencyChanged -> debugControls.setLatencyMs(event.value)
            is DebugEvent.Force401Changed -> debugControls.setForce401(event.value)
            is DebugEvent.Force500Changed -> debugControls.setForce500(event.value)
            is DebugEvent.ForceTimeoutChanged -> debugControls.setForceTimeout(event.value)
            DebugEvent.CopyToken -> sendEffect(DebugEffect.CopyText("FCM token", currentState.fcmToken))
            DebugEvent.CopyDeviceId -> sendEffect(DebugEffect.CopyText("Device id", currentState.deviceId))
            DebugEvent.ExpireToken -> tokenProvider.markExpiredForDebug()
            DebugEvent.ForceCrash -> error("Debug forced crash for Crashlytics")
        }
    }

    private fun loadTokens() {
        viewModelScope.launch {
            val token = runCatching { FirebaseMessaging.getInstance().token.await() }.getOrDefault("(unavailable)")
            reduce { copy(fcmToken = token) }
        }
    }
}
