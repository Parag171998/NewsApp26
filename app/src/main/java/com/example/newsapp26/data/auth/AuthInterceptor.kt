package com.example.newsapp26.data.auth

import android.util.Log
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenProvider: TokenProvider,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val path = chain.request().url.encodedPath
        val token = tokenProvider.currentToken()
        Log.d(
            TAG,
            "attach token=${token.take(12)}… expired=${tokenProvider.isExpired()} " +
                "ttlLeftMs=${tokenProvider.millisUntilExpiry()} path=$path",
        )
        val request = chain.request().newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        val response = chain.proceed(request)
        if (response.code != 401) {
            return response
        }

        // Fake backend short-circuits as an application interceptor, so OkHttp's
        // Authenticator never runs. Refresh here and retry once.
        Log.d(TAG, "got 401 on $path — refreshing token and retrying once")
        response.close()
        val newToken = runBlocking { tokenProvider.refresh() }
        Log.d(TAG, "retry $path with token=${newToken.take(12)}…")
        val retryRequest = chain.request().newBuilder()
            .header("Authorization", "Bearer $newToken")
            .build()
        return chain.proceed(retryRequest)
    }

    private companion object {
        const val TAG = "DebugFakeVariant"
    }
}
