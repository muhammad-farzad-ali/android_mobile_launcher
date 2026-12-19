package com.still.launcher.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.still.launcher.data.ThemeMode

/**
 * Still's palette is strictly grayscale. There is no accent colour in either mode: the only
 * "accent" is inverted ink, which keeps attention on the label and the task.
 */
@Immutable
data class StillColors(
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val text: Color,
    val muted: Color,
    val subtle: Color,
    val line: Color,
    val lineStrong: Color,
)

val InkColors = StillColors(
    isLight = false,
    background = Color(0xFF0B0B0C),
    surface = Color(0xFF151517),
    text = Color(0xFFF2F2EF),
    muted = Color(0xFFABABA7),
    subtle = Color(0xFF858582),
    line = Color(0xFF262629),
    lineStrong = Color(0xFF3C3C40),
)

val PaperColors = StillColors(
    isLight = true,
    background = Color(0xFFF3F2EE),
    surface = Color(0xFFE8E7E1),
    text = Color(0xFF121212),
    muted = Color(0xFF545451),
    subtle = Color(0xFF6B6B67),
    line = Color(0xFFD5D3CC),
    lineStrong = Color(0xFFB9B7AF),
)

val LocalStillColors = staticCompositionLocalOf { InkColors }

fun resolveStillColors(mode: ThemeMode, systemInDarkTheme: Boolean): StillColors = when (mode) {
    ThemeMode.INK -> InkColors
    ThemeMode.PAPER -> PaperColors
    ThemeMode.SYSTEM -> if (systemInDarkTheme) InkColors else PaperColors
}

@Composable
fun StillTheme(
    colors: StillColors,
    content: @Composable () -> Unit,
) {
    val scheme = if (colors.isLight) {
        lightColorScheme(
            primary = colors.text,
            onPrimary = colors.background,
            primaryContainer = colors.text,
            onPrimaryContainer = colors.background,
            secondary = colors.muted,
            onSecondary = colors.background,
            background = colors.background,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surface,
            onSurfaceVariant = colors.muted,
            surfaceContainer = colors.surface,
            outline = colors.lineStrong,
            outlineVariant = colors.line,
            scrim = Color.Black,
            error = colors.text,
            onError = colors.background,
        )
    } else {
        darkColorScheme(
            primary = colors.text,
            onPrimary = colors.background,
            primaryContainer = colors.text,
            onPrimaryContainer = colors.background,
            secondary = colors.muted,
            onSecondary = colors.background,
            background = colors.background,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surface,
            onSurfaceVariant = colors.muted,
            surfaceContainer = colors.surface,
            outline = colors.lineStrong,
            outlineVariant = colors.line,
            scrim = Color.Black,
            error = colors.text,
            onError = colors.background,
        )
    }

    MaterialTheme(colorScheme = scheme, typography = Typography()) {
        CompositionLocalProvider(
            LocalStillColors provides colors,
            LocalContentColor provides colors.text,
            content = content,
        )
    }
}
