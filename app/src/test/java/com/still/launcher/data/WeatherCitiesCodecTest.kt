package com.still.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherCitiesCodecTest {
    private val lahore = WeatherCity(
        id = "geo-1177446",
        name = "Lahore",
        country = "Pakistan",
        region = "Punjab",
        latitude = 31.5497,
        longitude = 74.3436,
    )

    @Test
    fun encodeDecode_roundTripsDefaultsAndGeocodedCities() {
        val cities = WeatherCities.ALL + lahore
        assertEquals(cities, WeatherCitiesCodec.decode(WeatherCitiesCodec.encode(cities)))
    }

    @Test
    fun encodeDecode_preservesEmptyListAndNullRegion() {
        assertEquals("[]", WeatherCitiesCodec.encode(emptyList()))
        assertEquals(emptyList<WeatherCity>(), WeatherCitiesCodec.decode("[]"))
        val noRegion = WeatherCities.WEIMAR.copy(region = null)
        val encoded = WeatherCitiesCodec.encode(listOf(noRegion))
        assertEquals(listOf(noRegion), WeatherCitiesCodec.decode(encoded))
        assertEquals(null, WeatherCitiesCodec.decode(encoded)?.single()?.region)
    }

    @Test
    fun decode_returnsNullForMissingOrInvalidList() {
        assertNull(WeatherCitiesCodec.decode(null))
        assertNull(WeatherCitiesCodec.decode("oops"))
        assertNull(WeatherCitiesCodec.decode("{\"not\":\"an array\"}"))
    }

    @Test
    fun decode_skipsBadEntryAndKeepsGoodOne() {
        val good = WeatherCitiesCodec.encode(listOf(lahore)).removeSurrounding("[", "]")
        val raw = "[{\"id\":\"bad\"},$good]"
        assertEquals(listOf(lahore), WeatherCitiesCodec.decode(raw))
    }
}
