package com.still.launcher.model

import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClockFormatterTest {
    private val locale = Locale.US
    private val zone = ZoneId.of("UTC")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): ZonedDateTime =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)

    @Test
    fun clock_24HourHasNoPeriodAndKeepsLeadingZero() {
        val text = ClockFormatter.clock(at(2026, 12, 19, 9, 5), locale, is24Hour = true)

        assertEquals("09:05", text.time)
        assertNull(text.period)
    }

    @Test
    fun clock_12HourUsesTwelveForMidnightAndNoon() {
        assertEquals(ClockText("12:05", "AM"), ClockFormatter.clock(at(2026, 12, 19, 0, 5), locale, false))
        assertEquals(ClockText("12:05", "PM"), ClockFormatter.clock(at(2026, 12, 19, 12, 5), locale, false))
        assertEquals(ClockText("10:42", "PM"), ClockFormatter.clock(at(2026, 12, 19, 22, 42), locale, false))
    }

    @Test
    fun date_isUppercaseWeekdayDayAndMonth() {
        assertEquals(
            "SATURDAY, 19 DECEMBER",
            ClockFormatter.date(at(2026, 12, 19, 10, 42), locale),
        )
    }

    @Test
    fun noteTimestamp_formatsDateAndTimeForTheSystemPreference() {
        val instant = at(2026, 12, 19, 16, 18).toInstant().toEpochMilli()
        assertEquals(
            "19 Dec · 16:18",
            ClockFormatter.noteTimestamp(instant, zone, locale, is24Hour = true),
        )
        assertEquals(
            "19 Dec · 4:18 PM",
            ClockFormatter.noteTimestamp(instant, zone, locale, is24Hour = false),
        )
    }
}
