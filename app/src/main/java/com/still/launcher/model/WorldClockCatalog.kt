package com.still.launcher.model

import java.time.ZoneId

/**
 * Choices for the "Add time zone" screen: a curated set of well-known cities with friendly
 * country names, followed by every other IANA zone with a name derived from its zone id.
 * Existing zones are filtered out by the caller so a clock can never be added twice.
 */
object WorldClockCatalog {
    private val curated: List<WorldCity> = listOf(
        city("Europe/London", "London", "United Kingdom"),
        city("Europe/Paris", "Paris", "France"),
        city("Europe/Berlin", "Berlin", "Germany"),
        city("Europe/Madrid", "Madrid", "Spain"),
        city("Europe/Rome", "Rome", "Italy"),
        city("Europe/Amsterdam", "Amsterdam", "Netherlands"),
        city("Europe/Brussels", "Brussels", "Belgium"),
        city("Europe/Zurich", "Zurich", "Switzerland"),
        city("Europe/Vienna", "Vienna", "Austria"),
        city("Europe/Stockholm", "Stockholm", "Sweden"),
        city("Europe/Oslo", "Oslo", "Norway"),
        city("Europe/Copenhagen", "Copenhagen", "Denmark"),
        city("Europe/Helsinki", "Helsinki", "Finland"),
        city("Europe/Warsaw", "Warsaw", "Poland"),
        city("Europe/Prague", "Prague", "Czechia"),
        city("Europe/Athens", "Athens", "Greece"),
        city("Europe/Lisbon", "Lisbon", "Portugal"),
        city("Europe/Dublin", "Dublin", "Ireland"),
        city("Europe/Istanbul", "Istanbul", "Türkiye"),
        city("Europe/Moscow", "Moscow", "Russia"),
        city("Europe/Kyiv", "Kyiv", "Ukraine"),
        city("Asia/Dubai", "Dubai", "United Arab Emirates"),
        city("Asia/Riyadh", "Riyadh", "Saudi Arabia"),
        city("Asia/Qatar", "Doha", "Qatar"),
        city("Asia/Karachi", "Islamabad", "Pakistan"),
        city("Asia/Kolkata", "New Delhi", "India"),
        city("Asia/Dhaka", "Dhaka", "Bangladesh"),
        city("Asia/Kathmandu", "Kathmandu", "Nepal"),
        city("Asia/Colombo", "Colombo", "Sri Lanka"),
        city("Asia/Tokyo", "Tokyo", "Japan"),
        city("Asia/Seoul", "Seoul", "South Korea"),
        city("Asia/Shanghai", "Beijing", "China"),
        city("Asia/Hong_Kong", "Hong Kong", "Hong Kong"),
        city("Asia/Taipei", "Taipei", "Taiwan"),
        city("Asia/Singapore", "Singapore", "Singapore"),
        city("Asia/Kuala_Lumpur", "Kuala Lumpur", "Malaysia"),
        city("Asia/Bangkok", "Bangkok", "Thailand"),
        city("Asia/Jakarta", "Jakarta", "Indonesia"),
        city("Asia/Manila", "Manila", "Philippines"),
        city("Asia/Ho_Chi_Minh", "Ho Chi Minh City", "Vietnam"),
        city("Australia/Sydney", "Sydney", "Australia"),
        city("Australia/Melbourne", "Melbourne", "Australia"),
        city("Australia/Brisbane", "Brisbane", "Australia"),
        city("Australia/Perth", "Perth", "Australia"),
        city("Pacific/Auckland", "Auckland", "New Zealand"),
        city("Africa/Cairo", "Cairo", "Egypt"),
        city("Africa/Lagos", "Lagos", "Nigeria"),
        city("Africa/Nairobi", "Nairobi", "Kenya"),
        city("Africa/Johannesburg", "Johannesburg", "South Africa"),
        city("Africa/Casablanca", "Casablanca", "Morocco"),
        city("Africa/Accra", "Accra", "Ghana"),
        city("America/New_York", "New York", "United States"),
        city("America/Chicago", "Chicago", "United States"),
        city("America/Denver", "Denver", "United States"),
        city("America/Los_Angeles", "Los Angeles", "United States"),
        city("America/Toronto", "Toronto", "Canada"),
        city("America/Vancouver", "Vancouver", "Canada"),
        city("America/Mexico_City", "Mexico City", "Mexico"),
        city("America/Sao_Paulo", "São Paulo", "Brazil"),
        city("America/Argentina/Buenos_Aires", "Buenos Aires", "Argentina"),
        city("America/Santiago", "Santiago", "Chile"),
        city("America/Bogota", "Bogotá", "Colombia"),
        city("America/Lima", "Lima", "Peru"),
        city("Pacific/Honolulu", "Honolulu", "United States"),
        city("America/Anchorage", "Anchorage", "United States"),
        city("Atlantic/Reykjavik", "Reykjavik", "Iceland"),
    )

    private val curatedZones: Set<String> = curated.asSequence().map { it.zoneId.id }.toHashSet()

    private val legacyRegions = setOf(
        "Etc", "SystemV", "US", "Canada", "Mexico", "Brazil", "Chile",
    )

    private val fallback: List<WorldCity> by lazy {
        ZoneId.getAvailableZoneIds().asSequence()
            .filter { it.contains('/') }
            .filter { it.substringBefore('/') !in legacyRegions }
            .filter { it !in curatedZones }
            .map { id ->
                WorldCity(
                    id = id,
                    name = id.substringAfterLast('/').replace('_', ' '),
                    country = regionLabel(id),
                    zoneId = ZoneId.of(id),
                )
            }
            .sortedWith(compareBy({ AppListRules.normalizeForSearch(it.name) }, { it.zoneId.id }))
            .toList()
    }

    /** Curated cities first, then the remaining IANA zones, each group alphabetised by city. */
    val all: List<WorldCity> by lazy {
        curated.sortedWith(
            compareBy(
                { AppListRules.normalizeForSearch(it.name) },
                { AppListRules.normalizeForSearch(it.country) },
                { it.zoneId.id },
            ),
        ) + fallback
    }

    fun search(query: String, existingZoneIds: Set<String>): List<WorldCity> {
        val needle = AppListRules.normalizeForSearch(query)
        return all.filter { city ->
            city.zoneId.id !in existingZoneIds && (
                needle.isEmpty() ||
                    AppListRules.normalizeForSearch(city.name).contains(needle) ||
                    AppListRules.normalizeForSearch(city.country).contains(needle) ||
                    AppListRules.normalizeForSearch(city.zoneId.id).contains(needle)
                )
        }
    }

    private fun city(zoneId: String, name: String, country: String): WorldCity = WorldCity(
        id = zoneId,
        name = name,
        country = country,
        zoneId = ZoneId.of(zoneId),
    )

    private fun regionLabel(zoneId: String): String {
        val parts = zoneId.split('/')
        if (parts.size >= 3) return parts[1].replace('_', ' ')
        return when (parts.first()) {
            "Africa" -> "Africa"
            "America" -> "Americas"
            "Antarctica" -> "Antarctica"
            "Arctic" -> "Arctic"
            "Asia" -> "Asia"
            "Atlantic" -> "Atlantic"
            "Australia" -> "Australia"
            "Europe" -> "Europe"
            "Indian" -> "Indian Ocean"
            "Pacific" -> "Pacific"
            else -> parts.first().replace('_', ' ')
        }
    }
}
