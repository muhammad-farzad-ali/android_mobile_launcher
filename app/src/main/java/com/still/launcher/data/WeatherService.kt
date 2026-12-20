package com.still.launcher.data

import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fetches weather from Open-Meteo (no API key). The request contains only fixed coordinates; no
 * device location, account or identifier is sent.
 */
class WeatherService(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun fetch(city: WeatherCity): Result<WeatherSnapshot> = withContext(ioDispatcher) {
        runCatching {
            val connection = (URL(buildUrl(city)).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "StillLauncher/1.2")
            }
            try {
                val status = connection.responseCode
                if (status !in 200..299) error("Weather request failed with HTTP $status")
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                OpenMeteoParser.parse(city.id, body, System.currentTimeMillis())
            } finally {
                connection.disconnect()
            }
        }
    }

    companion object {
        fun buildUrl(city: WeatherCity): String {
            val latitude = String.format(Locale.US, "%.4f", city.latitude)
            val longitude = String.format(Locale.US, "%.4f", city.longitude)
            return "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,apparent_temperature,is_day,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                "&timezone=auto&forecast_days=1"
        }
    }
}
