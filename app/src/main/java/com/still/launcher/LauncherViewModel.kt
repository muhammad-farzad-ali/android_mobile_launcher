package com.still.launcher

import android.app.Application
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.still.launcher.data.AppEntry
import com.still.launcher.data.BrainDumpNote
import com.still.launcher.data.FocusCompletion
import com.still.launcher.data.FocusSession
import com.still.launcher.data.HomeRoleState
import com.still.launcher.data.IconStyle
import com.still.launcher.data.LauncherPreferences
import com.still.launcher.data.PreferencesRepository
import com.still.launcher.data.ThemeMode
import com.still.launcher.data.WeatherCities
import com.still.launcher.data.WeatherCity
import com.still.launcher.data.WeatherService
import com.still.launcher.data.WeatherSnapshot
import com.still.launcher.model.AppListRules
import com.still.launcher.model.FocusRules
import com.still.launcher.model.PinResult
import com.still.launcher.model.RestoredFocus
import com.still.launcher.model.WorldCity
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val hostApp: Application = application
    private val launcherApps: LauncherApps? =
        application.getSystemService(LauncherApps::class.java)
    private val preferencesRepository = PreferencesRepository(application)
    private val weatherService = WeatherService()

    private val _preferencesLoaded = MutableStateFlow(false)
    val preferencesLoaded: StateFlow<Boolean> = _preferencesLoaded.asStateFlow()

    val preferences: StateFlow<LauncherPreferences> = preferencesRepository.preferences
        .onEach { _preferencesLoaded.value = true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = LauncherPreferences(),
        )

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _homeRole = MutableStateFlow(HomeRoleState())
    val homeRole: StateFlow<HomeRoleState> = _homeRole.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _activeFocus = MutableStateFlow<FocusSession?>(null)
    val activeFocus: StateFlow<FocusSession?> = _activeFocus.asStateFlow()

    private val _focusCompletion = MutableStateFlow<FocusCompletion?>(null)
    val focusCompletion: StateFlow<FocusCompletion?> = _focusCompletion.asStateFlow()
    private var focusJob: Job? = null

    private val _weatherRefreshing = MutableStateFlow(false)
    val weatherRefreshing: StateFlow<Boolean> = _weatherRefreshing.asStateFlow()

    private val _weatherError = MutableStateFlow<String?>(null)
    val weatherError: StateFlow<String?> = _weatherError.asStateFlow()

    private val _weatherSearchResults = MutableStateFlow<List<WeatherCity>?>(null)
    val weatherSearchResults: StateFlow<List<WeatherCity>?> = _weatherSearchResults.asStateFlow()

    private val _weatherSearching = MutableStateFlow(false)
    val weatherSearching: StateFlow<Boolean> = _weatherSearching.asStateFlow()

    private val _weatherSearchError = MutableStateFlow<String?>(null)
    val weatherSearchError: StateFlow<String?> = _weatherSearchError.asStateFlow()

    private var weatherRefreshJob: Job? = null
    private var weatherSearchJob: Job? = null
    private var pendingWeatherRefresh: List<WeatherCity>? = null

    private val iconCache = LruCache<String, Drawable>(128)
    private var launchableByKey: Map<String, LauncherActivityInfo> = emptyMap()
    private var hasPrunedOnce = false

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            refreshApps(clearIcons = true, pruneStale = true)
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            refreshApps(clearIcons = true)
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            refreshApps(clearIcons = true)
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) {
            refreshApps(clearIcons = true)
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) {
            refreshApps(clearIcons = true, pruneStale = !replacing)
        }
    }

    init {
        launcherApps?.registerCallback(packageCallback, Handler(Looper.getMainLooper()))
        refreshApps()
        refreshHomeRole()
        restoreFocusFromStorage()
    }

    override fun onCleared() {
        focusJob?.cancel()
        weatherRefreshJob?.cancel()
        weatherSearchJob?.cancel()
        launcherApps?.unregisterCallback(packageCallback)
        super.onCleared()
    }

    /**
     * Re-reads launchable activities for the current user. [pruneStale] is used after an
     * uninstall so paused apps are not silently restored if the package is installed again.
     */
    fun refreshApps(clearIcons: Boolean = false, pruneStale: Boolean = false) {
        val service = launcherApps ?: return
        val infoList = runCatching {
            service.getActivityList(null, Process.myUserHandle())
        }.getOrNull() ?: return

        val ownPackage = hostApp.packageName
        val entries = infoList.asSequence()
            .filter { it.componentName.packageName != ownPackage }
            .map { info ->
                val component = info.componentName
                val label = info.label?.toString()?.trim().orEmpty()
                AppEntry(
                    key = component.flattenToString(),
                    label = label.ifEmpty { component.packageName },
                    component = component,
                    user = info.user,
                )
            }
            .toList()

        val sorted = AppListRules.arrangeApps(
            apps = entries,
            hidden = emptySet(),
            query = "",
            key = { it.key },
            label = { it.label },
        )

        launchableByKey = infoList.associateBy { it.componentName.flattenToString() }
        if (clearIcons) iconCache.evictAll()
        _apps.value = sorted

        if (sorted.isNotEmpty() && (pruneStale || !hasPrunedOnce)) {
            hasPrunedOnce = true
            val validKeys = sorted.asSequence().map { it.key }.toSet()
            viewModelScope.launch {
                runCatching { preferencesRepository.pruneMissing(validKeys) }
            }
        }
    }

    fun iconFor(app: AppEntry): Drawable? {
        iconCache.get(app.key)?.let { return it }
        val service = launcherApps ?: return null
        val info = launchableByKey[app.key] ?: return null
        return runCatching { info.getIcon(0) }
            .getOrNull()
            ?.also { iconCache.put(app.key, it) }
    }

    fun launchApp(app: AppEntry): Boolean {
        val service = launcherApps
        if (service == null) {
            _message.value = "Couldn't open ${app.label}."
            return false
        }
        return runCatching {
            service.startMainActivity(app.component, app.user, null, null)
        }.fold(
            onSuccess = { true },
            onFailure = {
                _message.value = "Couldn't open ${app.label}."
                false
            },
        )
    }

    fun openAppInfo(app: AppEntry) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", app.component.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { hostApp.startActivity(intent) }
            .onFailure { _message.value = "Couldn't open app info." }
    }

    fun pinApp(key: String) {
        viewModelScope.launch {
            val result = runCatching {
                preferencesRepository.pinApp(key, availableKeys())
            }.getOrElse {
                _message.value = "Couldn't save that change."
                return@launch
            }
            if (result == PinResult.LIMIT_REACHED) {
                _message.value = "Home has room for four apps. Unpin one first."
            }
        }
    }

    fun unpinApp(key: String) {
        viewModelScope.launch {
            runCatching { preferencesRepository.unpinApp(key) }
                .onFailure { _message.value = "Couldn't save that change." }
        }
    }

    fun pauseApp(key: String, label: String) {
        viewModelScope.launch {
            runCatching { preferencesRepository.pauseApp(key) }
                .onSuccess { _message.value = "$label paused. Restore it in Settings." }
                .onFailure { _message.value = "Couldn't pause $label." }
        }
    }

    fun restoreApp(key: String, label: String) {
        viewModelScope.launch {
            runCatching { preferencesRepository.restoreApp(key) }
                .onSuccess { _message.value = "$label restored to the app drawer." }
                .onFailure { _message.value = "Couldn't restore $label." }
        }
    }

    fun saveEssentials(keys: List<String>, announce: Boolean) {
        viewModelScope.launch {
            runCatching { preferencesRepository.saveEssentials(keys, availableKeys()) }
                .onSuccess { if (announce) _message.value = "Home essentials updated." }
                .onFailure { _message.value = "Couldn't save your essentials." }
        }
    }

    fun skipSetup() {
        viewModelScope.launch {
            runCatching { preferencesRepository.markSetupComplete() }
                .onFailure { _message.value = "Couldn't save that choice." }
        }
    }

    fun setBareHome(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { preferencesRepository.setBareHome(enabled) }
                .onFailure { _message.value = "Couldn't save the home setting." }
        }
    }

    fun setNextStep(rawText: String) {
        viewModelScope.launch {
            runCatching { preferencesRepository.setNextStep(rawText) }
                .onFailure { _message.value = "Couldn't save your next step." }
        }
    }

    fun addNote(rawText: String) {
        viewModelScope.launch {
            runCatching { preferencesRepository.addNote(rawText) }
                .onSuccess { _message.value = "Saved to brain dump." }
                .onFailure { _message.value = "Couldn't save that thought." }
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            runCatching { preferencesRepository.deleteNote(id) }
                .onSuccess { _message.value = "Thought deleted." }
                .onFailure { _message.value = "Couldn't delete that thought." }
        }
    }

    fun shareNote(note: BrainDumpNote) {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, note.text)
        val chooser = Intent.createChooser(send, "Share thought")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { hostApp.startActivity(chooser) }
            .onFailure { _message.value = "Couldn't open sharing." }
    }

    fun startFocus(minutes: Int, task: String) {
        val session = FocusRules.newSession(System.currentTimeMillis(), minutes, task)
        _focusCompletion.value = null
        _activeFocus.value = session
        scheduleFocusEnd(session)
        viewModelScope.launch {
            runCatching { preferencesRepository.setFocus(session) }
                .onFailure {
                    if (_activeFocus.value == session) {
                        focusJob?.cancel()
                        _activeFocus.value = null
                    }
                    _message.value = "Couldn't start the focus timer."
                }
        }
    }

    fun endFocus() {
        if (_activeFocus.value == null) return
        focusJob?.cancel()
        _activeFocus.value = null
        clearStoredFocus()
        _message.value = "Focus ended."
    }

    fun dismissFocusCompletion() {
        _focusCompletion.value = null
    }

    fun extendFocus() {
        val completion = _focusCompletion.value ?: return
        _focusCompletion.value = null
        startFocus(FocusRules.EXTENSION_MINUTES, completion.task)
    }

    private fun restoreFocusFromStorage() {
        viewModelScope.launch {
            val stored = runCatching {
                preferencesRepository.preferences.first().activeFocus
            }.getOrNull() ?: return@launch
            if (_activeFocus.value != null || _focusCompletion.value != null) return@launch

            when (val restored = FocusRules.restore(stored, System.currentTimeMillis())) {
                is RestoredFocus.Active -> {
                    _activeFocus.value = restored.session
                    scheduleFocusEnd(restored.session)
                }

                is RestoredFocus.Completed -> {
                    _focusCompletion.value = FocusCompletion(
                        task = stored.task,
                        plannedMinutes = stored.plannedMinutes,
                        endedAtMillis = stored.endsAtMillis,
                    )
                    clearStoredFocus()
                }

                RestoredFocus.Expired -> clearStoredFocus()
            }
        }
    }

    private fun scheduleFocusEnd(session: FocusSession) {
        focusJob?.cancel()
        focusJob = viewModelScope.launch {
            while (isActive) {
                val remaining = session.endsAtMillis - System.currentTimeMillis()
                if (remaining <= 0L) break
                // Wake regularly so a manual clock change cannot strand the timer.
                delay(remaining.coerceAtMost(15_000L))
            }
            if (isActive) finishFocus(session)
        }
    }

    private fun finishFocus(session: FocusSession) {
        if (_activeFocus.value != session) return
        _activeFocus.value = null
        _focusCompletion.value = FocusCompletion(
            task = session.task,
            plannedMinutes = session.plannedMinutes,
            endedAtMillis = session.endsAtMillis,
        )
        clearStoredFocus()
    }

    private fun clearStoredFocus() {
        viewModelScope.launch {
            runCatching { preferencesRepository.clearFocus() }
        }
    }


    /**
     * Refreshes the user's weather cities from Open-Meteo. Opening World calls this with [force]
     * false, which skips the network while every cached reading is under 30 minutes old.
     * Failures leave cached readings in place and surface a quiet message on the World screen.
     */
    fun refreshWeather(
        force: Boolean = false,
        citiesOverride: List<WeatherCity>? = null,
    ) {
        val cities = citiesOverride ?: pendingWeatherRefresh ?: preferences.value.weatherCities
        if (_weatherRefreshing.value) {
            // A city was added while a refresh was already running: fetch again once it ends.
            if (force) pendingWeatherRefresh = cities
            return
        }
        pendingWeatherRefresh = null
        if (cities.isEmpty()) {
            _weatherError.value = null
            return
        }

        val cached = preferences.value.weather
        val now = System.currentTimeMillis()
        val needsRefresh = force || cities.any { city ->
            val snapshot = cached[city.id]
            snapshot == null || now - snapshot.fetchedAtMillis > WEATHER_MAX_AGE_MILLIS
        }
        if (!needsRefresh) {
            _weatherError.value = null
            return
        }

        _weatherRefreshing.value = true
        _weatherError.value = null
        weatherRefreshJob = viewModelScope.launch {
            val results = cities.map { city ->
                async { city to weatherService.fetch(city) }
            }.awaitAll()

            var fetchFailures = 0
            var saveFailures = 0
            results.forEach { (_, result) ->
                result.onFailure { fetchFailures++ }
                    .onSuccess { snapshot ->
                        runCatching { preferencesRepository.saveWeather(snapshot) }
                            .onFailure { saveFailures++ }
                    }
            }

            val hasCache = preferences.value.weather.isNotEmpty()
            _weatherError.value = when {
                fetchFailures == results.size -> if (hasCache) {
                    "Couldn't refresh weather. Showing saved data."
                } else {
                    "Weather unavailable. Check your connection."
                }
                fetchFailures > 0 -> "Some weather couldn't refresh."
                saveFailures > 0 -> "Couldn't save weather data."
                else -> null
            }
            _weatherRefreshing.value = false
            weatherRefreshJob = null

            val pending = pendingWeatherRefresh
            pendingWeatherRefresh = null
            if (pending != null) refreshWeather(force = true, citiesOverride = pending)
        }
    }

    /** Searches Open-Meteo's geocoding API for a city to add to World. */
    fun searchWeatherCities(rawQuery: String) {
        val query = rawQuery.trim()
        weatherSearchJob?.cancel()
        if (query.length < 2) {
            _weatherSearching.value = false
            _weatherSearchResults.value = null
            _weatherSearchError.value = "Type at least two characters."
            return
        }

        _weatherSearching.value = true
        _weatherSearchError.value = null
        weatherSearchJob = viewModelScope.launch {
            weatherService.searchCities(query)
                .onSuccess { results ->
                    _weatherSearchResults.value = results
                    _weatherSearching.value = false
                }
                .onFailure {
                    _weatherSearchResults.value = null
                    _weatherSearchError.value = "Couldn't search cities. Check your connection."
                    _weatherSearching.value = false
                }
        }
    }

    fun clearWeatherSearch() {
        weatherSearchJob?.cancel()
        weatherSearchJob = null
        _weatherSearching.value = false
        _weatherSearchResults.value = null
        _weatherSearchError.value = null
    }

    fun addWorldClock(city: WorldCity) {
        viewModelScope.launch {
            runCatching { preferencesRepository.addWorldClock(city) }
                .onSuccess { added ->
                    _message.value = if (added) {
                        "${city.name} added to World."
                    } else {
                        "${city.name} is already on World."
                    }
                }
                .onFailure { _message.value = "Couldn't add ${city.name}." }
        }
    }

    fun removeWorldClock(city: WorldCity) {
        viewModelScope.launch {
            runCatching { preferencesRepository.removeWorldClock(city.id) }
                .onSuccess { _message.value = "${city.name} removed from World." }
                .onFailure { _message.value = "Couldn't remove ${city.name}." }
        }
    }

    fun addWeatherCity(city: WeatherCity) {
        viewModelScope.launch {
            val updated = runCatching { preferencesRepository.addWeatherCity(city) }.getOrNull()
            if (updated == null) {
                _message.value = "Couldn't add ${city.name}."
                return@launch
            }
            _message.value = "${city.name} added to World."
            refreshWeather(force = true, citiesOverride = updated)
        }
    }

    fun removeWeatherCity(city: WeatherCity) {
        viewModelScope.launch {
            runCatching { preferencesRepository.removeWeatherCity(city.id) }
                .onSuccess { updated ->
                    _message.value = "${city.name} removed from World."
                    if (updated.isEmpty()) {
                        weatherRefreshJob?.cancel()
                        weatherRefreshJob = null
                        pendingWeatherRefresh = null
                        _weatherRefreshing.value = false
                        _weatherError.value = null
                    }
                }
                .onFailure { _message.value = "Couldn't remove ${city.name}." }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            runCatching { preferencesRepository.setThemeMode(mode) }
                .onFailure { _message.value = "Couldn't save that theme." }
        }
    }

    fun setIconStyle(style: IconStyle) {
        viewModelScope.launch {
            runCatching { preferencesRepository.setIconStyle(style) }
                .onFailure { _message.value = "Couldn't save that icon style." }
        }
    }

    fun showMessage(text: String) {
        _message.value = text
    }

    fun clearMessage(expected: String? = null) {
        if (expected == null || _message.value == expected) _message.value = null
    }

    fun refreshHomeRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = hostApp.getSystemService(RoleManager::class.java)
            _homeRole.value = HomeRoleState(
                isDefaultHome = roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true,
                canRequest = roleManager?.isRoleAvailable(RoleManager.ROLE_HOME) == true,
            )
        } else {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = hostApp.packageManager.resolveActivity(
                homeIntent,
                PackageManager.MATCH_DEFAULT_ONLY,
            )
            _homeRole.value = HomeRoleState(
                isDefaultHome = resolved?.activityInfo?.packageName == hostApp.packageName,
                canRequest = true,
            )
        }
    }

    /**
     * The system-owned prompt for choosing Still as the default home app. Returns null when the
     * role is already held or cannot be requested, in which case the UI just refreshes state.
     */
    fun defaultHomeRequestIntent(): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = hostApp.getSystemService(RoleManager::class.java) ?: return null
            if (!roleManager.isRoleAvailable(RoleManager.ROLE_HOME) ||
                roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return null
            }
            return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    private fun availableKeys(): Set<String> =
        _apps.value.asSequence().map { it.key }.toCollection(HashSet())

    private companion object {
        const val WEATHER_MAX_AGE_MILLIS = 30 * 60 * 1000L
    }
}
