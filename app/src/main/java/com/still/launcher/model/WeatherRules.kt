package com.still.launcher.model

import com.still.launcher.data.WeatherCondition
import com.still.launcher.data.WeatherKind
import kotlin.math.roundToInt

/** Maps Open-Meteo's WMO weather codes to a short label and a small set of icon families. */
object WeatherRules {
    fun condition(code: Int): WeatherCondition = when (code) {
        0 -> WeatherCondition(WeatherKind.CLEAR, "Clear sky")
        1 -> WeatherCondition(WeatherKind.PARTLY_CLOUDY, "Mainly clear")
        2 -> WeatherCondition(WeatherKind.PARTLY_CLOUDY, "Partly cloudy")
        3 -> WeatherCondition(WeatherKind.CLOUDY, "Overcast")
        45, 48 -> WeatherCondition(WeatherKind.FOG, "Fog")
        51 -> WeatherCondition(WeatherKind.DRIZZLE, "Light drizzle")
        53 -> WeatherCondition(WeatherKind.DRIZZLE, "Drizzle")
        55 -> WeatherCondition(WeatherKind.DRIZZLE, "Heavy drizzle")
        56, 57 -> WeatherCondition(WeatherKind.DRIZZLE, "Freezing drizzle")
        61 -> WeatherCondition(WeatherKind.RAIN, "Light rain")
        63 -> WeatherCondition(WeatherKind.RAIN, "Rain")
        65 -> WeatherCondition(WeatherKind.RAIN, "Heavy rain")
        66, 67 -> WeatherCondition(WeatherKind.RAIN, "Freezing rain")
        71 -> WeatherCondition(WeatherKind.SNOW, "Light snow")
        73 -> WeatherCondition(WeatherKind.SNOW, "Snow")
        75 -> WeatherCondition(WeatherKind.SNOW, "Heavy snow")
        77 -> WeatherCondition(WeatherKind.SNOW, "Snow grains")
        80 -> WeatherCondition(WeatherKind.SHOWERS, "Light showers")
        81 -> WeatherCondition(WeatherKind.SHOWERS, "Showers")
        82 -> WeatherCondition(WeatherKind.SHOWERS, "Heavy showers")
        85, 86 -> WeatherCondition(WeatherKind.SNOW, "Snow showers")
        95 -> WeatherCondition(WeatherKind.THUNDERSTORM, "Thunderstorm")
        96, 99 -> WeatherCondition(WeatherKind.THUNDERSTORM, "Thunderstorm with hail")
        else -> WeatherCondition(WeatherKind.UNKNOWN, "Weather unavailable")
    }

    fun roundCelsius(value: Double): Int = value.roundToInt()
}
