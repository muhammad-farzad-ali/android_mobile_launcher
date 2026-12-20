package com.still.launcher.data

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fetches weather and geocoding results from Open-Meteo (no API key). Requests contain only
 * fixed coordinates or the city name the user searched for; no device location, account or
 * identifier is sent.
 */
class WeatherService(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun fetch(city: WeatherCity): Result<WeatherSnapshot> = withContext(ioDispatcher) {
        resultOf {
            val body = getBody(buildUrl(city))
            OpenMeteoParser.parse(city.id, body, System.currentTimeMillis())
        }
    }

    suspend fun searchCities(query: String): Result<List<WeatherCity>> = withContext(ioDispatcher) {
        resultOf {
            val cleaned = query.trim()
            require(cleaned.length >= 2) { "Type at least two characters." }
            OpenMeteoGeocodingParser.parse(getBody(buildGeocodingUrl(cleaned)))
        }
    }

    private fun getBody(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "StillLauncher/1.3")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Request failed with HTTP $status")
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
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

        fun buildGeocodingUrl(query: String): String {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            return "https://geocoding-api.open-meteo.com/v1/search" +
                "?name=$encoded&count=8&language=en&format=json"
        }
    }
}

/** Like runCatching, but coroutine cancellation must propagate instead of becoming an error. */
private inline fun <T> resultOf(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    Result.failure(error)
}
