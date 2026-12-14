package com.example.newsapp26

import com.example.newsapp26.data.auth.TokenProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenProviderTest {

    @Test
    fun refresh_isSingleFlight_andUpdatesToken() = runTest {
        val provider = TokenProvider().apply {
            refreshDelayMs = 50L
            tokenTtlMs = 60_000L
        }
        val original = provider.currentToken()
        provider.markExpiredForDebug()
        assertTrue(provider.isExpired())

        val results = (1..5).map {
            async { provider.refresh() }
        }.awaitAll()

        assertEquals(1, results.toSet().size)
        assertNotEquals(original, provider.currentToken())
        assertFalse(provider.isExpired())
    }
}
