package com.still.launcher.data

import org.json.JSONArray
import org.json.JSONObject

/** JSON encoding for the user's editable weather-city list. */
object WeatherCitiesCodec {
    fun encode(cities: List<WeatherCity>): String {
        val root = JSONArray()
        cities.forEach { city ->
            val item = JSONObject()
                .put("id", city.id)
                .put("name", city.name)
                .put("country", city.country)
                .put("latitude", city.latitude)
                .put("longitude", city.longitude)
            city.region?.let { item.put("region", it) }
            root.put(item)
        }
        return root.toString()
    }

    /** Returns null when [raw] is not a valid city list, so the caller can fall back to defaults. */
    fun decode(raw: String?): List<WeatherCity>? {
        if (raw == null) return null
        val root = runCatching { JSONArray(raw) }.getOrNull() ?: return null
        val result = ArrayList<WeatherCity>(root.length())
        for (index in 0 until root.length()) {
            val item = root.optJSONObject(index) ?: continue
            val city = runCatching {
                val id = item.getString("id")
                val name = item.getString("name")
                if (id.isBlank() || name.isBlank()) null else WeatherCity(
                    id = id,
                    name = name,
                    country = item.optString("country"),
                    region = item.optString("region").takeIf { it.isNotBlank() },
                    latitude = item.getDouble("latitude"),
                    longitude = item.getDouble("longitude"),
                )
            }.getOrNull() ?: continue
            result.add(city)
        }
        return result
    }
}
