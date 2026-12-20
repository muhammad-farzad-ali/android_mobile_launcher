package com.still.launcher.data

import kotlin.math.abs

data class WeatherCity(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val region: String? = null,
)

/** Fixed weather locations; no location permission is needed. */
object WeatherCities {
    val SIALKOT = WeatherCity(
        id = "sialkot",
        name = "Sialkot",
        country = "Pakistan",
        region = "Punjab",
        latitude = 32.4946,
        longitude = 74.5229,
    )
    val WEIMAR = WeatherCity(
        id = "weimar",
        name = "Weimar",
        country = "Germany",
        region = "Thuringia",
        latitude = 50.9795,
        longitude = 11.3235,
    )
    val ALL: List<WeatherCity> = listOf(SIALKOT, WEIMAR)

    /**
     * Two entries are the same place when their ids, nearby coordinates, or name + country +
     * compatible region match. The name check lets the built-in cities (which use a slightly
     * rounded coordinate) match Open-Meteo's geocoding result for the same city.
     */
    fun isSamePlace(a: WeatherCity, b: WeatherCity): Boolean {
        if (a.id == b.id) return true
        val sameName = a.name.trim().equals(b.name.trim(), ignoreCase = true)
        val sameCountry = a.country.trim().equals(b.country.trim(), ignoreCase = true)
        val countriesCompatible = a.country.isBlank() || b.country.isBlank() || sameCountry
        val nearby = abs(a.latitude - b.latitude) < 0.001 && abs(a.longitude - b.longitude) < 0.001
        if (nearby && countriesCompatible) return true
        val regionsCompatible = a.region.isNullOrBlank() || b.region.isNullOrBlank() ||
            a.region.trim().equals(b.region.trim(), ignoreCase = true)
        return sameName && sameCountry && regionsCompatible
    }
}

enum class WeatherKind {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    SHOWERS,
    THUNDERSTORM,
    UNKNOWN,
}

data class WeatherCondition(
    val kind: WeatherKind,
    val label: String,
)

data class WeatherSnapshot(
    val cityId: String,
    val temperatureC: Double,
    val apparentC: Double?,
    val highC: Double?,
    val lowC: Double?,
    val weatherCode: Int,
    val isDay: Boolean,
    val fetchedAtMillis: Long,
)
