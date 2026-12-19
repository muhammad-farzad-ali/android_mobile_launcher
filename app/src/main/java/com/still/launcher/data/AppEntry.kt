package com.still.launcher.data

import android.content.ComponentName
import android.os.UserHandle

/**
 * A launchable activity shown in Still.
 *
 * [key] is the flattened component name. It is the stable identifier used in preferences.
 */
data class AppEntry(
    val key: String,
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
)
