package com.still.launcher.model

import com.still.launcher.data.WeatherKind
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherRulesTest {
    @Test
    fun condition_mapsRepresentativeWmoCodes() {
        assertEquals(WeatherKind.CLEAR, WeatherRules.condition(0).kind)
        assertEquals("Clear sky", WeatherRules.condition(0).label)
        assertEquals(WeatherKind.PARTLY_CLOUDY, WeatherRules.condition(2).kind)
        assertEquals("Overcast", WeatherRules.condition(3).label)
        assertEquals(WeatherKind.FOG, WeatherRules.condition(45).kind)
        assertEquals(WeatherKind.DRIZZLE, WeatherRules.condition(53).kind)
        assertEquals("Rain", WeatherRules.condition(63).label)
        assertEquals(WeatherKind.SNOW, WeatherRules.condition(73).kind)
        assertEquals(WeatherKind.SHOWERS, WeatherRules.condition(82).kind)
        assertEquals(WeatherKind.THUNDERSTORM, WeatherRules.condition(95).kind)
        assertEquals("Thunderstorm with hail", WeatherRules.condition(99).label)
    }

    @Test
    fun condition_unknownCodeFallsBackQuietly() {
        val condition = WeatherRules.condition(1234)
        assertEquals(WeatherKind.UNKNOWN, condition.kind)
        assertEquals("Weather unavailable", condition.label)
    }

    @Test
    fun roundCelsius_roundsToNearestWholeDegree() {
        assertEquals(23, WeatherRules.roundCelsius(22.7))
        assertEquals(23, WeatherRules.roundCelsius(23.4))
        assertEquals(24, WeatherRules.roundCelsius(23.5))
        assertEquals(-2, WeatherRules.roundCelsius(-1.6))
    }
}
