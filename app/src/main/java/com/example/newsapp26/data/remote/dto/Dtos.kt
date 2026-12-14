package com.example.newsapp26.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class SectionsResponseDto(
    val items: List<SectionDto>,
)

@Serializable
data class SectionDto(
    val key: String,
    val label: String,
)

@Serializable
data class FilterOptionsResponseDto(
    val items: List<FilterOptionDto>,
)

@Serializable
data class FilterOptionDto(
    val value: String,
    val label: String,
)

@Serializable
data class NewsListResponseDto(
    val count: Int,
    val page: Int = 1,
    val size: Int,
    @SerialName("total_pages") val totalPages: Int,
    val limit: Int,
    val offset: Int,
    @SerialName("has_next") val hasNext: Boolean,
    @SerialName("has_previous") val hasPrevious: Boolean,
    @SerialName("is_expand") val isExpand: Boolean = false,
    val items: List<JsonElement>,
)

@Serializable
data class NewsCardDto(
    @SerialName("activity_key") val activityKey: String,
    val title: String,
    @SerialName("at_a_glance") val atAGlance: String,
    @SerialName("published_ts") val publishedTs: String,
    @SerialName("section_label") val sectionLabel: String,
    @SerialName("read_time_minutes") val readTimeMinutes: Int,
)

@Serializable
data class NewsStoryDto(
    @SerialName("activity_key") val activityKey: String,
    val title: String,
    val summary: String = "",
    val source: String = "",
    @SerialName("source_url") val sourceUrl: String = "",
    val tlp: String = "Clear",
    @SerialName("is_ransomware") val isRansomware: Boolean = false,
    @SerialName("actor_names") val actorNames: List<String> = emptyList(),
    @SerialName("section_label") val sectionLabel: String = "",
    val malware: List<String> = emptyList(),
    val tools: List<String> = emptyList(),
    val techniques: List<String> = emptyList(),
    val cves: List<String> = emptyList(),
    val vendors: List<String> = emptyList(),
    val products: List<String> = emptyList(),
    @SerialName("target_sectors") val targetSectors: List<String> = emptyList(),
    @SerialName("target_countries") val targetCountries: List<String> = emptyList(),
    @SerialName("published_ts") val publishedTs: String = "",
    @SerialName("icounter_observation") val icounterObservation: String = "",
    @SerialName("at_a_glance") val atAGlance: String = "",
    @SerialName("how_the_attack_works") val howTheAttackWorks: String = "",
    @SerialName("read_time_minutes") val readTimeMinutes: Int = 0,
)

@Serializable
data class SubscriptionListResponseDto(
    val count: Int,
    val page: Int = 1,
    val size: Int,
    @SerialName("total_pages") val totalPages: Int,
    val limit: Int,
    val offset: Int,
    @SerialName("has_next") val hasNext: Boolean,
    @SerialName("has_previous") val hasPrevious: Boolean,
    val items: List<SubscriptionDto>,
)

