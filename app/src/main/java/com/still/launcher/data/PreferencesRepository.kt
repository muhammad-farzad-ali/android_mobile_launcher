package com.still.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.still.launcher.model.AppListRules
import com.still.launcher.model.BrainDumpRules
import com.still.launcher.model.PinResult
import com.still.launcher.model.WorldCity
import com.still.launcher.model.WorldClockRules
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

const val MAX_NEXT_STEP_LENGTH = 120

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
        val setupComplete = booleanPreferencesKey("setup_complete")
        val nextStep = stringPreferencesKey("next_step")
        val bareHome = booleanPreferencesKey("bare_home")
        val brainDump = stringPreferencesKey("brain_dump")
        val focusStarted = longPreferencesKey("focus_started")
        val focusEnds = longPreferencesKey("focus_ends")
        val focusMinutes = intPreferencesKey("focus_minutes")
        val focusTask = stringPreferencesKey("focus_task")
        val weather = stringPreferencesKey("weather_cache")
        val worldClocks = stringPreferencesKey("world_clocks")
        val weatherCities = stringPreferencesKey("weather_cities")
    }

    val preferences: Flow<LauncherPreferences> = context.stillDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::decode)

    private fun decode(raw: Preferences): LauncherPreferences {
        val hasStoredState = raw.asMap().isNotEmpty()
        val focusStart = raw[Keys.focusStarted]
        val focusEnd = raw[Keys.focusEnds]
        val activeFocus = if (focusStart != null && focusEnd != null && focusEnd > focusStart) {
            FocusSession(
                startedAtMillis = focusStart,
                endsAtMillis = focusEnd,
                plannedMinutes = raw[Keys.focusMinutes] ?: 25,
                task = raw[Keys.focusTask].orEmpty(),
            )
        } else {
            null
        }
        val weatherCities = (
            raw[Keys.weatherCities]?.let(WeatherCitiesCodec::decode) ?: WeatherCities.ALL
            ).map { city ->
            if (!city.region.isNullOrBlank()) {
                city
            } else {
                val known = WeatherCities.ALL.firstOrNull { it.id == city.id }
                if (known?.region.isNullOrBlank() == false) city.copy(region = known.region) else city
            }
        }

        return LauncherPreferences(
            themeMode = raw[Keys.theme].toEnumOrDefault(ThemeMode.INK),
            iconStyle = raw[Keys.iconStyle].toEnumOrDefault(IconStyle.MONO),
            pinned = decodePinned(raw[Keys.pinned]),
            hidden = raw[Keys.hidden].orEmpty(),
            nextStep = raw[Keys.nextStep].orEmpty(),
            bareHome = raw[Keys.bareHome] ?: false,
            notes = BrainDumpCodec.decode(raw[Keys.brainDump]),
            activeFocus = activeFocus,
            // Upgrades from 1.0 already have stored preferences, so they skip first-run setup.
            setupComplete = raw[Keys.setupComplete] ?: hasStoredState,
            weather = WeatherCodec.decode(raw[Keys.weather]),
            worldClocks = raw[Keys.worldClocks]?.let(WorldClockCodec::decode)
                ?: WorldClockRules.CITIES,
            weatherCities = weatherCities,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.stillDataStore.edit { it[Keys.theme] = mode.name }
    }

    suspend fun setIconStyle(style: IconStyle) {
        context.stillDataStore.edit { it[Keys.iconStyle] = style.name }
    }

    suspend fun setBareHome(enabled: Boolean) {
        context.stillDataStore.edit { it[Keys.bareHome] = enabled }
    }

    suspend fun setNextStep(rawText: String) {
        context.stillDataStore.edit {
            it[Keys.nextStep] = rawText.trim().take(MAX_NEXT_STEP_LENGTH)
        }
    }

    /** Saves a first or edited home layout and marks the one-time setup as done. */
    suspend fun saveEssentials(keys: List<String>, availableKeys: Set<String>) {
        context.stillDataStore.edit { raw ->
            val hidden = raw[Keys.hidden].orEmpty()
            val cleaned = keys.asSequence()
                .filter { it in availableKeys && it !in hidden }
                .distinct()
                .take(AppListRules.MAX_PINNED)
                .toList()
            raw[Keys.pinned] = encodePinned(cleaned)
            raw[Keys.setupComplete] = true
        }
    }

    suspend fun markSetupComplete() {
        context.stillDataStore.edit { it[Keys.setupComplete] = true }
    }

    suspend fun addNote(rawText: String, nowMillis: Long = System.currentTimeMillis()) {
        context.stillDataStore.edit { raw ->
            val current = BrainDumpCodec.decode(raw[Keys.brainDump])
            val updated = BrainDumpRules.addNote(current, rawText, nowMillis)
            if (updated != current) raw[Keys.brainDump] = BrainDumpCodec.encode(updated)
        }
    }

    suspend fun deleteNote(id: Long) {
        context.stillDataStore.edit { raw ->
            val current = BrainDumpCodec.decode(raw[Keys.brainDump])
            val updated = BrainDumpRules.deleteNote(current, id)
            if (updated != current) raw[Keys.brainDump] = BrainDumpCodec.encode(updated)
        }
    }

    suspend fun setFocus(session: FocusSession) {
        context.stillDataStore.edit { raw ->
            raw[Keys.focusStarted] = session.startedAtMillis
            raw[Keys.focusEnds] = session.endsAtMillis
            raw[Keys.focusMinutes] = session.plannedMinutes
            raw[Keys.focusTask] = session.task
        }
    }

    suspend fun clearFocus() {
        context.stillDataStore.edit { raw ->
            raw.remove(Keys.focusStarted)
            raw.remove(Keys.focusEnds)
            raw.remove(Keys.focusMinutes)
            raw.remove(Keys.focusTask)
        }
    }

    suspend fun saveWeather(snapshot: WeatherSnapshot) {
        context.stillDataStore.edit { raw ->
            val cities = raw[Keys.weatherCities]?.let(WeatherCitiesCodec::decode)
                ?: WeatherCities.ALL
            // Ignore an in-flight response for a city the user removed while it was loading.
            if (cities.any { it.id == snapshot.cityId }) {
                val current = WeatherCodec.decode(raw[Keys.weather])
                raw[Keys.weather] = WeatherCodec.encode(current + (snapshot.cityId to snapshot))
            }
        }
    }

    /** Adds a clock unless its time zone is already present. Returns true when it was added. */
    suspend fun addWorldClock(city: WorldCity): Boolean {
        var added = false
        context.stillDataStore.edit { raw ->
            val current = raw[Keys.worldClocks]?.let(WorldClockCodec::decode)
                ?: WorldClockRules.CITIES
            if (current.none { it.zoneId == city.zoneId }) {
                raw[Keys.worldClocks] = WorldClockCodec.encode(current + city)
                added = true
            }
        }
        return added
    }

    suspend fun removeWorldClock(id: String) {
        context.stillDataStore.edit { raw ->
            val current = raw[Keys.worldClocks]?.let(WorldClockCodec::decode)
                ?: WorldClockRules.CITIES
            raw[Keys.worldClocks] = WorldClockCodec.encode(current.filterNot { it.id == id })
        }
    }

    /**
     * Adds a weather city unless the same place is already present, and returns the resulting
     * list so the caller can immediately fetch weather for it.
     */
    suspend fun addWeatherCity(city: WeatherCity): List<WeatherCity> {
        var updated = emptyList<WeatherCity>()
        context.stillDataStore.edit { raw ->
            val current = raw[Keys.weatherCities]?.let(WeatherCitiesCodec::decode)
                ?: WeatherCities.ALL
            updated = if (current.any { WeatherCities.isSamePlace(it, city) }) {
                current
            } else {
                (current + city).also { raw[Keys.weatherCities] = WeatherCitiesCodec.encode(it) }
            }
        }
        return updated
    }

    /** Removes a weather city and its cached reading, returning the remaining cities. */
    suspend fun removeWeatherCity(id: String): List<WeatherCity> {
        var updated = emptyList<WeatherCity>()
        context.stillDataStore.edit { raw ->
            val current = raw[Keys.weatherCities]?.let(WeatherCitiesCodec::decode)
                ?: WeatherCities.ALL
            updated = current.filterNot { it.id == id }
            raw[Keys.weatherCities] = WeatherCitiesCodec.encode(updated)
            val cached = WeatherCodec.decode(raw[Keys.weather])
            if (id in cached) raw[Keys.weather] = WeatherCodec.encode(cached - id)
        }
        return updated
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
