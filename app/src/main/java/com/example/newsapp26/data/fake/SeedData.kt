package com.example.newsapp26.data.fake

import com.example.newsapp26.domain.model.Cadence
import com.example.newsapp26.domain.model.NewsStory
import com.example.newsapp26.domain.model.NewsSubscription
import com.example.newsapp26.domain.model.PushWindow
import com.example.newsapp26.domain.model.Section
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

object SeedData {

    val sections = listOf(
        Section("general_threat_activity", "General Threat Activity"),
        Section("geopolitical_nation_state_watch", "Geopolitical / Nation-State Watch"),
        Section("incidents_and_breaches", "Incidents and Breaches"),
        Section("law_enforcement_takedowns", "Law Enforcement & Takedowns"),
        Section("notable_vulnerabilities", "Notable Vulnerabilities"),
        Section("ransomware_activity", "Ransomware Activity"),
        Section("third_party_supply_chain_risk", "Third-Party / Supply Chain Risk"),
    )

    val actors = listOf("LockBit", "BlackCat", "APT29", "Lazarus", "FIN7", "Scattered Spider")
    val ransomwareFamilies = listOf("LockBit 3.0", "BlackCat", "Clop", "Akira", "Play")
    val products = listOf("FortiOS", "Exchange Server", "VPN Gateway", "Active Directory")
    val vendors = listOf("Fortinet", "Microsoft", "Cisco", "Palo Alto Networks", "VMware")
    val tools = listOf("Cobalt Strike", "Mimikatz", "Rclone", "PsExec", "Impacket")
    val techniques = listOf("T1486", "T1059", "T1078", "T1021", "T1190")
    val targetSectors = listOf("Healthcare", "Finance", "Government", "Manufacturing", "Education", "Energy")
    val targetCountries = listOf("India", "United States", "Germany", "United Kingdom", "Japan", "Indonesia", "Brazil")

    fun buildStories(now: Instant = Instant.parse("2026-10-23T18:00:00Z")): List<NewsStory> {
        val titles = listOf(
            "Ransomware group claims breach of regional hospital network",
            "Nation-state actors target telecom infrastructure",
            "Critical VPN appliance flaw actively exploited",
            "Law enforcement seizes major malware C2 infrastructure",
            "Supply-chain compromise hits software update channel",
            "Phishing campaign impersonates payroll vendor",
            "Zero-day in enterprise mail gateway disclosed",
            "Industrial control systems probed by unknown actors",
            "Banking trojan campaign expands across APAC",
            "Cloud misconfiguration exposes customer records",
        )
        val stories = mutableListOf<NewsStory>()
        repeat(72) { index ->
            val section = sections[index % sections.size]
            val titleBase = titles[index % titles.size]
            val published = now.minus((index * 3L) + 1, ChronoUnit.HOURS)
            val actor = actors[index % actors.size]
            val country = targetCountries[index % targetCountries.size]
            val sector = targetSectors[index % targetSectors.size]
            val key = "source_campaign_shadow:srcdoc_rss_feed_${"%024d".format(index)}"
            stories += NewsStory(
                activityKey = key,
                title = "$titleBase (#${index + 1})",
                summary = "Analysts observed activity linked to $actor affecting $sector organizations in $country.",
                source = "rss_feed",
                sourceUrl = "https://example.com/article/$index",
                tlp = if (index % 5 == 0) "Amber" else "Clear",
                isRansomware = section.key == "ransomware_activity" || index % 4 == 0,
                actorNames = listOf(actor),
                sectionLabel = section.label,
                malware = if (index % 3 == 0) listOf(ransomwareFamilies[index % ransomwareFamilies.size]) else emptyList(),
                tools = listOf(tools[index % tools.size]),
                techniques = listOf(techniques[index % techniques.size]),
                cves = if (index % 5 == 0) listOf("CVE-2026-${10000 + index}") else emptyList(),
                vendors = listOf(vendors[index % vendors.size]),
                products = listOf(products[index % products.size]),
                targetSectors = listOf(sector),
                targetCountries = listOf(country),
                publishedTs = published.toString(),
                icounterObservation = "Observed patterns consistent with known $actor playbooks.",
                atAGlance = "$actor activity impacting $sector in $country.",
                howTheAttackWorks = "Initial access via exposed edge services, followed by credential theft and lateral movement.",
                readTimeMinutes = 2 + (index % 6),
            )
        }
        return stories
    }

    fun buildSubscriptions(now: Instant = Instant.parse("2026-10-23T18:00:00Z")): MutableList<NewsSubscription> {
        val allCategories = sections.map { it.key }
        return mutableListOf(
            NewsSubscription(
                id = SeedIds.ALL_SUBSCRIPTION_ID,
                name = "All",
                categories = allCategories,
                actors = emptyList(),
                ransomwareFamilies = emptyList(),
                products = emptyList(),
                tools = emptyList(),
                techniques = emptyList(),
                vendors = emptyList(),
                targetSectors = emptyList(),
                targetCountries = emptyList(),
                cadence = Cadence.HOURLY,
                cadenceMinute = 0,
                cadenceTime = null,
                cadenceDayOfWeek = null,
                cadenceDayOfMonth = null,
                cadenceMonth = null,
                timezone = "Asia/Kolkata",
                nextFireAt = now.plus(30, ChronoUnit.MINUTES).toString(),
                isPaused = false,
                createdAt = now.minus(4, ChronoUnit.HOURS).toString(),
                updatedAt = now.minus(30, ChronoUnit.MINUTES).toString(),
            ),
            NewsSubscription(
                id = SeedIds.SUBSCRIPTION_ID,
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
                cadence = Cadence.REALTIME,
                cadenceMinute = null,
                cadenceTime = null,
                cadenceDayOfWeek = null,
                cadenceDayOfMonth = null,
                cadenceMonth = null,
                timezone = "Asia/Kolkata",
                nextFireAt = now.plus(5, ChronoUnit.MINUTES).toString(),
                isPaused = false,
                createdAt = now.minus(6, ChronoUnit.HOURS).toString(),
                updatedAt = now.minus(1, ChronoUnit.HOURS).toString(),
            ),
        )
    }

    fun buildSeededWindow(stories: List<NewsStory>): Pair<PushWindow, List<String>> {
        val matched = stories.take(3).map { it.activityKey }
        val window = PushWindow(
            id = SeedIds.WINDOW_ID,
            windowStartAt = "2026-10-23T13:31:00Z",
            windowEndAt = "2026-10-23T13:33:00Z",
            matchedCount = matched.size,
            sentAt = "2026-10-23T17:23:56.633701Z",
        )
        return window to matched
    }

    fun newId(): String = UUID.randomUUID().toString()
}
