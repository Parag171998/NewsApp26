package com.example.newsapp26.domain

import com.example.newsapp26.domain.model.Cadence
import com.example.newsapp26.domain.model.NewsSubscription
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object CadenceRules {

    fun requiredFieldsValid(
        cadence: Cadence,
        cadenceMinute: Int?,
        cadenceTime: String?,
        cadenceDayOfWeek: Int?,
        cadenceDayOfMonth: Int?,
        cadenceMonth: Int?,
    ): Boolean = when (cadence) {
        Cadence.REALTIME -> true
        Cadence.HOURLY -> cadenceMinute != null && cadenceMinute in 0..59
        Cadence.DAILY -> !cadenceTime.isNullOrBlank()
        Cadence.WEEKLY -> !cadenceTime.isNullOrBlank() && cadenceDayOfWeek != null && cadenceDayOfWeek in 0..6
        Cadence.MONTHLY -> !cadenceTime.isNullOrBlank() && cadenceDayOfMonth != null && cadenceDayOfMonth in 1..28
        Cadence.YEARLY ->
            !cadenceTime.isNullOrBlank() &&
                cadenceDayOfMonth != null && cadenceDayOfMonth in 1..28 &&
                cadenceMonth != null && cadenceMonth in 1..12
    }

    fun showsMinute(cadence: Cadence) = cadence == Cadence.HOURLY
    fun showsTime(cadence: Cadence) = cadence in listOf(Cadence.DAILY, Cadence.WEEKLY, Cadence.MONTHLY, Cadence.YEARLY)
    fun showsDayOfWeek(cadence: Cadence) = cadence == Cadence.WEEKLY
    fun showsDayOfMonth(cadence: Cadence) = cadence == Cadence.MONTHLY || cadence == Cadence.YEARLY
    fun showsMonth(cadence: Cadence) = cadence == Cadence.YEARLY

    fun readableSummary(subscription: NewsSubscription): String {
        val tz = subscription.timezone
        return when (subscription.cadence) {
            Cadence.REALTIME -> "Realtime ($tz)"
            Cadence.HOURLY -> "Hourly at minute ${subscription.cadenceMinute ?: 0}, $tz"
            Cadence.DAILY -> "Daily, ${formatTime(subscription.cadenceTime)}, $tz"
            Cadence.WEEKLY -> {
                val day = dayName(subscription.cadenceDayOfWeek ?: 0)
                "Weekly, ${day}s ${formatTime(subscription.cadenceTime)}, $tz"
            }
            Cadence.MONTHLY ->
                "Monthly, day ${subscription.cadenceDayOfMonth}, ${formatTime(subscription.cadenceTime)}, $tz"
            Cadence.YEARLY ->
                "Yearly, ${monthName(subscription.cadenceMonth ?: 1)} ${subscription.cadenceDayOfMonth}, ${formatTime(subscription.cadenceTime)}, $tz"
        }
    }

    fun formatNextFire(isoUtc: String, timezone: String): String = try {
        val instant = ZonedDateTime.parse(isoUtc)
        val zoned = instant.withZoneSameInstant(ZoneId.of(timezone))
        zoned.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm z", Locale.US))
    } catch (_: Exception) {
        isoUtc
    }

    private fun formatTime(time: String?): String = time?.take(5) ?: "--:--"

    private fun dayName(mondayBased: Int): String {
        val day = DayOfWeek.of(((mondayBased % 7) + 7) % 7 + 1)
        return day.getDisplayName(TextStyle.FULL, Locale.US)
    }

    private fun monthName(month: Int): String =
        java.time.Month.of(month.coerceIn(1, 12)).getDisplayName(TextStyle.FULL, Locale.US)

    val commonTimezones: List<String> = listOf(
        "UTC",
        "Asia/Kolkata",
        "America/New_York",
        "America/Los_Angeles",
        "Europe/London",
        "Europe/Berlin",
        "Asia/Tokyo",
        "Asia/Singapore",
        "Australia/Sydney",
    )
}
