package com.still.launcher.data

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class OpenMeteoParserTest {
    private val sample = """
        {
          "latitude": 32.5,
          "longitude": 74.5,
          "current": {
            "temperature_2m": 22.7,
            "apparent_temperature": 23.1,
            "is_day": 1,
            "weather_code": 2
          },
          "daily": {
            "weather_code": [2],
            "temperature_2m_max": [27.2],
            "temperature_2m_min": [14.8]
          }
        }
    """.trimIndent()

    @Test
    fun parse_readsCurrentConditionsAndDailyRange() {
        val snapshot = OpenMeteoParser.parse("sialkot", sample, fetchedAtMillis = 1234L)

        assertEquals("sialkot", snapshot.cityId)
        assertEquals(22.7, snapshot.temperatureC, 0.0001)
        assertEquals(23.1, snapshot.apparentC!!, 0.0001)
        assertEquals(27.2, snapshot.highC!!, 0.0001)
        assertEquals(14.8, snapshot.lowC!!, 0.0001)
        assertEquals(2, snapshot.weatherCode)
        assertEquals(true, snapshot.isDay)
        assertEquals(1234L, snapshot.fetchedAtMillis)
    }

    @Test
    fun parse_handlesMissingOptionalFields() {
        val body = """
            {"current":{"temperature_2m":8.0,"weather_code":3,"is_day":0}}
        """.trimIndent()

        val snapshot = OpenMeteoParser.parse("weimar", body, fetchedAtMillis = 55L)

        assertEquals(8.0, snapshot.temperatureC, 0.0001)
        assertNull(snapshot.apparentC)
        assertNull(snapshot.highC)
        assertNull(snapshot.lowC)
        assertFalse(snapshot.isDay)
    }

    @Test
    fun parse_rejectsBodyWithoutCurrentBlock() {
        assertThrows(JSONException::class.java) {
            OpenMeteoParser.parse("weimar", "{\"daily\":{}}", 1L)
        }
    }
}
