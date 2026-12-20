package com.still.launcher.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldClockCatalogTest {
    @Test
    fun search_findsCuratedCityByCityCountryAndZoneId() {
        val byCity = WorldClockCatalog.search("berlin", emptySet())
        assertEquals("Berlin", byCity.first().name)
        assertEquals("Germany", byCity.first().country)
        assertEquals("Europe/Berlin", byCity.first().zoneId.id)

        assertTrue(WorldClockCatalog.search("germany", emptySet()).any { it.name == "Berlin" })
        assertTrue(WorldClockCatalog.search("asia/karachi", emptySet()).any { it.name == "Islamabad" })
    }

    @Test
    fun search_neverOffersAZoneThatIsAlreadyAdded() {
        val existing = setOf("Europe/Berlin", "Asia/Karachi", "Australia/Brisbane")
        val results = WorldClockCatalog.search("", existing)

        assertFalse(results.any { it.zoneId.id in existing })
        assertTrue(results.any { it.zoneId.id == "Europe/Paris" })
    }

    @Test
    fun search_isAccentAndCaseInsensitive() {
        val results = WorldClockCatalog.search("sao paulo", emptySet())
        assertEquals("America/Sao_Paulo", results.first().zoneId.id)
        assertTrue(WorldClockCatalog.search("zurich", emptySet()).any { it.zoneId.id == "Europe/Zurich" })
    }

    @Test
    fun catalog_hasNoDuplicateZoneIdsAndNoLegacyEtcZones() {
        val ids = WorldClockCatalog.all.map { it.zoneId.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.none { it.startsWith("Etc/") || it.startsWith("SystemV/") || it.startsWith("US/") })
    }

    @Test
    fun fallbackZonesHaveReadableNamesAndIds() {
        val fallback = WorldClockCatalog.all.firstOrNull { it.zoneId.id == "Asia/Ust-Nera" }
        // Ust-Nera is not curated, so it comes from the IANA fallback with a readable name.
        if (fallback != null) {
            assertEquals("Ust-Nera", fallback.name)
            assertEquals("Asia", fallback.country)
            assertEquals(fallback.zoneId.id, fallback.id)
        }
        val multiPart = WorldClockCatalog.all.firstOrNull { it.zoneId.id == "America/Indiana/Indianapolis" }
        if (multiPart != null) {
            assertEquals("Indianapolis", multiPart.name)
            assertEquals("Indiana", multiPart.country)
        }
    }

    @Test
    fun noMatchReturnsEmptyList() {
        assertTrue(WorldClockCatalog.search("zzzzzz-not-a-city", emptySet()).isEmpty())
    }
}
