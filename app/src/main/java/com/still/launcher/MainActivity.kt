package com.still.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.still.launcher.ui.StillApp
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * The single activity in Still. It is both the HOME target and the preview entry point.
 */
class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()
    private val homeResetEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            StillApp(
                viewModel = viewModel,
                homeResetEvents = homeResetEvents,
                onExitPreview = { finish() },
            )
        }
    }

    /**
     * Because the activity is singleTask, pressing Home while Still is already open (or opening
     * Still from its app icon) delivers a new MAIN intent instead of recreating it. Re-emit so
     * Compose can return to the home screen and dismiss any open drawer, sheet or dialog.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) {
            homeResetEvents.tryEmit(Unit)
        }
    }
}
