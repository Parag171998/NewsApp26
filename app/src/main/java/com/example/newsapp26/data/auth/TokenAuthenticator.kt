package com.example.newsapp26.data.auth

import android.util.Log
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenProvider: TokenProvider,
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        val count = responseCount(response)
        val path = response.request.url.encodedPath
        Log.d(
            TAG,
            "authenticate after ${response.code} on $path attempt=$count " +
                "tokenExpired=${tokenProvider.isExpired()} " +
                "ttlLeftMs=${tokenProvider.millisUntilExpiry()}",
        )
        if (count >= 2) {
            Log.w(TAG, "giving up auth retry for $path after $count responses")
            return null
        }
        val newToken = runBlocking { tokenProvider.refresh() }
        Log.d(TAG, "retrying $path with refreshed token=${newToken.take(12)}…")
        return response.request.newBuilder()
            .header("Authorization", "Bearer $newToken")
            .build()
    }

    private fun responseCount(response: Response): Int {
        var result = 1
        var prior = response.priorResponse
        while (prior != null) {
            result++
            prior = prior.priorResponse
        }
        return result
    }

    private companion object {
        const val TAG = "DebugFakeVariant"
    }
}
