package com.example.newsapp26.data.remote

import com.example.newsapp26.data.remote.dto.CreateSubscriptionDto
import com.example.newsapp26.data.remote.dto.FilterOptionsResponseDto
import com.example.newsapp26.data.remote.dto.MatchesResponseDto
import com.example.newsapp26.data.remote.dto.NewsListResponseDto
import com.example.newsapp26.data.remote.dto.NewsStoryDto
import com.example.newsapp26.data.remote.dto.NotificationDeviceDto
import com.example.newsapp26.data.remote.dto.PatchSubscriptionDto
import com.example.newsapp26.data.remote.dto.RegisterDeviceDto
import com.example.newsapp26.data.remote.dto.RevokeStatusDto
import com.example.newsapp26.data.remote.dto.SectionsResponseDto
import com.example.newsapp26.data.remote.dto.SubscriptionDto
import com.example.newsapp26.data.remote.dto.SubscriptionListResponseDto
import com.example.newsapp26.data.remote.dto.WindowMatchesResponseDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @GET("cyber-news/sections")
    suspend fun getSections(@Query("sort") sort: String? = null): SectionsResponseDto

    @GET("cyber-news/filter-options")
    suspend fun getFilterOptions(
        @Query("field") field: String,
        @Query("q") q: String? = null,
        @Query("sort") sort: String? = null,
    ): FilterOptionsResponseDto

    @GET("cyber-news")
    suspend fun getNews(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("section_key") sectionKey: String? = null,
        @Query("q") q: String? = null,
        @Query("is_expand") isExpand: Boolean = false,
    ): NewsListResponseDto

    @GET("cyber-news/{activity_key}")
    suspend fun getStory(
        @Path("activity_key", encoded = true) activityKey: String,
        @Query("is_expand") isExpand: Boolean = true,
    ): NewsStoryDto

    @POST("notification-devices")
    suspend fun registerDevice(@Body body: RegisterDeviceDto): NotificationDeviceDto

    @DELETE("notification-devices/{device_id}")
    suspend fun revokeDevice(@Path("device_id") deviceId: String): RevokeStatusDto

    @GET("news-subscriptions")
    suspend fun getSubscriptions(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
    ): SubscriptionListResponseDto

    @POST("news-subscriptions")
    suspend fun createSubscription(@Body body: CreateSubscriptionDto): SubscriptionDto

    @PATCH("news-subscriptions/{id}")
    suspend fun patchSubscription(
        @Path("id") id: String,
        @Body body: PatchSubscriptionDto,
    ): SubscriptionDto

    @DELETE("news-subscriptions/{id}")
    suspend fun deleteSubscription(@Path("id") id: String)

    @GET("news-subscriptions/{id}/matches")
    suspend fun getMatches(
        @Path("id") id: String,
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
    ): MatchesResponseDto

    @GET("news-subscriptions/{id}/matches/{activity_key}")
    suspend fun getMatchStory(
        @Path("id") id: String,
        @Path("activity_key", encoded = true) activityKey: String,
        @Query("is_expand") isExpand: Boolean = true,
    ): NewsStoryDto

    @GET("news-subscriptions/{id}/windows/{window_id}/matches")
    suspend fun getWindowMatches(
        @Path("id") id: String,
        @Path("window_id") windowId: String,
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
    ): WindowMatchesResponseDto
}
