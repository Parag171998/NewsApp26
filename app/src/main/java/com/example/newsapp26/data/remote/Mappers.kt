package com.example.newsapp26.data.remote

import com.example.newsapp26.data.remote.dto.CreateSubscriptionDto
import com.example.newsapp26.data.remote.dto.FilterOptionDto
import com.example.newsapp26.data.remote.dto.NewsCardDto
import com.example.newsapp26.data.remote.dto.NewsStoryDto
import com.example.newsapp26.data.remote.dto.NotificationDeviceDto
import com.example.newsapp26.data.remote.dto.PatchSubscriptionDto
import com.example.newsapp26.data.remote.dto.PushWindowDto
import com.example.newsapp26.data.remote.dto.SectionDto
import com.example.newsapp26.data.remote.dto.SubscriptionDto
import com.example.newsapp26.domain.model.Cadence
import com.example.newsapp26.domain.model.CreateSubscriptionRequest
import com.example.newsapp26.domain.model.FilterOption
import com.example.newsapp26.domain.model.NewsCard
import com.example.newsapp26.domain.model.NewsStory
import com.example.newsapp26.domain.model.NewsSubscription
import com.example.newsapp26.domain.model.NotificationDevice
import com.example.newsapp26.domain.model.PatchSubscriptionRequest
import com.example.newsapp26.domain.model.PushWindow
import com.example.newsapp26.domain.model.Section

fun SectionDto.toDomain() = Section(key, label)
fun FilterOptionDto.toDomain() = FilterOption(value, label)

fun NewsCardDto.toDomain() = NewsCard(
    activityKey = activityKey,
    title = title,
    atAGlance = atAGlance,
    publishedTs = publishedTs,
    sectionLabel = sectionLabel,
    readTimeMinutes = readTimeMinutes,
)

fun NewsStoryDto.toDomain() = NewsStory(
    activityKey = activityKey,
    title = title,
    summary = summary,
    source = source,
    sourceUrl = sourceUrl,
    tlp = tlp,
    isRansomware = isRansomware,
    actorNames = actorNames,
    sectionLabel = sectionLabel,
    malware = malware,
    tools = tools,
    techniques = techniques,
    cves = cves,
    vendors = vendors,
    products = products,
    targetSectors = targetSectors,
    targetCountries = targetCountries,
    publishedTs = publishedTs,
    icounterObservation = icounterObservation,
    atAGlance = atAGlance,
    howTheAttackWorks = howTheAttackWorks,
    readTimeMinutes = readTimeMinutes,
)

fun NewsCard.toDto() = NewsCardDto(
    activityKey = activityKey,
    title = title,
    atAGlance = atAGlance,
    publishedTs = publishedTs,
    sectionLabel = sectionLabel,
    readTimeMinutes = readTimeMinutes,
)

fun NewsStory.toDto() = NewsStoryDto(
    activityKey = activityKey,
    title = title,
    summary = summary,
    source = source,
    sourceUrl = sourceUrl,
    tlp = tlp,
    isRansomware = isRansomware,
    actorNames = actorNames,
    sectionLabel = sectionLabel,
    malware = malware,
    tools = tools,
    techniques = techniques,
    cves = cves,
    vendors = vendors,
    products = products,
    targetSectors = targetSectors,
    targetCountries = targetCountries,
    publishedTs = publishedTs,
    icounterObservation = icounterObservation,
    atAGlance = atAGlance,
    howTheAttackWorks = howTheAttackWorks,
    readTimeMinutes = readTimeMinutes,
)

