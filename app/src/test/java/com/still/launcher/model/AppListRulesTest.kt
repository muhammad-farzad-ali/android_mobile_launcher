package com.still.launcher.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppListRulesTest {
    private data class App(val key: String, val label: String)

    private val apps = listOf(
        App("phone", "Phone"),
        App("photos", "Photos"),
        App("chrome", "Chrome"),
        App("clock", "Clock"),
        App("École", "École directe"),
        App("42", "42"),
        App("zeta", "Zeta"),
    )

    private val key: (App) -> String = { it.key }
    private val label: (App) -> String = { it.label }

    @Test
    fun normalizeForSearch_ignoresCaseAccentsAndOuterWhitespace() {
        assertEquals("ecole directe", AppListRules.normalizeForSearch("  École Directe  "))
    }

    @Test
    fun arrangeApps_sortsAlphabeticallyWithoutReshuffling() {
        val arranged = AppListRules.arrangeApps(apps, hidden = emptySet(), query = "", key = key, label = label)

        assertEquals(
            listOf("42", "chrome", "clock", "École", "phone", "photos", "zeta"),
            arranged.map { it.key },
        )
    }

    @Test
    fun arrangeApps_removesPausedApps() {
        val arranged = AppListRules.arrangeApps(
            apps = apps,
            hidden = setOf("chrome", "clock"),
            query = "",
            key = key,
            label = label,
        )

        assertEquals(listOf("42", "École", "phone", "photos", "zeta"), arranged.map { it.key })
    }

    @Test
    fun arrangeApps_searchIsCaseAndAccentInsensitive() {
        assertEquals(
            listOf("École"),
            AppListRules.arrangeApps(apps, emptySet(), "ECOLE", key, label).map { it.key },
        )
        assertEquals(
            listOf("chrome", "clock", "École"),
            AppListRules.arrangeApps(apps, emptySet(), "c", key, label).map { it.key },
        )
    }

    @Test
    fun arrangeApps_searchDoesNotBringBackPausedApps() {
        val arranged = AppListRules.arrangeApps(
            apps = apps,
            hidden = setOf("chrome"),
            query = "chrome",
            key = key,
            label = label,
        )

        assertTrue(arranged.isEmpty())
    }

    @Test
    fun sections_groupsLatinLettersAndCollectsEverythingElseUnderHash() {
        val arranged = AppListRules.arrangeApps(apps, emptySet(), "", key, label)
        val sections = AppListRules.sections(arranged, label)

        assertEquals(listOf('#', 'C', 'E', 'P', 'Z'), sections.map { it.first })
        assertEquals(listOf("42"), sections.first().second.map { it.key })
    }

    @Test
    fun activePins_preservesManualOrderAndDropsUnavailableOrPausedKeys() {
        val active = AppListRules.activePins(
            pinned = listOf("photos", "gone", "chrome", "chrome", "phone", "clock", "zeta"),
            availableKeys = setOf("photos", "chrome", "phone", "clock", "zeta"),
            hidden = setOf("chrome"),
        )

        assertEquals(listOf("photos", "phone", "clock", "zeta"), active)
    }

    @Test
    fun pin_addsUntilLimitThenRefusesNewPins() {
        var pinned = emptyList<String>()
        repeat(AppListRules.MAX_PINNED) { index ->
            val update = AppListRules.pin(pinned, "app-$index")
            assertEquals(PinResult.PINNED, update.result)
            pinned = update.pinned
        }

        val full = AppListRules.pin(pinned, "one-too-many")
        assertEquals(PinResult.LIMIT_REACHED, full.result)
        assertEquals(pinned, full.pinned)

        val duplicate = AppListRules.pin(pinned, "app-0")
        assertEquals(PinResult.ALREADY_PINNED, duplicate.result)
    }

    @Test
    fun pin_duplicateDoesNotCountTowardsLimit() {
        val pinned = listOf("a", "b", "c", "d")
        val update = AppListRules.pin(pinned, "c")

        assertEquals(PinResult.ALREADY_PINNED, update.result)
        assertEquals(4, update.pinned.size)
    }

    @Test
    fun pause_removesPinAndHidesApp() {
        val update = AppListRules.pause(
            pinned = listOf("a", "b", "c"),
            hidden = setOf("x"),
            key = "b",
        )

        assertEquals(listOf("a", "c"), update.pinned)
        assertEquals(setOf("x", "b"), update.hidden)
    }

    @Test
    fun restore_onlyRemovesFromHidden() {
        assertEquals(setOf("x"), AppListRules.restore(setOf("x", "b"), "b"))
        assertEquals(setOf("x"), AppListRules.restore(setOf("x"), "not-hidden"))
    }

    @Test
    fun prune_dropsUninstalledReferencesOnly() {
        val pruned = AppListRules.prune(
            pinned = listOf("a", "gone", "b"),
            hidden = linkedSetOf("b", "gone", "c"),
            availableKeys = setOf("a", "b"),
        )

        assertEquals(listOf("a", "b"), pruned.pinned)
        assertEquals(setOf("b"), pruned.hidden)
    }

    @Test
    fun toggleEssential_addsInSelectionOrderAndStopsAtLimit() {
        var selected = emptyList<String>()
        selected = AppListRules.toggleEssential(selected, "phone")
        selected = AppListRules.toggleEssential(selected, "maps")
        selected = AppListRules.toggleEssential(selected, "messages")
        selected = AppListRules.toggleEssential(selected, "phone")
        assertEquals(listOf("maps", "messages"), selected)

        selected = listOf("a", "b", "c", "d")
        assertEquals(selected, AppListRules.toggleEssential(selected, "e"))
        assertEquals(listOf("a", "b", "d"), AppListRules.toggleEssential(selected, "c"))
    }
}
