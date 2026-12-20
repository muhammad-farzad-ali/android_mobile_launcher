package com.still.launcher.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Parses the small subset of Open-Meteo's forecast response Still requests: current conditions
 * plus today's high and low.
 */
object OpenMeteoParser {
    fun parse(cityId: String, body: String, fetchedAtMillis: Long): WeatherSnapshot {
        val root = JSONObject(body)
        val current = root.getJSONObject("current")
        val daily = root.optJSONObject("daily")

        return WeatherSnapshot(
            cityId = cityId,
            temperatureC = current.getDouble("temperature_2m"),
            apparentC = current.optionalDouble("apparent_temperature"),
            highC = daily?.optJSONArray("temperature_2m_max").firstDoubleOrNull(),
            lowC = daily?.optJSONArray("temperature_2m_min").firstDoubleOrNull(),
            weatherCode = current.getInt("weather_code"),
            isDay = current.optInt("is_day", 1) == 1,
            fetchedAtMillis = fetchedAtMillis,
        )
    }

    private fun JSONObject.optionalDouble(key: String): Double? =
        optDouble(key, Double.NaN).takeUnless { it.isNaN() }

    private fun JSONArray?.firstDoubleOrNull(): Double? =
        this?.optDouble(0, Double.NaN)?.takeUnless { it.isNaN() }
}
