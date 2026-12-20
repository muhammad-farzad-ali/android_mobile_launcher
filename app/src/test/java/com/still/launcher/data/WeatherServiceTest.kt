package com.still.launcher.data

import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherServiceTest {
    @Test
    fun buildUrl_containsFixedCoordinatesAndRequestedFields() {
        val sialkot = WeatherService.buildUrl(WeatherCities.SIALKOT)
        assertTrue(sialkot.startsWith("https://api.open-meteo.com/v1/forecast?latitude=32.4946&longitude=74.5229"))
        assertTrue(sialkot.contains("current=temperature_2m,apparent_temperature,is_day,weather_code"))
        assertTrue(sialkot.contains("daily=weather_code,temperature_2m_max,temperature_2m_min"))
        assertTrue(sialkot.contains("timezone=auto"))
        assertTrue(!sialkot.contains("key="))

        val weimar = WeatherService.buildUrl(WeatherCities.WEIMAR)
        assertTrue(weimar.contains("latitude=50.9795&longitude=11.3235"))
    }
}
