package com.still.launcher.data

import com.still.launcher.model.WorldCity
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject

/** JSON encoding for the user's editable world-clock list. */
object WorldClockCodec {
    fun encode(clocks: List<WorldCity>): String {
        val root = JSONArray()
        clocks.forEach { city ->
            root.put(
                JSONObject()
                    .put("id", city.id)
                    .put("name", city.name)
                    .put("country", city.country)
                    .put("zoneId", city.zoneId.id),
            )
        }
        return root.toString()
    }

    /** Returns null when [raw] is not a valid clock list, so the caller can fall back to defaults. */
    fun decode(raw: String?): List<WorldCity>? {
        if (raw == null) return null
        val root = runCatching { JSONArray(raw) }.getOrNull() ?: return null
        val result = ArrayList<WorldCity>(root.length())
        for (index in 0 until root.length()) {
            val item = root.optJSONObject(index) ?: continue
            val city = runCatching {
                val id = item.getString("id")
                val name = item.getString("name")
                val country = item.optString("country")
                val zone = ZoneId.of(item.getString("zoneId"))
                if (id.isBlank() || name.isBlank()) null else WorldCity(
                    id = id,
                    name = name,
                    country = country,
                    zoneId = zone,
                )
            }.getOrNull() ?: continue
            result.add(city)
        }
        return result
    }
}
