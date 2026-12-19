package com.still.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.still.launcher.model.AppListRules
import com.still.launcher.model.PinResult
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.stillDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "still_preferences",
)

/**
 * All launcher state lives in one small local DataStore file. No network, no accounts.
 */
class PreferencesRepository(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val iconStyle = stringPreferencesKey("icon_style")
        val pinned = stringPreferencesKey("pinned_apps")
        val hidden = stringSetPreferencesKey("paused_apps")
    }

    val preferences: Flow<LauncherPreferences> = context.stillDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::decode)

    private fun decode(raw: Preferences): LauncherPreferences = LauncherPreferences(
        themeMode = raw[Keys.theme].toEnumOrDefault(ThemeMode.INK),
        iconStyle = raw[Keys.iconStyle].toEnumOrDefault(IconStyle.MONO),
        pinned = decodePinned(raw[Keys.pinned]),
        hidden = raw[Keys.hidden].orEmpty(),
    )

    suspend fun setThemeMode(mode: ThemeMode) {
        context.stillDataStore.edit { it[Keys.theme] = mode.name }
    }

    suspend fun setIconStyle(style: IconStyle) {
        context.stillDataStore.edit { it[Keys.iconStyle] = style.name }
    }

    /**
     * Adds [key] to the pins if there is room. Stale, hidden and missing pins never consume one
     * of the four home slots.
     */
    suspend fun pinApp(key: String, availableKeys: Set<String>): PinResult {
        var result = PinResult.LIMIT_REACHED
        context.stillDataStore.edit { raw ->
            val current = AppListRules.activePins(
                pinned = decodePinned(raw[Keys.pinned]),
                availableKeys = availableKeys,
                hidden = raw[Keys.hidden].orEmpty(),
            )
            val update = AppListRules.pin(current, key)
            result = update.result
            if (update.result == PinResult.PINNED) {
                raw[Keys.pinned] = encodePinned(update.pinned)
            }
        }
        return result
    }

    suspend fun unpinApp(key: String) {
        context.stillDataStore.edit { raw ->
            raw[Keys.pinned] = encodePinned(
                AppListRules.unpin(decodePinned(raw[Keys.pinned]), key),
            )
        }
    }

    suspend fun pauseApp(key: String) {
        context.stillDataStore.edit { raw ->
            val update = AppListRules.pause(
                pinned = decodePinned(raw[Keys.pinned]),
                hidden = raw[Keys.hidden].orEmpty(),
                key = key,
            )
            raw[Keys.pinned] = encodePinned(update.pinned)
            raw[Keys.hidden] = update.hidden
        }
    }

    suspend fun restoreApp(key: String) {
        context.stillDataStore.edit { raw ->
            raw[Keys.hidden] = AppListRules.restore(raw[Keys.hidden].orEmpty(), key)
        }
    }

    /** Removes references to apps that are no longer installed. */
    suspend fun pruneMissing(availableKeys: Set<String>) {
        context.stillDataStore.edit { raw ->
            val oldPinned = decodePinned(raw[Keys.pinned])
            val oldHidden = raw[Keys.hidden].orEmpty()
            val pruned = AppListRules.prune(oldPinned, oldHidden, availableKeys)
            if (pruned.pinned != oldPinned) raw[Keys.pinned] = encodePinned(pruned.pinned)
            if (pruned.hidden != oldHidden) raw[Keys.hidden] = pruned.hidden
        }
    }

    private fun decodePinned(raw: String?): List<String> = raw
        ?.split(SEPARATOR)
        ?.map(String::trim)
        ?.filter(String::isNotEmpty)
        ?.distinct()
        .orEmpty()

    private fun encodePinned(keys: List<String>): String = keys.joinToString(SEPARATOR)

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T =
        this?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default

    private companion object {
        const val SEPARATOR = "\n"
    }
}
