package com.example.newsapp26.data.fake

import android.util.Log
import com.example.newsapp26.data.auth.TokenProvider
import com.example.newsapp26.data.remote.dto.CreateSubscriptionDto
import com.example.newsapp26.data.remote.dto.FilterOptionsResponseDto
import com.example.newsapp26.data.remote.dto.MatchesResponseDto
import com.example.newsapp26.data.remote.dto.NewsCardDto
import com.example.newsapp26.data.remote.dto.NewsListResponseDto
import com.example.newsapp26.data.remote.dto.PatchSubscriptionDto
import com.example.newsapp26.data.remote.dto.RegisterDeviceDto
import com.example.newsapp26.data.remote.dto.RevokeStatusDto
import com.example.newsapp26.data.remote.dto.SectionsResponseDto
import com.example.newsapp26.data.remote.dto.SubscriptionListResponseDto
import com.example.newsapp26.data.remote.dto.WindowMatchesResponseDto
import com.example.newsapp26.data.remote.toDomainRequest
import com.example.newsapp26.data.remote.toDto
import com.example.newsapp26.domain.model.NewsCard
import com.example.newsapp26.domain.model.NewsStory
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.encodeToJsonElement
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeBackendInterceptor @Inject constructor(
    private val store: FakeStore,
    private val debugControls: DebugControls,
    private val tokenProvider: TokenProvider,
    private val json: Json,
) : Interceptor {

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        if (!path.contains("/api/v1")) {
            return chain.proceed(request)
        }

        val method = request.method
        Log.d(
            TAG,
            "request $method $path force401=${debugControls.force401.value} " +
                "force500=${debugControls.force500.value} forceTimeout=${debugControls.forceTimeout.value} " +
                "tokenExpired=${tokenProvider.isExpired()} " +
                "token=${tokenProvider.currentToken().take(12)}… " +
                "ttlLeftMs=${tokenProvider.millisUntilExpiry()}",
        )

        return runBlocking {
            val latency = debugControls.latencyMs.value
            if (latency > 0) delay(latency)

            if (debugControls.forceTimeout.value) {
                Log.d(TAG, "forcing timeout on $method $path")
                delay(35_000)
            }
            if (debugControls.force500.value) {
                Log.d(TAG, "returning 500 forced_500 for $method $path")
                return@runBlocking jsonResponse(request, 500, """{"error":"forced_500"}""")
            }
            if (debugControls.force401.value) {
                Log.d(TAG, "returning 401 because Force 401 is ON for $method $path")
                return@runBlocking jsonResponse(request, 401, """{"error":"unauthorized"}""")
            }
            if (tokenProvider.isExpired()) {
                Log.d(
                    TAG,
                    "returning 401 because token expired for $method $path " +
                        "(ttlLeftMs=${tokenProvider.millisUntilExpiry()})",
                )
                return@runBlocking jsonResponse(request, 401, """{"error":"unauthorized"}""")
            }

            val auth = request.header("Authorization")
            if (auth.isNullOrBlank() || !auth.startsWith("Bearer ")) {
                Log.d(TAG, "returning 401 missing_token for $method $path authHeader=${auth ?: "<null>"}")
                return@runBlocking jsonResponse(request, 401, """{"error":"missing_token"}""")
            }

            val relative = path.substringAfter("/api/v1")
            val query = request.url.queryParameterNames.associateWith { name ->
                request.url.queryParameterValues(name).filterNotNull()
            }

            try {
                val response = handle(method, relative, query, request.body?.let { body ->
                    val buffer = okio.Buffer()
                    body.writeTo(buffer)
                    buffer.readUtf8()
                }, request)
                Log.d(TAG, "returning ${response.code} for $method $path")
                response
            } catch (e: Exception) {
                Log.e(TAG, "returning 500 for $method $path: ${e.message}", e)
                jsonResponse(request, 500, """{"error":"${e.message?.replace("\"", "'")}"}""")
            }
        }
    }

    private fun handle(
        method: String,
        path: String,
        query: Map<String, List<String>>,
        body: String?,
        request: okhttp3.Request,
    ): Response {
        val segments = path.trim('/').split('/').filter { it.isNotEmpty() }.map { decode(it) }

        when {
            method == "GET" && segments == listOf("cyber-news", "sections") -> {
                val sort = query["sort"]?.firstOrNull()
                val dto = SectionsResponseDto(store.sections(sort).map { it.toDto() })
                return jsonResponse(request, 200, json.encodeToString(dto))
            }
            method == "GET" && segments == listOf("cyber-news", "filter-options") -> {
                val field = query["field"]?.firstOrNull()
                    ?: return jsonResponse(request, 400, """{"error":"field_required"}""")
                val dto = FilterOptionsResponseDto(
                    store.filterOptions(field, query["q"]?.firstOrNull(), query["sort"]?.firstOrNull())
                        .map { it.toDto() },
                )
                return jsonResponse(request, 200, json.encodeToString(dto))
            }
            method == "GET" && segments == listOf("cyber-news") -> {
                val limit = query["limit"]?.firstOrNull()?.toIntOrNull()?.coerceIn(1, 50) ?: 20
                val offset = query["offset"]?.firstOrNull()?.toIntOrNull()?.coerceIn(0, 10000) ?: 0
                val expand = query["is_expand"]?.firstOrNull()?.toBoolean() ?: false
                val page = store.listNews(limit, offset, query["section_key"]?.firstOrNull(), query["q"]?.firstOrNull(), expand)
                val items: List<JsonElement> = page.items.map { item ->
                    when (item) {
                        is NewsStory -> json.encodeToJsonElement(item.toDto())
                        is NewsCard -> json.encodeToJsonElement(item.toDto())
                        else -> json.encodeToJsonElement(NewsCardDto("", "", "", "", "", 0))
                    }
                }
                val totalPages = if (page.count == 0) 0 else ((page.count + limit - 1) / limit)
                val dto = NewsListResponseDto(
                    count = page.count,
                    page = if (limit == 0) 1 else (offset / limit) + 1,
                    size = page.items.size,
                    totalPages = totalPages,
                    limit = limit,
                    offset = offset,
                    hasNext = page.hasNext,
                    hasPrevious = page.hasPrevious,
                    isExpand = expand,
                    items = items,
                )
                return jsonResponse(request, 200, json.encodeToString(dto))
            }
            method == "GET" && segments.size == 2 && segments[0] == "cyber-news" -> {
                val expand = query["is_expand"]?.firstOrNull()?.toBoolean() ?: true
                val result = store.story(segments[1], expand)
                    ?: return jsonResponse(request, 404, """{"error":"not_found"}""")
                val payload = when (result) {
                    is NewsStory -> json.encodeToString(result.toDto())
                    is NewsCard -> json.encodeToString(result.toDto())
                    else -> "{}"
                }
                return jsonResponse(request, 200, payload)
            }
            method == "POST" && segments == listOf("notification-devices") -> {
                val dto = json.decodeFromString<RegisterDeviceDto>(body ?: "{}")
                val device = store.registerDevice(dto.platform, dto.fcmToken, dto.deviceLabel)
                return jsonResponse(request, 200, json.encodeToString(device.toDto()))
            }
            method == "DELETE" && segments.size == 2 && segments[0] == "notification-devices" -> {
                if (!store.revokeDevice(segments[1])) {
                    return jsonResponse(request, 404, """{"error":"not_found"}""")
                }
                return jsonResponse(request, 200, json.encodeToString(RevokeStatusDto("revoked")))
            }
            method == "GET" && segments == listOf("news-subscriptions") -> {
                val limit = query["limit"]?.firstOrNull()?.toIntOrNull()?.coerceIn(1, 50) ?: 20
                val offset = query["offset"]?.firstOrNull()?.toIntOrNull()?.coerceIn(0, 10000) ?: 0
                val page = store.listSubscriptions(limit, offset)
                val totalPages = if (page.count == 0) 0 else ((page.count + limit - 1) / limit)
                val dto = SubscriptionListResponseDto(
                    count = page.count,
                    page = if (limit == 0) 1 else (offset / limit) + 1,
                    size = page.items.size,
                    totalPages = totalPages,
                    limit = limit,
                    offset = offset,
                    hasNext = page.hasNext,
                    hasPrevious = page.hasPrevious,
                    items = page.items.map { it.toDto() },
                )
                return jsonResponse(request, 200, json.encodeToString(dto))
            }
            method == "POST" && segments == listOf("news-subscriptions") -> {
                val dto = json.decodeFromString<CreateSubscriptionDto>(body ?: "{}")
                val created = store.createSubscription(dto.toDomainRequest())
                return jsonResponse(request, 201, json.encodeToString(created.toDto()))
            }
            method == "PATCH" && segments.size == 2 && segments[0] == "news-subscriptions" -> {
                val dto = json.decodeFromString<PatchSubscriptionDto>(body ?: "{}")
                val updated = store.patchSubscription(segments[1], dto.toDomainRequest())
                    ?: return jsonResponse(request, 400, """{"error":"invalid_patch"}""")
                return jsonResponse(request, 200, json.encodeToString(updated.toDto()))
            }
            method == "DELETE" && segments.size == 2 && segments[0] == "news-subscriptions" -> {
                if (!store.deleteSubscription(segments[1])) {
                    return jsonResponse(request, 404, """{"error":"not_found"}""")
                }
                return Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(204)
                    .message("No Content")
                    .body("".toResponseBody(mediaType))
                    .build()
            }
            method == "GET" && segments.size == 3 && segments[0] == "news-subscriptions" && segments[2] == "matches" -> {
                val limit = query["limit"]?.firstOrNull()?.toIntOrNull()?.coerceIn(1, 50) ?: 20
                val offset = query["offset"]?.firstOrNull()?.toIntOrNull()?.coerceIn(0, 10000) ?: 0
                val page = store.matches(segments[1], limit, offset)
                    ?: return jsonResponse(request, 404, """{"error":"not_found"}""")
                val totalPages = if (page.count == 0) 0 else ((page.count + limit - 1) / limit)
                val dto = MatchesResponseDto(
                    count = page.count,
                    page = if (limit == 0) 1 else (offset / limit) + 1,
                    size = page.items.size,
                    totalPages = totalPages,
                    limit = limit,
                    offset = offset,
                    hasNext = page.hasNext,
                    hasPrevious = page.hasPrevious,
                    items = page.items.map { it.toDto() },
                )
                return jsonResponse(request, 200, json.encodeToString(dto))
            }
            method == "GET" && segments.size == 4 && segments[0] == "news-subscriptions" && segments[2] == "matches" -> {
                val expand = query["is_expand"]?.firstOrNull()?.toBoolean() ?: true
                val result = store.matchStory(segments[1], segments[3], expand)
                    ?: return jsonResponse(request, 404, """{"error":"not_found"}""")
                val payload = when (result) {
                    is NewsStory -> json.encodeToString(result.toDto())
                    is NewsCard -> json.encodeToString(result.toDto())
                    else -> "{}"
                }
                return jsonResponse(request, 200, payload)
            }
            method == "GET" && segments.size == 5 &&
                segments[0] == "news-subscriptions" && segments[2] == "windows" && segments[4] == "matches" -> {
                val limit = query["limit"]?.firstOrNull()?.toIntOrNull()?.coerceIn(1, 50) ?: 20
                val offset = query["offset"]?.firstOrNull()?.toIntOrNull()?.coerceIn(0, 10000) ?: 0
                val result = store.windowMatches(segments[1], segments[3], limit, offset)
                    ?: return jsonResponse(request, 404, """{"error":"not_found"}""")
                val totalPages = if (result.page.count == 0) 0 else ((result.page.count + limit - 1) / limit)
                val dto = WindowMatchesResponseDto(
                    count = result.page.count,
                    page = if (limit == 0) 1 else (offset / limit) + 1,
                    size = result.page.items.size,
                    totalPages = totalPages,
                    limit = limit,
                    offset = offset,
                    hasNext = result.page.hasNext,
                    hasPrevious = result.page.hasPrevious,
                    window = result.window.toDto(),
                    items = result.page.items.map { it.toDto() },
                )
                return jsonResponse(request, 200, json.encodeToString(dto))
            }
        }
        return jsonResponse(request, 404, """{"error":"route_not_found","path":"$path"}""")
    }

    private fun jsonResponse(request: okhttp3.Request, code: Int, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "Error")
            .body(body.toResponseBody(mediaType))
            .build()

    private fun decode(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())

    private companion object {
        const val TAG = "DebugFakeVariant"
    }
}
