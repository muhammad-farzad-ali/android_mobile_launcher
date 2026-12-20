package com.still.launcher.model

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WorldCity(
    val id: String,
    val name: String,
    val country: String,
    val zoneId: ZoneId,
)

data class WorldClockText(
    val time: String,
    val period: String?,
    val dayLabel: String,
    val dateText: String,
)

/** Fixed world clocks shown on the World screen. Times are computed live from the system clock. */
object WorldClockRules {
    val CITIES: List<WorldCity> = listOf(
        WorldCity("berlin", "Berlin", "Germany", ZoneId.of("Europe/Berlin")),
        WorldCity("islamabad", "Islamabad", "Pakistan", ZoneId.of("Asia/Karachi")),
        WorldCity("brisbane", "Brisbane", "Australia", ZoneId.of("Australia/Brisbane")),
    )

    fun format(
        instant: Instant,
        cityZone: ZoneId,
        deviceZone: ZoneId,
        locale: Locale,
        is24Hour: Boolean,
    ): WorldClockText {
        val cityTime = instant.atZone(cityZone)
        val deviceDate = instant.atZone(deviceZone).toLocalDate()
        val cityDate = cityTime.toLocalDate()
        val relation = when (cityDate) {
            deviceDate -> "Today"
            deviceDate.plusDays(1) -> "Tomorrow"
            deviceDate.minusDays(1) -> "Yesterday"
            else -> null
        }
        val dateText = DateTimeFormatter.ofPattern("EEE d MMM", locale).format(cityTime)
        val dayLabel = if (relation == null) dateText else "$relation · $dateText"
        val time = DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm", locale)
            .format(cityTime)
        val period = if (is24Hour) {
            null
        } else {
            DateTimeFormatter.ofPattern("a", locale).format(cityTime)
        }
        return WorldClockText(time = time, period = period, dayLabel = dayLabel, dateText = dateText)
    }
}
