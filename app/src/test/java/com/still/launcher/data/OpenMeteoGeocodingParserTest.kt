package com.still.launcher.data

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMeteoGeocodingParserTest {
    @Test
    fun parse_readsGeocodingResults() {
        val body = """
            {
              "results": [
                {"id":1177446,"name":"Lahore","latitude":31.5497,"longitude":74.3436,
                 "country":"Pakistan","admin1":"Punjab","timezone":"Asia/Karachi"},
                {"id":2761369,"name":"Vienna","latitude":48.2085,"longitude":16.3721,
                 "country":"Austria","admin1":"Vienna"}
              ]
            }
        """.trimIndent()

        val cities = OpenMeteoGeocodingParser.parse(body)

        assertEquals(2, cities.size)
        assertEquals("geo-1177446", cities[0].id)
        assertEquals("Lahore", cities[0].name)
        assertEquals("Pakistan", cities[0].country)
        assertEquals("Punjab", cities[0].region)
        assertEquals(31.5497, cities[0].latitude, 0.0001)
        assertEquals(74.3436, cities[0].longitude, 0.0001)
        // admin1 repeats the city name for Vienna, so it is not shown twice.
        assertNull(cities[1].region)
    }

    @Test
    fun parse_noResultsReturnsEmptyList() {
        assertTrue(OpenMeteoGeocodingParser.parse("{}").isEmpty())
        assertTrue(OpenMeteoGeocodingParser.parse("{\"results\":[]}").isEmpty())
    }

    @Test
    fun parse_skipsIncompleteEntryAndFallsBackToCoordinateId() {
        val body = """
            {"results":[
              {"id":5,"name":"","latitude":1.0,"longitude":2.0,"country":"X"},
              {"name":"Test Town","latitude":10.5,"longitude":20.25,"country":"Testland"}
            ]}
        """.trimIndent()
        val cities = OpenMeteoGeocodingParser.parse(body)
        assertEquals(1, cities.size)
        assertEquals("Test Town", cities.single().name)
        assertEquals("geo-10.5,20.25", cities.single().id)
    }

    @Test
    fun parse_rejectsInvalidJson() {
        assertThrows(JSONException::class.java) { OpenMeteoGeocodingParser.parse("nope") }
    }
}
