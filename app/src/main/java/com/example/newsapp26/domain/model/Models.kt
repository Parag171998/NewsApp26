package com.example.newsapp26.domain.model

data class Section(
    val key: String,
    val label: String,
)

data class FilterOption(
    val value: String,
    val label: String,
)

data class NewsCard(
    val activityKey: String,
    val title: String,
    val atAGlance: String,
    val publishedTs: String,
    val sectionLabel: String,
    val readTimeMinutes: Int,
)

data class NewsStory(
    val activityKey: String,
    val title: String,
    val summary: String,
    val source: String,
    val sourceUrl: String,
    val tlp: String,
    val isRansomware: Boolean,
    val actorNames: List<String>,
    val sectionLabel: String,
    val malware: List<String>,
    val tools: List<String>,
    val techniques: List<String>,
    val cves: List<String>,
    val vendors: List<String>,
    val products: List<String>,
    val targetSectors: List<String>,
    val targetCountries: List<String>,
    val publishedTs: String,
    val icounterObservation: String,
    val atAGlance: String,
    val howTheAttackWorks: String,
    val readTimeMinutes: Int,
)

enum class Cadence(val apiValue: String) {
    REALTIME("realtime"),
    HOURLY("hourly"),
    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly"),
    YEARLY("yearly");

    companion object {
        fun fromApi(value: String): Cadence =
            entries.firstOrNull { it.apiValue == value } ?: REALTIME
    }
}

data class NewsSubscription(
    val id: String,
    val name: String,
    val categories: List<String>,
    val actors: List<String>,
    val ransomwareFamilies: List<String>,
    val products: List<String>,
    val tools: List<String>,
    val techniques: List<String>,
    val vendors: List<String>,
    val targetSectors: List<String>,
    val targetCountries: List<String>,
    val cadence: Cadence,
    val cadenceMinute: Int?,
    val cadenceTime: String?,
    val cadenceDayOfWeek: Int?,
    val cadenceDayOfMonth: Int?,
    val cadenceMonth: Int?,
    val timezone: String,
    val nextFireAt: String,
    val isPaused: Boolean,
    val createdAt: String,
    val updatedAt: String,
)

data class PushWindow(
    val id: String,
    val windowStartAt: String,
    val windowEndAt: String,
    val matchedCount: Int,
    val sentAt: String,
)

data class PagedResult<T>(
    val items: List<T>,
    val count: Int,
    val limit: Int,
    val offset: Int,
    val hasNext: Boolean,
    val hasPrevious: Boolean,
)

data class WindowMatches(
    val window: PushWindow,
    val page: PagedResult<NewsCard>,
)

data class NotificationDevice(
    val id: String,
    val platform: String,
    val deviceLabel: String?,
    val createdAt: String,
    val updatedAt: String,
    val lastSeenAt: String,
    val revokedAt: String?,
)

data class CreateSubscriptionRequest(
    val name: String,
    val categories: List<String> = emptyList(),
    val actors: List<String> = emptyList(),
    val ransomwareFamilies: List<String> = emptyList(),
    val products: List<String> = emptyList(),
    val tools: List<String> = emptyList(),
    val techniques: List<String> = emptyList(),
    val vendors: List<String> = emptyList(),
    val targetSectors: List<String> = emptyList(),
    val targetCountries: List<String> = emptyList(),
    val cadence: Cadence,
    val cadenceMinute: Int? = null,
    val cadenceTime: String? = null,
    val cadenceDayOfWeek: Int? = null,
    val cadenceDayOfMonth: Int? = null,
    val cadenceMonth: Int? = null,
    val timezone: String = "UTC",
)

data class PatchSubscriptionRequest(
    val name: String? = null,
    val categories: List<String>? = null,
    val actors: List<String>? = null,
    val ransomwareFamilies: List<String>? = null,
    val products: List<String>? = null,
    val tools: List<String>? = null,
    val techniques: List<String>? = null,
    val vendors: List<String>? = null,
    val targetSectors: List<String>? = null,
    val targetCountries: List<String>? = null,
    val cadence: Cadence? = null,
    val cadenceMinute: Int? = null,
    val cadenceTime: String? = null,
    val cadenceDayOfWeek: Int? = null,
    val cadenceDayOfMonth: Int? = null,
    val cadenceMonth: Int? = null,
    val timezone: String? = null,
    val isPaused: Boolean? = null,
    val clearCadenceExtras: Boolean = false,
)
