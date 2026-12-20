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
 * Every palette keeps body text neutral and uses [accent] only for the few high-emphasis
 * controls (primary button, selected segment, switch, focus progress). Ink and Paper are
 * strictly grayscale; the named themes add a coloured background and one accent.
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
    val accent: Color,
    val onAccent: Color,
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
    accent = Color(0xFFF2F2EF),
    onAccent = Color(0xFF0B0B0C),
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
    accent = Color(0xFF121212),
    onAccent = Color(0xFFF3F2EE),
)

val TokyoNightColors = StillColors(
    isLight = false,
    background = Color(0xFF1A1B26),
    surface = Color(0xFF24283B),
    text = Color(0xFFC0CAF5),
    muted = Color(0xFFA9B1D6),
    subtle = Color(0xFF8A93BA),
    line = Color(0xFF2F334D),
    lineStrong = Color(0xFF414868),
    accent = Color(0xFF7AA2F7),
    onAccent = Color(0xFF16161E),
)

val CatppuccinColors = StillColors(
    isLight = false,
    background = Color(0xFF1E1E2E),
    surface = Color(0xFF313244),
    text = Color(0xFFCDD6F4),
    muted = Color(0xFFB4BDDB),
    subtle = Color(0xFF9AA2BF),
    line = Color(0xFF45475A),
    lineStrong = Color(0xFF585B70),
    accent = Color(0xFFCBA6F7),
    onAccent = Color(0xFF11111B),
)

val DraculaColors = StillColors(
    isLight = false,
    background = Color(0xFF282A36),
    surface = Color(0xFF343746),
    text = Color(0xFFF8F8F2),
    muted = Color(0xFFBCC2D8),
    subtle = Color(0xFF9EA5C2),
    line = Color(0xFF44475A),
    lineStrong = Color(0xFF6272A4),
    accent = Color(0xFFBD93F9),
    onAccent = Color(0xFF21222C),
)

val LocalStillColors = staticCompositionLocalOf { InkColors }

fun resolveStillColors(mode: ThemeMode, systemInDarkTheme: Boolean): StillColors = when (mode) {
    ThemeMode.INK -> InkColors
    ThemeMode.PAPER -> PaperColors
    ThemeMode.SYSTEM -> if (systemInDarkTheme) InkColors else PaperColors
    ThemeMode.TOKYO_NIGHT -> TokyoNightColors
    ThemeMode.CATPPUCCIN -> CatppuccinColors
    ThemeMode.DRACULA -> DraculaColors
}

@Composable
fun StillTheme(
    colors: StillColors,
    content: @Composable () -> Unit,
) {
    val scheme = if (colors.isLight) {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accent,
            onPrimaryContainer = colors.onAccent,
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
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accent,
            onPrimaryContainer = colors.onAccent,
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
