package com.example.newsapp26.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.newsapp26.domain.model.Cadence
import com.example.newsapp26.domain.model.FilterOption
import com.example.newsapp26.domain.model.NewsCard
import com.example.newsapp26.domain.model.NewsStory
import com.example.newsapp26.domain.model.NewsSubscription
import com.example.newsapp26.domain.model.PushWindow
import com.example.newsapp26.domain.model.Section
import com.example.newsapp26.ui.theme.NewsApp26Theme

@Composable
fun NewsPreviewTheme(content: @Composable () -> Unit) {
    NewsApp26Theme(darkTheme = false, dynamicColor = false, content = content)
}

object PreviewData {
    val sections = listOf(
        Section("incidents_and_breaches", "Incidents and Breaches"),
        Section("ransomware_activity", "Ransomware Activity"),
        Section("notable_vulnerabilities", "Notable Vulnerabilities"),
    )

    val card = NewsCard(
        activityKey = "preview_story_1",
        title = "Ransomware group claims breach of regional hospital network",
        atAGlance = "A ransomware group listed the network on its leak site and published sample records.",
        publishedTs = "2026-10-23T13:32:00Z",
        sectionLabel = "Incidents and Breaches",
        readTimeMinutes = 3,
    )

    val cards = listOf(
        card,
        card.copy(
            activityKey = "preview_story_2",
            title = "Critical VPN appliance flaw actively exploited",
            sectionLabel = "Notable Vulnerabilities",
            readTimeMinutes = 4,
        ),
    )

    val story = NewsStory(
        activityKey = card.activityKey,
        title = card.title,
        summary = "The group posted the victim on its leak site and released sample records.",
        source = "rss_feed",
        sourceUrl = "https://example.com/article",
        tlp = "Clear",
        isRansomware = true,
        actorNames = listOf("LockBit"),
        sectionLabel = card.sectionLabel,
        malware = listOf("LockBit 3.0"),
        tools = listOf("Cobalt Strike"),
        techniques = listOf("T1486"),
        cves = listOf("CVE-2026-12345"),
        vendors = listOf("Fortinet"),
        products = listOf("FortiOS"),
        targetSectors = listOf("Healthcare"),
        targetCountries = listOf("India"),
        publishedTs = card.publishedTs,
        icounterObservation = "Observed exploitation of the edge device before encryption.",
        atAGlance = card.atAGlance,
        howTheAttackWorks = "Initial access through an exposed VPN appliance, then credential theft and encryption.",
        readTimeMinutes = 3,
    )

    val subscription = NewsSubscription(
        id = "8127922c-a1f5-47c1-ac3e-9886058a9dce",
        name = "Incident alert",
        categories = listOf("incidents_and_breaches"),
        actors = emptyList(),
        ransomwareFamilies = emptyList(),
        products = emptyList(),
        tools = emptyList(),
        techniques = emptyList(),
        vendors = emptyList(),
        targetSectors = emptyList(),
        targetCountries = emptyList(),
        cadence = Cadence.WEEKLY,
        cadenceMinute = null,
        cadenceTime = "09:00:00",
        cadenceDayOfWeek = 0,
        cadenceDayOfMonth = null,
        cadenceMonth = null,
        timezone = "Asia/Kolkata",
        nextFireAt = "2026-10-26T03:30:00Z",
        isPaused = false,
        createdAt = "2026-10-23T12:55:51Z",
        updatedAt = "2026-10-23T17:04:16Z",
    )

    val subscriptions = listOf(
        subscription,
        subscription.copy(
            id = "13ece4e4-3007-48df-95e2-face400a0ae1",
            name = "All",
            cadence = Cadence.HOURLY,
            cadenceMinute = 0,
            cadenceTime = null,
            cadenceDayOfWeek = null,
        ),
    )

    val categoryOptions = listOf(
        FilterOption("incidents_and_breaches", "Incidents and Breaches"),
        FilterOption("ransomware_activity", "Ransomware Activity"),
        FilterOption("notable_vulnerabilities", "Notable Vulnerabilities"),
    )

    val window = PushWindow(
        id = "0d6b5c0e-9d57-4c8a-bd5a-6f3a7a3f2b10",
        windowStartAt = "2026-10-23T13:31:00Z",
        windowEndAt = "2026-10-23T13:33:00Z",
        matchedCount = 2,
        sentAt = "2026-10-23T17:23:56Z",
    )
}

/** Marker so IDE finds at least one preview annotation in this file when syncing. */
@Preview(name = "Theme smoke", showBackground = true)
@Composable
private fun PreviewThemeSmoke() {
    NewsPreviewTheme {
        androidx.compose.material3.Text("NewsApp26 previews")
    }
}
