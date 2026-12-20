package com.still.launcher.data

import org.json.JSONObject

/** Parses Open-Meteo's geocoding search response into weather cities the user can add. */
object OpenMeteoGeocodingParser {
    fun parse(body: String): List<WeatherCity> {
        val root = JSONObject(body)
        val results = root.optJSONArray("results") ?: return emptyList()
        val cities = ArrayList<WeatherCity>(results.length())
        for (index in 0 until results.length()) {
            val item = results.optJSONObject(index) ?: continue
            val city = runCatching {
                val name = item.optString("name").trim()
                val country = item.optString("country").trim()
                val latitude = item.getDouble("latitude")
                val longitude = item.getDouble("longitude")
                if (name.isBlank()) return@runCatching null
                val admin = item.optString("admin1").trim()
                val region = admin.takeIf { it.isNotBlank() && !it.equals(name, ignoreCase = true) }
                val geoId = item.optLong("id", 0L)
                WeatherCity(
                    id = if (geoId > 0L) "geo-$geoId" else "geo-$latitude,$longitude",
                    name = name,
                    country = country,
                    region = region,
                    latitude = latitude,
                    longitude = longitude,
                )
            }.getOrNull() ?: continue
            cities.add(city)
        }
        return cities
    }
}
