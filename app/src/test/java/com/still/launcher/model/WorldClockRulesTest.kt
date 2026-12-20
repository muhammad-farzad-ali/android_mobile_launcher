package com.still.launcher.model

import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorldClockRulesTest {
    private val locale = Locale.US
    private val berlin = ZoneId.of("Europe/Berlin")
    private val islamabad = ZoneId.of("Asia/Karachi")
    private val brisbane = ZoneId.of("Australia/Brisbane")

    @Test
    fun cities_areBerlinIslamabadBrisbaneInThatOrder() {
        assertEquals(listOf("Berlin", "Islamabad", "Brisbane"), WorldClockRules.CITIES.map { it.name })
        assertEquals(listOf("Germany", "Pakistan", "Australia"), WorldClockRules.CITIES.map { it.country })
        assertEquals(listOf(berlin, islamabad, brisbane), WorldClockRules.CITIES.map { it.zoneId })
    }

    @Test
    fun winterTime_showsTodayInEuropeAndTomorrowInBrisbane() {
        val instant = Instant.parse("2026-12-20T18:00:00Z")

        val berlinText = WorldClockRules.format(instant, berlin, berlin, locale, is24Hour = false)
        assertEquals("7:00", berlinText.time)
        assertEquals("PM", berlinText.period)
        assertEquals("Today · Sun 20 Dec", berlinText.dayLabel)

        val islamabadText = WorldClockRules.format(instant, islamabad, berlin, locale, is24Hour = false)
        assertEquals("11:00", islamabadText.time)
        assertEquals("PM", islamabadText.period)
        assertEquals("Today · Sun 20 Dec", islamabadText.dayLabel)

        val brisbaneText = WorldClockRules.format(instant, brisbane, berlin, locale, is24Hour = false)
        assertEquals("4:00", brisbaneText.time)
        assertEquals("AM", brisbaneText.period)
        assertEquals("Tomorrow · Mon 21 Dec", brisbaneText.dayLabel)
        assertEquals("Mon 21 Dec", brisbaneText.dateText)
    }

    @Test
    fun twentyFourHourClockHasNoPeriodAndKeepsLeadingZero() {
        val instant = Instant.parse("2026-12-20T18:00:00Z")
        val text = WorldClockRules.format(instant, islamabad, berlin, locale, is24Hour = true)
        assertEquals("23:00", text.time)
        assertNull(text.period)
    }

    @Test
    fun summerTime_respectsBerlinDaylightSaving() {
        val instant = Instant.parse("2026-07-01T12:00:00Z")
        assertEquals("14:00", WorldClockRules.format(instant, berlin, berlin, locale, true).time)
        assertEquals("17:00", WorldClockRules.format(instant, islamabad, berlin, locale, true).time)
        assertEquals("22:00", WorldClockRules.format(instant, brisbane, berlin, locale, true).time)
    }

    @Test
    fun cityDateBehindDeviceIsLabelledYesterday() {
        val instant = Instant.parse("2026-12-20T02:00:00Z")
        val text = WorldClockRules.format(
            instant = instant,
            cityZone = ZoneId.of("America/Los_Angeles"),
            deviceZone = ZoneId.of("Pacific/Auckland"),
            locale = locale,
            is24Hour = false,
        )
        assertEquals("6:00", text.time)
        assertEquals("PM", text.period)
        assertEquals("Yesterday · Sat 19 Dec", text.dayLabel)
    }
}
