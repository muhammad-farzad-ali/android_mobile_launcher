package com.still.launcher.model

import java.text.Normalizer
import java.util.Locale

enum class PinResult {
    PINNED,
    ALREADY_PINNED,
    LIMIT_REACHED,
}

data class PinUpdate(
    val pinned: List<String>,
    val result: PinResult,
)

data class PauseUpdate(
    val pinned: List<String>,
    val hidden: Set<String>,
)

data class PrunedPreferences(
    val pinned: List<String>,
    val hidden: Set<String>,
)

/**
 * Pure list and pin rules behind the launcher. Keeping these free of Android types makes the
 * behaviour that matters most (stable ordering, hiding, pin limits) cheap to test.
 */
object AppListRules {
    const val MAX_PINNED = 4

    private val combiningMarks = Regex("\\p{Mn}+")

    /** Case- and accent-insensitive text used for sorting and search. */
    fun normalizeForSearch(text: String): String {
        val decomposed = Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
        return decomposed.replace(combiningMarks, "").lowercase(Locale.ROOT)
    }

    /**
     * Returns launchable apps that are not paused, optionally filtered by [query], in a stable
     * alphabetical order. It never applies usage-based reshuffling.
     */
    fun <T> arrangeApps(
        apps: List<T>,
        hidden: Set<String>,
        query: String,
        key: (T) -> String,
        label: (T) -> String,
    ): List<T> {
        val needle = normalizeForSearch(query)
        return apps
            .asSequence()
            .filter { key(it) !in hidden }
            .filter { needle.isEmpty() || normalizeForSearch(label(it)).contains(needle) }
            .sortedWith(
                compareBy<T> { normalizeForSearch(label(it)) }
                    .thenBy { label(it).lowercase(Locale.ROOT) }
                    .thenBy { key(it) },
            )
            .toList()
    }

    /**
     * Groups an already sorted list into A-Z sections, with digits, symbols and non-Latin names
     * collected under '#'. Insertion order is preserved.
     */
    fun <T> sections(apps: List<T>, label: (T) -> String): List<Pair<Char, List<T>>> {
        val grouped = LinkedHashMap<Char, MutableList<T>>()
        for (app in apps) {
            grouped.getOrPut(sectionLetter(label(app))) { ArrayList() }.add(app)
        }
        return grouped.map { (letter, entries) -> letter to entries.toList() }
    }

    fun sectionLetter(label: String): Char {
        val first = normalizeForSearch(label).firstOrNull() ?: return '#'
        return if (first in 'a'..'z') first.uppercaseChar() else '#'
    }

    /** The pins that are currently visible on the home screen, in their fixed manual order. */
    fun activePins(
        pinned: List<String>,
        availableKeys: Set<String>,
        hidden: Set<String>,
        max: Int = MAX_PINNED,
    ): List<String> = pinned.asSequence()
        .distinct()
        .filter { it in availableKeys && it !in hidden }
        .take(max)
        .toList()

    fun pin(pinned: List<String>, key: String, max: Int = MAX_PINNED): PinUpdate = when {
        key in pinned -> PinUpdate(pinned, PinResult.ALREADY_PINNED)
        pinned.size >= max -> PinUpdate(pinned, PinResult.LIMIT_REACHED)
        else -> PinUpdate(pinned + key, PinResult.PINNED)
    }

    fun unpin(pinned: List<String>, key: String): List<String> = pinned.filterNot { it == key }

    /**
     * Selection order becomes home order. Returns the list unchanged when adding would exceed
     * [max], so the caller can show the limit without losing current choices.
     */
    fun toggleEssential(
        selected: List<String>,
        key: String,
        max: Int = MAX_PINNED,
    ): List<String> = when {
        key in selected -> selected - key
        selected.size >= max -> selected
        else -> selected + key
    }

    /** Pausing an app also removes its pin so it cannot linger on the home screen. */
    fun pause(pinned: List<String>, hidden: Set<String>, key: String): PauseUpdate = PauseUpdate(
        pinned = unpin(pinned, key),
        hidden = hidden + key,
    )

    fun restore(hidden: Set<String>, key: String): Set<String> = hidden - key

    /** Drops references to apps that are no longer installed. */
    fun prune(
        pinned: List<String>,
        hidden: Set<String>,
        availableKeys: Set<String>,
    ): PrunedPreferences = PrunedPreferences(
        pinned = pinned.filter { it in availableKeys },
        hidden = hidden.filterTo(LinkedHashSet()) { it in availableKeys },
    )
}
