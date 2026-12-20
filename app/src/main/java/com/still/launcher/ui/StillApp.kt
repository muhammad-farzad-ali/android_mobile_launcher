package com.still.launcher.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.still.launcher.LauncherViewModel
import com.still.launcher.model.AppListRules
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

private enum class LauncherScreen {
    HOME,
    DRAWER,
    SETTINGS,
    BRAIN_DUMP,
    WORLD,
    ADD_CLOCK,
    ADD_WEATHER_CITY,
}

@Composable
fun StillApp(
    viewModel: LauncherViewModel,
    homeResetEvents: Flow<Unit>,
    onExitPreview: () -> Unit,
) {
    val preferencesLoaded by viewModel.preferencesLoaded.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val role by viewModel.homeRole.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val activeFocus by viewModel.activeFocus.collectAsStateWithLifecycle()
    val focusCompletion by viewModel.focusCompletion.collectAsStateWithLifecycle()
    val weatherRefreshing by viewModel.weatherRefreshing.collectAsStateWithLifecycle()
    val weatherError by viewModel.weatherError.collectAsStateWithLifecycle()
    val weatherSearchResults by viewModel.weatherSearchResults.collectAsStateWithLifecycle()
    val weatherSearching by viewModel.weatherSearching.collectAsStateWithLifecycle()
    val weatherSearchError by viewModel.weatherSearchError.collectAsStateWithLifecycle()
    val systemInDarkTheme = isSystemInDarkTheme()
    val colors = resolveStillColors(preferences.themeMode, systemInDarkTheme)

    StillTheme(colors = colors) {
        SystemBarsEffect(isLight = colors.isLight)

        if (!preferencesLoaded) {
            // Avoid flashing first-run setup before the local preferences have been read.
            Box(modifier = Modifier.fillMaxSize().background(colors.background))
            return@StillTheme
        }

        val context = LocalContext.current
        var screen by rememberSaveable { mutableStateOf(LauncherScreen.HOME) }
        var query by rememberSaveable { mutableStateOf("") }
        var actionKey by rememberSaveable { mutableStateOf<String?>(null) }
        var pauseKey by rememberSaveable { mutableStateOf<String?>(null) }
        var restoreKey by rememberSaveable { mutableStateOf<String?>(null) }
        var nextStepSheetOpen by rememberSaveable { mutableStateOf(false) }
        var captureSheetOpen by rememberSaveable { mutableStateOf(false) }
        var focusSheetOpen by rememberSaveable { mutableStateOf(false) }
        var deleteNoteId by rememberSaveable { mutableStateOf<Long?>(null) }
        var setupOpen by rememberSaveable { mutableStateOf(false) }
        var setupFirstRun by rememberSaveable { mutableStateOf(false) }
        var setupAutoChecked by rememberSaveable { mutableStateOf(false) }

        val loadIcon = remember(viewModel) { viewModel::iconFor }
        val appsByKey = remember(apps) { apps.associateBy { it.key } }
        val availableKeys = remember(apps) { apps.asSequence().map { it.key }.toSet() }
        val activePinKeys = remember(preferences.pinned, preferences.hidden, availableKeys) {
            AppListRules.activePins(
                pinned = preferences.pinned,
                availableKeys = availableKeys,
                hidden = preferences.hidden,
            )
        }
        val pinnedApps = remember(activePinKeys, appsByKey) {
            activePinKeys.mapNotNull { appsByKey[it] }
        }
        val pausedApps = remember(apps, preferences.hidden) {
            apps.filter { it.key in preferences.hidden }
        }
        val setupApps = remember(apps, preferences.hidden) {
            apps.filter { it.key !in preferences.hidden }
        }

        val roleLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult(),
        ) {
            viewModel.refreshHomeRole()
        }
        val requestDefaultHome: () -> Unit = {
            val intent = viewModel.defaultHomeRequestIntent()
            if (intent != null) {
                runCatching { roleLauncher.launch(intent) }
                    .onFailure {
                        // Some OEM builds do not expose the role prompt. Fall back to the
                        // system's Home app settings page, where Still can also be chosen.
                        val fallback = Intent(Settings.ACTION_HOME_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(fallback) }
                            .onFailure {
                                viewModel.showMessage(
                                    "Open Settings > Apps > Choose default apps > Home app to select Still.",
                                )
                            }
                        viewModel.refreshHomeRole()
                    }
            } else {
                viewModel.refreshHomeRole()
            }
        }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            viewModel.refreshHomeRole()
            viewModel.refreshApps()
            if (screen == LauncherScreen.WORLD) viewModel.refreshWeather()
        }

        // Weather is only fetched while the World screen is open, and only when the cache is
        // missing or older than 30 minutes (unless the user taps Refresh).
        LaunchedEffect(screen) {
            if (screen == LauncherScreen.WORLD) viewModel.refreshWeather()
        }

        // First launch opens the one-time essentials picker. Upgrades from 1.0 already have
        // stored preferences, which count as setup complete.
        LaunchedEffect(preferencesLoaded, preferences.setupComplete) {
            if (!setupAutoChecked) {
                setupAutoChecked = true
                if (!preferences.setupComplete) {
                    setupFirstRun = true
                    setupOpen = true
                }
            }
        }

        // Pressing Home (or opening Still from its icon) always lands on the home screen.
        LaunchedEffect(homeResetEvents) {
            homeResetEvents.collect {
                screen = LauncherScreen.HOME
                query = ""
                actionKey = null
                pauseKey = null
                restoreKey = null
                nextStepSheetOpen = false
                captureSheetOpen = false
                focusSheetOpen = false
                deleteNoteId = null
                setupOpen = false
                setupFirstRun = false
                viewModel.dismissFocusCompletion()
                viewModel.clearWeatherSearch()
            }
        }

        LaunchedEffect(message) {
            val current = message ?: return@LaunchedEffect
            delay(3400)
            viewModel.clearMessage(current)
        }

        LaunchedEffect(actionKey, appsByKey) {
            if (actionKey != null && actionKey !in appsByKey) actionKey = null
        }
        LaunchedEffect(pauseKey, appsByKey) {
            if (pauseKey != null && pauseKey !in appsByKey) pauseKey = null
        }
        LaunchedEffect(restoreKey, appsByKey) {
            if (restoreKey != null && restoreKey !in appsByKey) restoreKey = null
        }
        LaunchedEffect(deleteNoteId, preferences.notes) {
            val id = deleteNoteId
            if (id != null && preferences.notes.none { it.id == id }) deleteNoteId = null
        }

        val closeSetup: () -> Unit = {
            if (setupFirstRun) viewModel.skipSetup()
            setupOpen = false
            setupFirstRun = false
        }

        BackHandler(enabled = true) {
            when {
                focusCompletion != null -> viewModel.dismissFocusCompletion()
                deleteNoteId != null -> deleteNoteId = null
                nextStepSheetOpen -> nextStepSheetOpen = false
                captureSheetOpen -> captureSheetOpen = false
                focusSheetOpen -> focusSheetOpen = false
                setupOpen -> closeSetup()
                restoreKey != null -> restoreKey = null
                pauseKey != null -> pauseKey = null
                actionKey != null -> actionKey = null
                screen == LauncherScreen.ADD_CLOCK -> screen = LauncherScreen.WORLD
                screen == LauncherScreen.ADD_WEATHER_CITY -> {
                    viewModel.clearWeatherSearch()
                    screen = LauncherScreen.WORLD
                }
                screen == LauncherScreen.WORLD -> screen = LauncherScreen.HOME
                screen == LauncherScreen.BRAIN_DUMP -> screen = LauncherScreen.SETTINGS
                screen == LauncherScreen.SETTINGS -> screen = LauncherScreen.DRAWER
                screen == LauncherScreen.DRAWER -> {
                    query = ""
                    screen = LauncherScreen.HOME
                }
                // At the root, Back is consumed while Still is home. In preview it exits.
                !role.isDefaultHome -> onExitPreview()
                else -> Unit
            }
        }

        Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
            AnimatedContent(
                targetState = screen,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (setupOpen) Modifier.clearAndSetSemantics {} else Modifier),
                transitionSpec = {
                    if (targetState.ordinal > initialState.ordinal) {
                        (fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 26 }) togetherWith
                            fadeOut(tween(110))
                    } else {
                        (fadeIn(tween(180)) + slideInVertically(tween(200)) { -it / 40 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(tween(200)) { it / 26 })
                    }
                },
                label = "still-screen",
            ) { current ->
                when (current) {
                    LauncherScreen.HOME -> HomeScreen(
                        pinnedApps = pinnedApps,
                        nextStep = preferences.nextStep,
                        bareHome = preferences.bareHome,
                        activeFocus = activeFocus,
                        iconStyle = preferences.iconStyle,
                        role = role,
                        onOpenDrawer = {
                            query = ""
                            screen = LauncherScreen.DRAWER
                        },
                        onOpenWorld = { screen = LauncherScreen.WORLD },
                        onLaunchApp = { app -> viewModel.launchApp(app) },
                        onAppLongPress = { app -> actionKey = app.key },
                        onSetDefault = requestDefaultHome,
                        onEditNextStep = { nextStepSheetOpen = true },
                        onStartFocus = { focusSheetOpen = true },
                        onEndFocus = viewModel::endFocus,
                        loadIcon = loadIcon,
                    )

                    LauncherScreen.DRAWER -> DrawerScreen(
                        apps = apps,
                        hiddenKeys = preferences.hidden,
                        pinnedKeys = preferences.pinned,
                        iconStyle = preferences.iconStyle,
                        query = query,
                        onQueryChange = { query = it },
                        loadIcon = loadIcon,
                        onLaunchApp = { app ->
                            if (viewModel.launchApp(app)) {
                                query = ""
                                screen = LauncherScreen.HOME
                            }
                        },
                        onAppLongPress = { app -> actionKey = app.key },
                        onClose = {
                            query = ""
                            screen = LauncherScreen.HOME
                        },
                        onOpenBrainDump = { captureSheetOpen = true },
                        onOpenSettings = { screen = LauncherScreen.SETTINGS },
                    )

                    LauncherScreen.SETTINGS -> SettingsScreen(
                        role = role,
                        pinnedApps = pinnedApps,
                        pausedApps = pausedApps,
                        nextStep = preferences.nextStep,
                        notesCount = preferences.notes.size,
                        bareHome = preferences.bareHome,
                        iconStyle = preferences.iconStyle,
                        themeMode = preferences.themeMode,
                        loadIcon = loadIcon,
                        onBack = { screen = LauncherScreen.DRAWER },
                        onSetDefault = requestDefaultHome,
                        onEditEssentials = {
                            setupFirstRun = false
                            setupOpen = true
                        },
                        onBareHomeChange = viewModel::setBareHome,
                        onEditNextStep = { nextStepSheetOpen = true },
                        onOpenBrainDump = { screen = LauncherScreen.BRAIN_DUMP },
                        onRestoreRequest = { app -> restoreKey = app.key },
                        onThemeChange = viewModel::setThemeMode,
                        onIconStyleChange = viewModel::setIconStyle,
                    )

                    LauncherScreen.BRAIN_DUMP -> BrainDumpScreen(
                        notes = preferences.notes,
                        onBack = { screen = LauncherScreen.SETTINGS },
                        onCapture = { captureSheetOpen = true },
                        onShare = viewModel::shareNote,
                        onDeleteRequest = { note -> deleteNoteId = note.id },
                    )

                    LauncherScreen.WORLD -> WorldScreen(
                        clocks = preferences.worldClocks,
                        weatherCities = preferences.weatherCities,
                        weather = preferences.weather,
                        isRefreshing = weatherRefreshing,
                        weatherError = weatherError,
                        onRefresh = { viewModel.refreshWeather(force = true) },
                        onAddClock = { screen = LauncherScreen.ADD_CLOCK },
                        onRemoveClock = viewModel::removeWorldClock,
                        onAddWeatherCity = {
                            viewModel.clearWeatherSearch()
                            screen = LauncherScreen.ADD_WEATHER_CITY
                        },
                        onRemoveWeatherCity = viewModel::removeWeatherCity,
                        onBack = { screen = LauncherScreen.HOME },
                    )

                    LauncherScreen.ADD_CLOCK -> AddClockScreen(
                        existingZoneIds = remember(preferences.worldClocks) {
                            preferences.worldClocks.asSequence().map { it.zoneId.id }.toSet()
                        },
                        onBack = { screen = LauncherScreen.WORLD },
                        onAdd = { city ->
                            viewModel.addWorldClock(city)
                            screen = LauncherScreen.WORLD
                        },
                    )

                    LauncherScreen.ADD_WEATHER_CITY -> AddWeatherCityScreen(
                        existingCities = preferences.weatherCities,
                        results = weatherSearchResults,
                        isSearching = weatherSearching,
                        error = weatherSearchError,
                        onBack = {
                            viewModel.clearWeatherSearch()
                            screen = LauncherScreen.WORLD
                        },
                        onSearch = viewModel::searchWeatherCities,
                        onAdd = { city ->
                            viewModel.addWeatherCity(city)
                            viewModel.clearWeatherSearch()
                            screen = LauncherScreen.WORLD
                        },
                    )
                }
            }

            AnimatedVisibility(
                visible = setupOpen,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.fillMaxSize(),
            ) {
                EssentialsSetupScreen(
                    apps = setupApps,
                    initialSelection = activePinKeys,
                    isFirstRun = setupFirstRun,
                    iconStyle = preferences.iconStyle,
                    loadIcon = loadIcon,
                    onApply = { keys ->
                        val announce = !setupFirstRun
                        setupOpen = false
                        setupFirstRun = false
                        viewModel.saveEssentials(keys, announce)
                    },
                    onSkip = closeSetup,
                )
            }

            val actionApp = actionKey?.let { appsByKey[it] }
            if (actionApp != null) {
                AppActionSheet(
                    app = actionApp,
                    isPinned = actionApp.key in activePinKeys,
                    canPin = activePinKeys.size < AppListRules.MAX_PINNED,
                    iconStyle = preferences.iconStyle,
                    loadIcon = loadIcon,
                    onDismiss = { actionKey = null },
                    onPin = {
                        actionKey = null
                        viewModel.pinApp(actionApp.key)
                    },
                    onUnpin = {
                        actionKey = null
                        viewModel.unpinApp(actionApp.key)
                    },
                    onPause = {
                        actionKey = null
                        pauseKey = actionApp.key
                    },
                    onOpenInfo = {
                        actionKey = null
                        viewModel.openAppInfo(actionApp)
                    },
                )
            }

            val pauseApp = pauseKey?.let { appsByKey[it] }
            if (pauseApp != null) {
                ConfirmDialog(
                    title = "Pause \u201C${pauseApp.label}\u201D?",
                    body = "It will disappear from the app drawer and leave your home screen. " +
                        "You can restore it later in Settings.",
                    confirmLabel = "Pause app",
                    onConfirm = {
                        pauseKey = null
                        viewModel.pauseApp(pauseApp.key, pauseApp.label)
                    },
                    onDismiss = { pauseKey = null },
                )
            }

            val restoreTarget = restoreKey?.let { appsByKey[it] }
            if (restoreTarget != null) {
                ConfirmDialog(
                    title = "Show \u201C${restoreTarget.label}\u201D again?",
                    body = "It will return to the app drawer. It won't be pinned again.",
                    confirmLabel = "Restore app",
                    onConfirm = {
                        restoreKey = null
                        viewModel.restoreApp(restoreTarget.key, restoreTarget.label)
                    },
                    onDismiss = { restoreKey = null },
                )
            }

            val deleteTarget = deleteNoteId?.let { id -> preferences.notes.firstOrNull { it.id == id } }
            if (deleteTarget != null) {
                ConfirmDialog(
                    title = "Delete this thought?",
                    body = "It will be removed from this phone. This can't be undone.",
                    confirmLabel = "Delete thought",
                    onConfirm = {
                        deleteNoteId = null
                        viewModel.deleteNote(deleteTarget.id)
                    },
                    onDismiss = { deleteNoteId = null },
                )
            }

            if (nextStepSheetOpen) {
                NextStepSheet(
                    current = preferences.nextStep,
                    onDismiss = { nextStepSheetOpen = false },
                    onSave = { text ->
                        nextStepSheetOpen = false
                        viewModel.setNextStep(text)
                    },
                )
            }

            if (captureSheetOpen) {
                BrainDumpCaptureSheet(
                    savedCount = preferences.notes.size,
                    onDismiss = { captureSheetOpen = false },
                    onSave = { text ->
                        captureSheetOpen = false
                        viewModel.addNote(text)
                    },
                    onViewSaved = {
                        captureSheetOpen = false
                        screen = LauncherScreen.BRAIN_DUMP
                    },
                )
            }

            if (focusSheetOpen) {
                FocusSheet(
                    initialTask = preferences.nextStep,
                    onDismiss = { focusSheetOpen = false },
                    onStart = { minutes, task ->
                        focusSheetOpen = false
                        viewModel.startFocus(minutes, task)
                    },
                )
            }

            val completion = focusCompletion
            if (completion != null) {
                FocusCompleteDialog(
                    completion = completion,
                    onDone = viewModel::dismissFocusCompletion,
                    onExtend = viewModel::extendFocus,
                )
            }

            var lastMessage by remember { mutableStateOf("") }
            LaunchedEffect(message) {
                message?.let { lastMessage = it }
            }
            AnimatedVisibility(
                visible = message != null,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    // Keep transient messages above the Focus / Apps pills so they never
                    // cover the controls on the home screen.
                    .padding(start = 24.dp, end = 24.dp, bottom = 88.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.accent)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = message ?: lastMessage,
                        color = colors.onAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemBarsEffect(isLight: Boolean) {
    val view = LocalView.current
    val activity = LocalContext.current.findActivity()
    SideEffect {
        val window = activity?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = isLight
            isAppearanceLightNavigationBars = isLight
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
