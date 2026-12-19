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
}

@Composable
fun StillApp(
    viewModel: LauncherViewModel,
    homeResetEvents: Flow<Unit>,
    onExitPreview: () -> Unit,
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val role by viewModel.homeRole.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val systemInDarkTheme = isSystemInDarkTheme()
    val colors = resolveStillColors(preferences.themeMode, systemInDarkTheme)

    StillTheme(colors = colors) {
        SystemBarsEffect(isLight = colors.isLight)

        val context = LocalContext.current
        var screen by rememberSaveable { mutableStateOf(LauncherScreen.HOME) }
        var query by rememberSaveable { mutableStateOf("") }
        var actionKey by rememberSaveable { mutableStateOf<String?>(null) }
        var pauseKey by rememberSaveable { mutableStateOf<String?>(null) }
        var restoreKey by rememberSaveable { mutableStateOf<String?>(null) }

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
        }

        // Pressing Home (or opening Still from its icon) always lands on the home screen.
        LaunchedEffect(homeResetEvents) {
            homeResetEvents.collect {
                screen = LauncherScreen.HOME
                query = ""
                actionKey = null
                pauseKey = null
                restoreKey = null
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

        BackHandler(enabled = true) {
            when {
                restoreKey != null -> restoreKey = null
                pauseKey != null -> pauseKey = null
                actionKey != null -> actionKey = null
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
                modifier = Modifier.fillMaxSize(),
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
                        iconStyle = preferences.iconStyle,
                        role = role,
                        onOpenDrawer = {
                            query = ""
                            screen = LauncherScreen.DRAWER
                        },
                        onLaunchApp = { app -> viewModel.launchApp(app) },
                        onAppLongPress = { app -> actionKey = app.key },
                        onSetDefault = requestDefaultHome,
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
                        onOpenSettings = { screen = LauncherScreen.SETTINGS },
                    )

                    LauncherScreen.SETTINGS -> SettingsScreen(
                        role = role,
                        pinnedApps = pinnedApps,
                        pausedApps = pausedApps,
                        iconStyle = preferences.iconStyle,
                        themeMode = preferences.themeMode,
                        loadIcon = loadIcon,
                        onBack = { screen = LauncherScreen.DRAWER },
                        onSetDefault = requestDefaultHome,
                        onUnpin = { app -> viewModel.unpinApp(app.key) },
                        onRestoreRequest = { app -> restoreKey = app.key },
                        onThemeChange = viewModel::setThemeMode,
                        onIconStyleChange = viewModel::setIconStyle,
                    )
                }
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
                    .padding(horizontal = 24.dp, vertical = 20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.text)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = message ?: lastMessage,
                        color = colors.background,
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
