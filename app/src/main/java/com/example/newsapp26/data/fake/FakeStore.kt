package com.example.newsapp26.data.fake

import android.util.Log
import com.example.newsapp26.domain.model.Cadence
import com.example.newsapp26.domain.model.CreateSubscriptionRequest
import com.example.newsapp26.domain.model.FilterOption
import com.example.newsapp26.domain.model.NewsCard
import com.example.newsapp26.domain.model.NewsStory
import com.example.newsapp26.domain.model.NewsSubscription
import com.example.newsapp26.domain.model.NotificationDevice
import com.example.newsapp26.domain.model.PagedResult
import com.example.newsapp26.domain.model.PatchSubscriptionRequest
import com.example.newsapp26.domain.model.PushWindow
import com.example.newsapp26.domain.model.Section
import com.example.newsapp26.domain.model.WindowMatches
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeStore @Inject constructor() {

    private val stories: List<NewsStory> = SeedData.buildStories()
    private val subscriptions = SeedData.buildSubscriptions().associateBy { it.id }.toMutableMap()
    private val deletedIds = mutableSetOf<String>()
    private val devices = ConcurrentHashMap<String, NotificationDevice>()
    private val tokenToDeviceId = ConcurrentHashMap<String, String>()

    private val seededWindow: PushWindow
    private val seededWindowStoryKeys: List<String>

    init {
        val (window, keys) = SeedData.buildSeededWindow(stories)
        seededWindow = window
        seededWindowStoryKeys = keys
    }

    fun sections(sort: String?): List<Section> {
        val base = SeedData.sections
        return when (sort) {
            "asc", "desc" -> {
                val newestBySection = stories
                    .groupBy { sectionKeyForLabel(it.sectionLabel) }
                    .mapValues { (_, list) -> list.maxOf { Instant.parse(it.publishedTs) } }
                val sorted = base.sortedBy { newestBySection[it.key] ?: Instant.EPOCH }
                if (sort == "desc") sorted.reversed() else sorted
            }
            else -> base.sortedBy { it.label }
        }
    }

    fun filterOptions(field: String, q: String?, sort: String?): List<FilterOption> {
        val values: List<String> = when (field) {
            "categories" -> SeedData.sections.map { it.key }
            "actors" -> SeedData.actors
            "ransomware_families" -> SeedData.ransomwareFamilies
            "products" -> SeedData.products
            "vendors" -> SeedData.vendors
            "tools" -> SeedData.tools
            "techniques" -> SeedData.techniques
            "target_sectors" -> SeedData.targetSectors
            "target_countries" -> SeedData.targetCountries
            else -> emptyList()
        }
        val filtered = values
            .filter { q.isNullOrBlank() || it.startsWith(q, ignoreCase = true) }
            .distinct()
        val options = filtered.map { value ->
            if (field == "categories") {
                val label = SeedData.sections.firstOrNull { it.key == value }?.label ?: value
                FilterOption(value, label)
            } else {
                FilterOption(value, value)
            }
        }
        return if (sort == "asc") options.sortedBy { it.label } else options.sortedByDescending { it.label }
    }

    fun listNews(
        limit: Int,
        offset: Int,
        sectionKey: String?,
        q: String?,
        expand: Boolean,
    ): PagedResult<Any> {
        var filtered = stories.asSequence()
        if (!sectionKey.isNullOrBlank()) {
            val label = SeedData.sections.firstOrNull { it.key == sectionKey }?.label
            if (label != null) {
                filtered = filtered.filter { it.sectionLabel == label }
            }
        }
        if (!q.isNullOrBlank()) {
            val needle = q.lowercase()
            filtered = filtered.filter {
                it.title.lowercase().contains(needle) ||
                    it.atAGlance.lowercase().contains(needle) ||
                    it.summary.lowercase().contains(needle)
            }
        }
        val all = filtered.toList()
        val pageItems = all.drop(offset).take(limit)
        val mapped: List<Any> = if (expand) pageItems else pageItems.map { it.toCard() }
        return pageOf(mapped, all.size, limit, offset)
    }

    fun story(activityKey: String, expand: Boolean): Any? {
        val story = stories.firstOrNull { it.activityKey == activityKey } ?: return null
        return if (expand) story else story.toCard()
    }

    fun listSubscriptions(limit: Int, offset: Int): PagedResult<NewsSubscription> {
        val all = subscriptions.values
            .filter { it.id !in deletedIds }
            .sortedByDescending { Instant.parse(it.createdAt) }
        Log.d(
            TAG,
            "FakeStore.listSubscriptions total=${all.size} " +
                "names=${all.map { it.name }} limit=$limit offset=$offset",
        )
        return pageOf(all.drop(offset).take(limit), all.size, limit, offset)
    }

    fun getSubscription(id: String): NewsSubscription? =
        subscriptions[id]?.takeIf { id !in deletedIds }

    fun createSubscription(request: CreateSubscriptionRequest): NewsSubscription {
        val now = Instant.now()
        val sub = NewsSubscription(
            id = SeedData.newId(),
            name = request.name,
            categories = request.categories,
            actors = request.actors,
            ransomwareFamilies = request.ransomwareFamilies,
            products = request.products,
            tools = request.tools,
            techniques = request.techniques,
            vendors = request.vendors,
            targetSectors = request.targetSectors,
            targetCountries = request.targetCountries,
            cadence = request.cadence,
            cadenceMinute = request.cadenceMinute,
            cadenceTime = request.cadenceTime,
            cadenceDayOfWeek = request.cadenceDayOfWeek,
            cadenceDayOfMonth = request.cadenceDayOfMonth,
            cadenceMonth = request.cadenceMonth,
            timezone = request.timezone,
            nextFireAt = computeNextFire(request.cadence, request.cadenceMinute, request.cadenceTime, request.cadenceDayOfWeek, request.cadenceDayOfMonth, request.cadenceMonth, request.timezone, now),
            isPaused = false,
            createdAt = now.toString(),
            updatedAt = now.toString(),
        )
        subscriptions[sub.id] = sub
        Log.d(
            TAG,
            "FakeStore.createSubscription id=${sub.id} name='${sub.name}' " +
                "categories=${sub.categories} storeSize=${subscriptions.size}",
        )
        return sub
    }

    fun patchSubscription(id: String, patch: PatchSubscriptionRequest): NewsSubscription? {
        val current = getSubscription(id) ?: return null
        val now = Instant.now()
        var next = current.copy(
            name = patch.name ?: current.name,
            categories = patch.categories ?: current.categories,
            actors = patch.actors ?: current.actors,
            ransomwareFamilies = patch.ransomwareFamilies ?: current.ransomwareFamilies,
            products = patch.products ?: current.products,
            tools = patch.tools ?: current.tools,
            techniques = patch.techniques ?: current.techniques,
            vendors = patch.vendors ?: current.vendors,
            targetSectors = patch.targetSectors ?: current.targetSectors,
            targetCountries = patch.targetCountries ?: current.targetCountries,
            timezone = patch.timezone ?: current.timezone,
            isPaused = patch.isPaused ?: current.isPaused,
            updatedAt = now.toString(),
        )
        if (patch.cadence != null) {
            next = next.copy(
                cadence = patch.cadence,
                cadenceMinute = if (patch.cadence == Cadence.HOURLY) patch.cadenceMinute else null,
                cadenceTime = if (patch.cadence != Cadence.REALTIME && patch.cadence != Cadence.HOURLY) patch.cadenceTime else null,
                cadenceDayOfWeek = if (patch.cadence == Cadence.WEEKLY) patch.cadenceDayOfWeek else null,
                cadenceDayOfMonth = if (patch.cadence == Cadence.MONTHLY || patch.cadence == Cadence.YEARLY) patch.cadenceDayOfMonth else null,
                cadenceMonth = if (patch.cadence == Cadence.YEARLY) patch.cadenceMonth else null,
            )
        }
        val cadenceChanged = patch.cadence != null || patch.timezone != null ||
            (patch.isPaused == false && current.isPaused)
        if (cadenceChanged) {
            next = next.copy(
                nextFireAt = computeNextFire(
                    next.cadence,
                    next.cadenceMinute,
                    next.cadenceTime,
                    next.cadenceDayOfWeek,
                    next.cadenceDayOfMonth,
                    next.cadenceMonth,
                    next.timezone,
                    now,
                ),
            )
        }
        if (!hasAnyFilter(next)) return null
        subscriptions[id] = next
        return next
    }

    fun deleteSubscription(id: String): Boolean {
        if (getSubscription(id) == null) return false
        deletedIds += id
        return true
    }

    fun matches(subscriptionId: String, limit: Int, offset: Int): PagedResult<NewsCard>? {
        val sub = getSubscription(subscriptionId) ?: return null
        val matched = stories.filter { matchesFilters(it, sub) }.map { it.toCard() }
        return pageOf(matched.drop(offset).take(limit), matched.size, limit, offset)
    }

    fun matchStory(subscriptionId: String, activityKey: String, expand: Boolean): Any? {
        getSubscription(subscriptionId) ?: return null
        return story(activityKey, expand)
    }

    fun windowMatches(subscriptionId: String, windowId: String, limit: Int, offset: Int): WindowMatches? {
        if (subscriptionId != SeedIds.SUBSCRIPTION_ID || windowId != SeedIds.WINDOW_ID) {
            // Still allow lookup if subscription exists and window is seeded
            if (windowId != SeedIds.WINDOW_ID) return null
            getSubscription(subscriptionId) ?: return null
        }
        val cards = seededWindowStoryKeys.mapNotNull { key ->
            stories.firstOrNull { it.activityKey == key }?.toCard()
        }
        return WindowMatches(
            window = seededWindow,
            page = pageOf(cards.drop(offset).take(limit), cards.size, limit, offset),
        )
    }

    fun registerDevice(platform: String, fcmToken: String, deviceLabel: String?): NotificationDevice {
        val now = Instant.now().toString()
        val existingId = tokenToDeviceId[fcmToken]
        val id = existingId ?: UUID.randomUUID().toString()
        val device = NotificationDevice(
            id = id,
            platform = platform,
            deviceLabel = deviceLabel,
            createdAt = devices[id]?.createdAt ?: now,
            updatedAt = now,
            lastSeenAt = now,
            revokedAt = null,
        )
        devices[id] = device
        tokenToDeviceId[fcmToken] = id
        return device
    }

    fun revokeDevice(deviceId: String): Boolean {
        val device = devices[deviceId] ?: return false
        devices[deviceId] = device.copy(revokedAt = Instant.now().toString())
        return true
    }

    private fun hasAnyFilter(sub: NewsSubscription): Boolean =
        listOf(
            sub.categories, sub.actors, sub.ransomwareFamilies, sub.products, sub.tools,
            sub.techniques, sub.vendors, sub.targetSectors, sub.targetCountries,
        ).any { it.isNotEmpty() }

    private fun matchesFilters(story: NewsStory, sub: NewsSubscription): Boolean {
        fun List<String>.matchesAny(storyValues: List<String>): Boolean =
            isEmpty() || any { filter -> storyValues.any { it.equals(filter, ignoreCase = true) } }

        val sectionKey = sectionKeyForLabel(story.sectionLabel)
        if (sub.categories.isNotEmpty() && sub.categories.none { it.equals(sectionKey, ignoreCase = true) }) {
            return false
        }
        if (!sub.actors.matchesAny(story.actorNames)) return false
        if (!sub.ransomwareFamilies.matchesAny(story.malware)) return false
        if (!sub.products.matchesAny(story.products)) return false
        if (!sub.tools.matchesAny(story.tools)) return false
        if (!sub.techniques.matchesAny(story.techniques)) return false
        if (!sub.vendors.matchesAny(story.vendors)) return false
        if (!sub.targetSectors.matchesAny(story.targetSectors)) return false
        if (!sub.targetCountries.matchesAny(story.targetCountries)) return false
        return hasAnyFilter(sub)
    }

    private fun sectionKeyForLabel(label: String): String =
        SeedData.sections.firstOrNull { it.label == label }?.key.orEmpty()

    private fun NewsStory.toCard() = NewsCard(
        activityKey = activityKey,
        title = title,
        atAGlance = atAGlance,
        publishedTs = publishedTs,
        sectionLabel = sectionLabel,
        readTimeMinutes = readTimeMinutes,
    )

    private fun <T> pageOf(items: List<T>, count: Int, limit: Int, offset: Int) = PagedResult(
        items = items,
        count = count,
        limit = limit,
        offset = offset,
        hasNext = offset + items.size < count,
        hasPrevious = offset > 0,
    )

    private fun computeNextFire(
        cadence: Cadence,
        minute: Int?,
        time: String?,
        dayOfWeek: Int?,
        dayOfMonth: Int?,
        month: Int?,
        timezone: String,
        now: Instant,
    ): String {
        val zone = runCatching { ZoneId.of(timezone) }.getOrDefault(ZoneId.of("UTC"))
        var zoned = ZonedDateTime.ofInstant(now, zone).plusMinutes(1)
        return when (cadence) {
            Cadence.REALTIME -> now.plus(1, ChronoUnit.MINUTES).toString()
            Cadence.HOURLY -> {
                val m = minute ?: 0
                if (zoned.minute >= m) zoned = zoned.plusHours(1)
                zoned.withMinute(m).withSecond(0).withNano(0).toInstant().toString()
            }
            Cadence.DAILY, Cadence.WEEKLY, Cadence.MONTHLY, Cadence.YEARLY -> {
                val (h, mi) = parseTime(time)
                when (cadence) {
                    Cadence.DAILY -> {
                        var next = zoned.withHour(h).withMinute(mi).withSecond(0).withNano(0)
                        if (!next.isAfter(zoned)) next = next.plusDays(1)
                        next.toInstant().toString()
                    }
                    Cadence.WEEKLY -> {
                        val target = ((dayOfWeek ?: 0) % 7) + 1 // Monday=1 in DayOfWeek
                        var next = zoned.withHour(h).withMinute(mi).withSecond(0).withNano(0)
                        while (next.dayOfWeek.value != target || !next.isAfter(zoned)) {
                            next = next.plusDays(1)
                        }
                        next.toInstant().toString()
                    }
                    Cadence.MONTHLY -> {
                        val dom = (dayOfMonth ?: 1).coerceIn(1, 28)
                        var next = zoned.withDayOfMonth(dom).withHour(h).withMinute(mi).withSecond(0).withNano(0)
                        if (!next.isAfter(zoned)) next = next.plusMonths(1).withDayOfMonth(dom)
                        next.toInstant().toString()
                    }
                    Cadence.YEARLY -> {
                        val mon = (month ?: 1).coerceIn(1, 12)
                        val dom = (dayOfMonth ?: 1).coerceIn(1, 28)
                        var next = zoned.withMonth(mon).withDayOfMonth(dom).withHour(h).withMinute(mi).withSecond(0).withNano(0)
                        if (!next.isAfter(zoned)) next = next.plusYears(1)
                        next.toInstant().toString()
                    }
                    else -> now.plus(1, ChronoUnit.HOURS).toString()
                }
            }
        }
    }

    private fun parseTime(time: String?): Pair<Int, Int> {
        val parts = time?.split(":") ?: return 9 to 0
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h.coerceIn(0, 23) to m.coerceIn(0, 59)
    }

    private companion object {
        const val TAG = "DebugAlerts"
    }
}
