package com.example.newsapp26.data.auth

import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenProvider @Inject constructor() {

    private val mutex = Mutex()
    private val expiresAtMs = AtomicLong(0L)

    private val _accessToken = MutableStateFlow(issueToken())
    val accessToken: StateFlow<String> = _accessToken.asStateFlow()

    private val _isSignedIn = MutableStateFlow(true)
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    /** Token lifetime for the fake backend (~3 minutes). */
    var tokenTtlMs: Long = 3 * 60 * 1000L

    /** Artificial refresh latency (~1 second). */
    var refreshDelayMs: Long = 1_000L

    fun currentToken(): String = _accessToken.value

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs >= expiresAtMs.get()

    fun millisUntilExpiry(nowMs: Long = System.currentTimeMillis()): Long =
        expiresAtMs.get() - nowMs

    fun markExpiredForDebug() {
        Log.d(TAG, "markExpiredForDebug — token forced expired")
        expiresAtMs.set(0L)
    }

    suspend fun refresh(): String = mutex.withLock {
        // Concurrent waiters reuse a refresh that already completed while they queued.
        if (!isExpired()) {
            Log.d(TAG, "refresh skipped — token still valid ttlLeftMs=${millisUntilExpiry()}")
            return@withLock _accessToken.value
        }
        Log.d(TAG, "refresh start delayMs=$refreshDelayMs")
        delay(refreshDelayMs)
        if (!isExpired()) {
            Log.d(TAG, "refresh skipped after wait — another refresh won")
            return@withLock _accessToken.value
        }
        val token = issueToken()
        _accessToken.value = token
        _isSignedIn.value = true
        Log.d(TAG, "refresh done token=${token.take(12)}… ttlMs=$tokenTtlMs")
        token
    }

    private fun issueToken(): String {
        expiresAtMs.set(System.currentTimeMillis() + tokenTtlMs)
        return "tok_${UUID.randomUUID()}"
    }

    private companion object {
        const val TAG = "DebugFakeVariant"
    }
}
