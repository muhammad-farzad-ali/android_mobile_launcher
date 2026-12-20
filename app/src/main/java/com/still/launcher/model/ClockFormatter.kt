package com.still.launcher.model

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ClockText(
    val time: String,
    val period: String?,
)

object ClockFormatter {
    fun clock(now: ZonedDateTime, locale: Locale, is24Hour: Boolean): ClockText {
        val timePattern = if (is24Hour) "HH:mm" else "h:mm"
        val time = DateTimeFormatter.ofPattern(timePattern, locale).format(now)
        val period = if (is24Hour) {
            null
        } else {
            DateTimeFormatter.ofPattern("a", locale).format(now)
        }
        return ClockText(time = time, period = period)
    }

    /** Example: "Saturday, 19 December" -> "SATURDAY, 19 DECEMBER" in English. */
    fun date(now: ZonedDateTime, locale: Locale): String =
        DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)
            .format(now)
            .uppercase(locale)

    /** Compact timestamp for saved brain-dump thoughts, e.g. "19 Dec · 16:18". */
    fun noteTimestamp(
        epochMillis: Long,
        zone: ZoneId,
        locale: Locale,
        is24Hour: Boolean,
    ): String {
        val time = Instant.ofEpochMilli(epochMillis).atZone(zone)
        val datePart = DateTimeFormatter.ofPattern("d MMM", locale).format(time)
        val timePart = DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale)
            .format(time)
        return "$datePart · $timePart"
    }
}
