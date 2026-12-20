package com.still.launcher.data

import org.json.JSONObject

/** Encodes cached weather snapshots for the local DataStore file. */
object WeatherCodec {
    fun encode(snapshots: Map<String, WeatherSnapshot>): String {
        val root = JSONObject()
        snapshots.forEach { (cityId, snapshot) ->
            val item = JSONObject()
            item.put("cityId", snapshot.cityId)
            item.put("temperatureC", snapshot.temperatureC)
            snapshot.apparentC?.let { item.put("apparentC", it) }
            snapshot.highC?.let { item.put("highC", it) }
            snapshot.lowC?.let { item.put("lowC", it) }
            item.put("weatherCode", snapshot.weatherCode)
            item.put("isDay", snapshot.isDay)
            item.put("fetchedAtMillis", snapshot.fetchedAtMillis)
            root.put(cityId, item)
        }
        return root.toString()
    }

    fun decode(raw: String?): Map<String, WeatherSnapshot> {
        if (raw.isNullOrBlank()) return emptyMap()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val result = LinkedHashMap<String, WeatherSnapshot>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val cityId = keys.next()
            val item = root.optJSONObject(cityId) ?: continue
            val snapshot = runCatching {
                WeatherSnapshot(
                    cityId = item.optString("cityId", cityId),
                    temperatureC = item.getDouble("temperatureC"),
                    apparentC = item.optionalDouble("apparentC"),
                    highC = item.optionalDouble("highC"),
                    lowC = item.optionalDouble("lowC"),
                    weatherCode = item.getInt("weatherCode"),
                    isDay = item.optBoolean("isDay", true),
                    fetchedAtMillis = item.getLong("fetchedAtMillis"),
                )
            }.getOrNull() ?: continue
            result[cityId] = snapshot
        }
        return result
    }

    private fun JSONObject.optionalDouble(key: String): Double? =
        optDouble(key, Double.NaN).takeUnless { it.isNaN() }
}
