package com.still.launcher.data

data class WeatherCity(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
)

/** Fixed weather locations; no location permission is needed. */
object WeatherCities {
    val SIALKOT = WeatherCity(
        id = "sialkot",
        name = "Sialkot",
        country = "Pakistan",
        latitude = 32.4946,
        longitude = 74.5229,
    )
    val WEIMAR = WeatherCity(
        id = "weimar",
        name = "Weimar",
        country = "Germany",
        latitude = 50.9795,
        longitude = 11.3235,
    )
    val ALL: List<WeatherCity> = listOf(SIALKOT, WEIMAR)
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