@Serializable
data class SubscriptionDto(
    val id: String,
    val name: String,
    val categories: List<String> = emptyList(),
    val actors: List<String> = emptyList(),
    @SerialName("ransomware_families") val ransomwareFamilies: List<String> = emptyList(),
    val products: List<String> = emptyList(),
    val tools: List<String> = emptyList(),
    val techniques: List<String> = emptyList(),
    val vendors: List<String> = emptyList(),
    @SerialName("target_sectors") val targetSectors: List<String> = emptyList(),
    @SerialName("target_countries") val targetCountries: List<String> = emptyList(),
    val cadence: String,
    @SerialName("cadence_minute") val cadenceMinute: Int? = null,
    @SerialName("cadence_time") val cadenceTime: String? = null,
    @SerialName("cadence_day_of_week") val cadenceDayOfWeek: Int? = null,
    @SerialName("cadence_day_of_month") val cadenceDayOfMonth: Int? = null,
    @SerialName("cadence_month") val cadenceMonth: Int? = null,
    val timezone: String = "UTC",
    @SerialName("next_fire_at") val nextFireAt: String = "",
    @SerialName("is_paused") val isPaused: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class CreateSubscriptionDto(
    val name: String,
    val categories: List<String> = emptyList(),
    val actors: List<String> = emptyList(),
    @SerialName("ransomware_families") val ransomwareFamilies: List<String> = emptyList(),
    val products: List<String> = emptyList(),
    val tools: List<String> = emptyList(),
    val techniques: List<String> = emptyList(),
    val vendors: List<String> = emptyList(),
    @SerialName("target_sectors") val targetSectors: List<String> = emptyList(),
    @SerialName("target_countries") val targetCountries: List<String> = emptyList(),
    val cadence: String,
    @SerialName("cadence_minute") val cadenceMinute: Int? = null,
    @SerialName("cadence_time") val cadenceTime: String? = null,
    @SerialName("cadence_day_of_week") val cadenceDayOfWeek: Int? = null,
    @SerialName("cadence_day_of_month") val cadenceDayOfMonth: Int? = null,
    @SerialName("cadence_month") val cadenceMonth: Int? = null,
    val timezone: String = "UTC",
)

@Serializable
data class PatchSubscriptionDto(
    val name: String? = null,
    val categories: List<String>? = null,
    val actors: List<String>? = null,
    @SerialName("ransomware_families") val ransomwareFamilies: List<String>? = null,
    val products: List<String>? = null,
    val tools: List<String>? = null,
    val techniques: List<String>? = null,
    val vendors: List<String>? = null,
    @SerialName("target_sectors") val targetSectors: List<String>? = null,
    @SerialName("target_countries") val targetCountries: List<String>? = null,
    val cadence: String? = null,
    @SerialName("cadence_minute") val cadenceMinute: Int? = null,
    @SerialName("cadence_time") val cadenceTime: String? = null,
    @SerialName("cadence_day_of_week") val cadenceDayOfWeek: Int? = null,
    @SerialName("cadence_day_of_month") val cadenceDayOfMonth: Int? = null,
    @SerialName("cadence_month") val cadenceMonth: Int? = null,
    val timezone: String? = null,
    @SerialName("is_paused") val isPaused: Boolean? = null,
)

@Serializable
data class MatchesResponseDto(
    val count: Int,
    val page: Int = 1,
    val size: Int,
    @SerialName("total_pages") val totalPages: Int,
    val limit: Int,
    val offset: Int,
    @SerialName("has_next") val hasNext: Boolean,
    @SerialName("has_previous") val hasPrevious: Boolean,
    val items: List<NewsCardDto>,
)

@Serializable
data class WindowMatchesResponseDto(
    val count: Int,
    val page: Int = 1,
    val size: Int,
    @SerialName("total_pages") val totalPages: Int,
    val limit: Int,
    val offset: Int,
    @SerialName("has_next") val hasNext: Boolean,
    @SerialName("has_previous") val hasPrevious: Boolean,
    val window: PushWindowDto,
    val items: List<NewsCardDto>,
)

@Serializable
data class PushWindowDto(
    val id: String,
    @SerialName("window_start_at") val windowStartAt: String,
    @SerialName("window_end_at") val windowEndAt: String,
    @SerialName("matched_count") val matchedCount: Int,
    @SerialName("sent_at") val sentAt: String,
)

@Serializable
data class RegisterDeviceDto(
    val platform: String,
    @SerialName("fcm_token") val fcmToken: String,
    @SerialName("device_label") val deviceLabel: String? = null,
)

@Serializable
data class NotificationDeviceDto(
    val id: String,
    val platform: String,
    @SerialName("device_label") val deviceLabel: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("last_seen_at") val lastSeenAt: String,
    @SerialName("revoked_at") val revokedAt: String? = null,
)

@Serializable
data class RevokeStatusDto(
    val status: String,
)