fun SubscriptionDto.toDomain() = NewsSubscription(
    id = id,
    name = name,
    categories = categories,
    actors = actors,
    ransomwareFamilies = ransomwareFamilies,
    products = products,
    tools = tools,
    techniques = techniques,
    vendors = vendors,
    targetSectors = targetSectors,
    targetCountries = targetCountries,
    cadence = Cadence.fromApi(cadence),
    cadenceMinute = cadenceMinute,
    cadenceTime = cadenceTime,
    cadenceDayOfWeek = cadenceDayOfWeek,
    cadenceDayOfMonth = cadenceDayOfMonth,
    cadenceMonth = cadenceMonth,
    timezone = timezone,
    nextFireAt = nextFireAt,
    isPaused = isPaused,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun NewsSubscription.toDto() = SubscriptionDto(
    id = id,
    name = name,
    categories = categories,
    actors = actors,
    ransomwareFamilies = ransomwareFamilies,
    products = products,
    tools = tools,
    techniques = techniques,
    vendors = vendors,
    targetSectors = targetSectors,
    targetCountries = targetCountries,
    cadence = cadence.apiValue,
    cadenceMinute = cadenceMinute,
    cadenceTime = cadenceTime,
    cadenceDayOfWeek = cadenceDayOfWeek,
    cadenceDayOfMonth = cadenceDayOfMonth,
    cadenceMonth = cadenceMonth,
    timezone = timezone,
    nextFireAt = nextFireAt,
    isPaused = isPaused,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun CreateSubscriptionRequest.toDto() = CreateSubscriptionDto(
    name = name,
    categories = categories,
    actors = actors,
    ransomwareFamilies = ransomwareFamilies,
    products = products,
    tools = tools,
    techniques = techniques,
    vendors = vendors,
    targetSectors = targetSectors,
    targetCountries = targetCountries,
    cadence = cadence.apiValue,
    cadenceMinute = cadenceMinute,
    cadenceTime = cadenceTime,
    cadenceDayOfWeek = cadenceDayOfWeek,
    cadenceDayOfMonth = cadenceDayOfMonth,
    cadenceMonth = cadenceMonth,
    timezone = timezone,
)

fun PatchSubscriptionRequest.toDto() = PatchSubscriptionDto(
    name = name,
    categories = categories,
    actors = actors,
    ransomwareFamilies = ransomwareFamilies,
    products = products,
    tools = tools,
    techniques = techniques,
    vendors = vendors,
    targetSectors = targetSectors,
    targetCountries = targetCountries,
    cadence = cadence?.apiValue,
    cadenceMinute = cadenceMinute,
    cadenceTime = cadenceTime,
    cadenceDayOfWeek = cadenceDayOfWeek,
    cadenceDayOfMonth = cadenceDayOfMonth,
    cadenceMonth = cadenceMonth,
    timezone = timezone,
    isPaused = isPaused,
)

fun CreateSubscriptionDto.toDomainRequest() = CreateSubscriptionRequest(
    name = name,
    categories = categories,
    actors = actors,
    ransomwareFamilies = ransomwareFamilies,
    products = products,
    tools = tools,
    techniques = techniques,
    vendors = vendors,
    targetSectors = targetSectors,
    targetCountries = targetCountries,
    cadence = Cadence.fromApi(cadence),
    cadenceMinute = cadenceMinute,
    cadenceTime = cadenceTime,
    cadenceDayOfWeek = cadenceDayOfWeek,
    cadenceDayOfMonth = cadenceDayOfMonth,
    cadenceMonth = cadenceMonth,
    timezone = timezone,
)

fun PatchSubscriptionDto.toDomainRequest() = PatchSubscriptionRequest(
    name = name,
    categories = categories,
    actors = actors,
    ransomwareFamilies = ransomwareFamilies,
    products = products,
    tools = tools,
    techniques = techniques,
    vendors = vendors,
    targetSectors = targetSectors,
    targetCountries = targetCountries,
    cadence = cadence?.let { Cadence.fromApi(it) },
    cadenceMinute = cadenceMinute,
    cadenceTime = cadenceTime,
    cadenceDayOfWeek = cadenceDayOfWeek,
    cadenceDayOfMonth = cadenceDayOfMonth,
    cadenceMonth = cadenceMonth,
    timezone = timezone,
    isPaused = isPaused,
)

fun PushWindowDto.toDomain() = PushWindow(
    id = id,
    windowStartAt = windowStartAt,
    windowEndAt = windowEndAt,
    matchedCount = matchedCount,
    sentAt = sentAt,
)

fun PushWindow.toDto() = PushWindowDto(
    id = id,
    windowStartAt = windowStartAt,
    windowEndAt = windowEndAt,
    matchedCount = matchedCount,
    sentAt = sentAt,
)

fun NotificationDeviceDto.toDomain() = NotificationDevice(
    id = id,
    platform = platform,
    deviceLabel = deviceLabel,
    createdAt = createdAt,
    updatedAt = updatedAt,
    lastSeenAt = lastSeenAt,
    revokedAt = revokedAt,
)

fun NotificationDevice.toDto() = NotificationDeviceDto(
    id = id,
    platform = platform,
    deviceLabel = deviceLabel,
    createdAt = createdAt,
    updatedAt = updatedAt,
    lastSeenAt = lastSeenAt,
    revokedAt = revokedAt,
)

fun Section.toDto() = SectionDto(key, label)
fun FilterOption.toDto() = FilterOptionDto(value, label)
