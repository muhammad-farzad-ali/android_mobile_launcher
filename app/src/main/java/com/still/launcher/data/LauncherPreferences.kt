package com.still.launcher.data

enum class ThemeMode {
    /** Near-black monochrome. The default. */
    INK,

    /** Warm off-white monochrome. */
    PAPER,

    /** Follow Android's dark theme setting, still strictly monochrome. */
    SYSTEM,
}

enum class IconStyle {
    /** Desaturated icons, or Android 13's tinted monochrome layer when an app provides one. */
    MONO,

    /** Each app's original icon, for anyone who needs colour to recognise apps. */
    ORIGINAL,
}

data class LauncherPreferences(
    val themeMode: ThemeMode = ThemeMode.INK,
    val iconStyle: IconStyle = IconStyle.MONO,
    val pinned: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
)

data class HomeRoleState(
    val isDefaultHome: Boolean = false,
    val canRequest: Boolean = true,
)
