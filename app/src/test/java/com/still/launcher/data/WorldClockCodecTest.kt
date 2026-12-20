package com.still.launcher.data

import com.still.launcher.model.WorldCity
import com.still.launcher.model.WorldClockRules
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorldClockCodecTest {
    @Test
    fun encodeDecode_roundTripsDefaultsAndCustomZones() {
        val clocks = WorldClockRules.CITIES + WorldCity(
            id = "Asia/Tokyo",
            name = "Tokyo",
            country = "Japan",
            zoneId = ZoneId.of("Asia/Tokyo"),
        )
        val encoded = WorldClockCodec.encode(clocks)
        assertEquals(clocks, WorldClockCodec.decode(encoded))
    }

    @Test
    fun encodeDecode_preservesAnIntentionallyEmptyList() {
        val encoded = WorldClockCodec.encode(emptyList())
        assertEquals("[]", encoded)
        assertEquals(emptyList<WorldCity>(), WorldClockCodec.decode(encoded))
    }

    @Test
    fun decode_returnsNullForMissingOrInvalidListSoDefaultsCanApply() {
        assertNull(WorldClockCodec.decode(null))
        assertNull(WorldClockCodec.decode("not json"))
        assertNull(WorldClockCodec.decode("{}"))
    }

    @Test
    fun decode_skipsEntriesWithUnknownZone() {
        val raw = """[
            {"id":"good","name":"Paris","country":"France","zoneId":"Europe/Paris"},
            {"id":"bad","name":"Nowhere","country":"","zoneId":"Mars/Olympus"}
        ]""".trimIndent()
        assertEquals(listOf("Paris"), WorldClockCodec.decode(raw)?.map { it.name })
    }
}
