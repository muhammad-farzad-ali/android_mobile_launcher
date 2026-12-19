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
import com.still.launcher.data.HomeRoleState
import com.still.launcher.data.IconStyle
import com.still.launcher.data.LauncherPreferences
import com.still.launcher.data.PreferencesRepository
import com.still.launcher.data.ThemeMode
import com.still.launcher.model.AppListRules
import com.still.launcher.model.PinResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val hostApp: Application = application
    private val launcherApps: LauncherApps? =
        application.getSystemService(LauncherApps::class.java)
    private val preferencesRepository = PreferencesRepository(application)

    val preferences: StateFlow<LauncherPreferences> = preferencesRepository.preferences.stateIn(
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
    }

    override fun onCleared() {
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
}
