package com.still.launcher.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherCitiesTest {
    @Test
    fun isSamePlace_matchesByIdOrCoordinates() {
        val sialkot = WeatherCities.SIALKOT
        val sameCoords = sialkot.copy(id = "geo-other")
        val other = WeatherCities.WEIMAR

        assertTrue(WeatherCities.isSamePlace(sialkot, sialkot.copy()))
        assertTrue(WeatherCities.isSamePlace(sialkot, sameCoords))
        assertFalse(WeatherCities.isSamePlace(sialkot, other))
    }

    @Test
    fun isSamePlace_matchesGeocodedDefaultCitiesByRegion() {
        val geocodedWeimar = WeatherCity(
            id = "geo-2812484",
            name = "Weimar",
            country = "Germany",
            region = "Thuringia",
            latitude = 50.9803,
            longitude = 11.3294,
        )
        val otherWeimar = geocodedWeimar.copy(region = "Hesse", latitude = 50.6, longitude = 9.5)
        val otherCountry = geocodedWeimar.copy(country = "United States")

        assertTrue(WeatherCities.isSamePlace(WeatherCities.WEIMAR, geocodedWeimar))
        assertFalse(WeatherCities.isSamePlace(WeatherCities.WEIMAR, otherWeimar))
        assertFalse(WeatherCities.isSamePlace(WeatherCities.WEIMAR, otherCountry))
    }
}
