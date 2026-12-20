package com.still.launcher.data

import com.still.launcher.model.WorldCity
import com.still.launcher.model.WorldClockRules

enum class ThemeMode {
    /** Near-black monochrome. The default. */
    INK,

    /** Warm off-white monochrome. */
    PAPER,

    /** Follow Android's dark theme setting, using Ink or Paper. */
    SYSTEM,

    /** Tokyo Night (Night): deep navy with a soft blue accent. */
    TOKYO_NIGHT,

    /** Catppuccin (Mocha): muted dark violet with a mauve accent. */
    CATPPUCCIN,

    /** Dracula: charcoal with a purple accent. */
    DRACULA,
}

enum class IconStyle {
    /** Desaturated icons, or Android 13's tinted monochrome layer when an app provides one. */
    MONO,

    /** Each app's original icon, for anyone who needs colour to recognise apps. */
    ORIGINAL,
}

data class BrainDumpNote(
    val id: Long,
    val text: String,
    val createdAtMillis: Long,
)

data class FocusSession(
    val startedAtMillis: Long,
    val endsAtMillis: Long,
    val plannedMinutes: Int,
    val task: String = "",
)

data class FocusCompletion(
    val task: String,
    val plannedMinutes: Int,
    val endedAtMillis: Long,
)

data class LauncherPreferences(
    val themeMode: ThemeMode = ThemeMode.INK,
    val iconStyle: IconStyle = IconStyle.MONO,
    val pinned: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val nextStep: String = "",
    val bareHome: Boolean = false,
    val notes: List<BrainDumpNote> = emptyList(),
    val activeFocus: FocusSession? = null,
    val setupComplete: Boolean = false,
    val weather: Map<String, WeatherSnapshot> = emptyMap(),
    val worldClocks: List<WorldCity> = WorldClockRules.CITIES,
    val weatherCities: List<WeatherCity> = WeatherCities.ALL,
)

data class HomeRoleState(
    val isDefaultHome: Boolean = false,
    val canRequest: Boolean = true,
)
