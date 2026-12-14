package com.example.newsapp26.data.fake

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DebugControls @Inject constructor() {
    private val _latencyMs = MutableStateFlow(300L)
    val latencyMs: StateFlow<Long> = _latencyMs.asStateFlow()

    private val _force401 = MutableStateFlow(false)
    val force401: StateFlow<Boolean> = _force401.asStateFlow()

    private val _force500 = MutableStateFlow(false)
    val force500: StateFlow<Boolean> = _force500.asStateFlow()

    private val _forceTimeout = MutableStateFlow(false)
    val forceTimeout: StateFlow<Boolean> = _forceTimeout.asStateFlow()

    fun setLatencyMs(value: Long) {
        val coerced = value.coerceIn(0L, 10_000L)
        Log.d(TAG, "setLatencyMs=$coerced")
        _latencyMs.value = coerced
    }

    fun setForce401(value: Boolean) {
        Log.d(TAG, "setForce401=$value")
        _force401.value = value
    }

    fun setForce500(value: Boolean) {
        Log.d(TAG, "setForce500=$value")
        _force500.value = value
    }

    fun setForceTimeout(value: Boolean) {
        Log.d(TAG, "setForceTimeout=$value")
        _forceTimeout.value = value
    }

    private companion object {
        const val TAG = "DebugFakeVariant"
    }
}
