package com.still.launcher.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherCodecTest {
    private val sialkot = WeatherSnapshot(
        cityId = "sialkot",
        temperatureC = 22.7,
        apparentC = 23.1,
        highC = 27.2,
        lowC = 14.8,
        weatherCode = 2,
        isDay = true,
        fetchedAtMillis = 1000L,
    )
    private val weimar = WeatherSnapshot(
        cityId = "weimar",
        temperatureC = 7.4,
        apparentC = null,
        highC = null,
        lowC = null,
        weatherCode = 3,
        isDay = false,
        fetchedAtMillis = 2000L,
    )

    @Test
    fun encodeDecode_roundTripsSnapshotsIncludingNulls() {
        val original = linkedMapOf("sialkot" to sialkot, "weimar" to weimar)
        val encoded = WeatherCodec.encode(original)

        assertEquals(original, WeatherCodec.decode(encoded))
    }

    @Test
    fun decode_handlesMissingOrBrokenInput() {
        assertTrue(WeatherCodec.decode(null).isEmpty())
        assertTrue(WeatherCodec.decode("").isEmpty())
        assertTrue(WeatherCodec.decode("not json").isEmpty())
    }

    @Test
    fun decode_skipsBadEntryAndKeepsGoodOne() {
        val root = JSONObject(WeatherCodec.encode(mapOf("weimar" to weimar)))
        root.put("bad", JSONObject().put("temperatureC", "oops"))
        val decoded = WeatherCodec.decode(root.toString())

        assertEquals(setOf("weimar"), decoded.keys)
        assertEquals(weimar, decoded["weimar"])
    }
}
