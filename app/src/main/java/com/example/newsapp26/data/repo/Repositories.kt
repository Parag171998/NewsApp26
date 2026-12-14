package com.example.newsapp26.data.repo

import com.example.newsapp26.data.remote.ApiService
import com.example.newsapp26.data.remote.dto.NewsCardDto
import com.example.newsapp26.data.remote.dto.RegisterDeviceDto
import com.example.newsapp26.data.remote.toDomain
import com.example.newsapp26.data.remote.toDto
import com.example.newsapp26.domain.model.CreateSubscriptionRequest
import com.example.newsapp26.domain.model.FilterOption
import com.example.newsapp26.domain.model.NewsCard
import com.example.newsapp26.domain.model.NewsStory
import com.example.newsapp26.domain.model.NewsSubscription
import com.example.newsapp26.domain.model.NotificationDevice
import com.example.newsapp26.domain.model.PagedResult
import com.example.newsapp26.domain.model.PatchSubscriptionRequest
import com.example.newsapp26.domain.model.Section
import com.example.newsapp26.domain.model.WindowMatches
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NewsRepository @Inject constructor(
    private val api: ApiService,
    private val json: Json,
) {
    suspend fun getSections(sort: String? = null): List<Section> =
        api.getSections(sort).items.map { it.toDomain() }

    suspend fun getFilterOptions(field: String, q: String? = null): List<FilterOption> =
        api.getFilterOptions(field, q).items.map { it.toDomain() }

    suspend fun getNews(
        limit: Int,
        offset: Int,
        sectionKey: String?,
        query: String?,
    ): PagedResult<NewsCard> {
        val response = api.getNews(limit, offset, sectionKey, query, isExpand = false)
        val cards = response.items.mapNotNull { element ->
            runCatching { json.decodeFromJsonElement<NewsCardDto>(element).toDomain() }
                .onFailure {
                    FirebaseCrashlytics.getInstance().recordException(it)
                }
                .getOrNull()
        }
        return PagedResult(
            items = cards,
            count = response.count,
            limit = response.limit,
            offset = response.offset,
            hasNext = response.hasNext,
            hasPrevious = response.hasPrevious,
        )
    }

    suspend fun getStory(activityKey: String): NewsStory =
        api.getStory(activityKey).toDomain()
}

@Singleton
class SubscriptionRepository @Inject constructor(
    private val api: ApiService,
) {
    suspend fun list(limit: Int = 50, offset: Int = 0): PagedResult<NewsSubscription> {
        val response = api.getSubscriptions(limit, offset)
        return PagedResult(
            items = response.items.map { it.toDomain() },
            count = response.count,
            limit = response.limit,
            offset = response.offset,
            hasNext = response.hasNext,
            hasPrevious = response.hasPrevious,
        )
    }

    suspend fun get(id: String): NewsSubscription =
        api.getSubscriptions(limit = 50, offset = 0).items
            .map { it.toDomain() }
            .first { it.id == id }

    suspend fun create(request: CreateSubscriptionRequest): NewsSubscription =
        api.createSubscription(request.toDto()).toDomain()

    suspend fun patch(id: String, request: PatchSubscriptionRequest): NewsSubscription =
        api.patchSubscription(id, request.toDto()).toDomain()

    suspend fun delete(id: String) {
        api.deleteSubscription(id)
    }

    suspend fun matches(id: String, limit: Int = 20, offset: Int = 0): PagedResult<NewsCard> {
        val response = api.getMatches(id, limit, offset)
        return PagedResult(
            items = response.items.map { it.toDomain() },
            count = response.count,
            limit = response.limit,
            offset = response.offset,
            hasNext = response.hasNext,
            hasPrevious = response.hasPrevious,
        )
    }

    suspend fun matchStory(id: String, activityKey: String): NewsStory =
        api.getMatchStory(id, activityKey).toDomain()

    suspend fun windowMatches(subscriptionId: String, windowId: String): WindowMatches {
        val response = api.getWindowMatches(subscriptionId, windowId)
        return WindowMatches(
            window = response.window.toDomain(),
            page = PagedResult(
                items = response.items.map { it.toDomain() },
                count = response.count,
                limit = response.limit,
                offset = response.offset,
                hasNext = response.hasNext,
                hasPrevious = response.hasPrevious,
            ),
        )
    }
}

@Singleton
class DeviceRepository @Inject constructor(
    private val api: ApiService,
) {
    suspend fun register(fcmToken: String, deviceLabel: String? = "Android"): NotificationDevice =
        api.registerDevice(
            RegisterDeviceDto(platform = "android", fcmToken = fcmToken, deviceLabel = deviceLabel),
        ).toDomain()

    suspend fun revoke(deviceId: String) {
        api.revokeDevice(deviceId)
    }
}
