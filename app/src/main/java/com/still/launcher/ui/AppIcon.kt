package com.still.launcher.ui

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.still.launcher.data.AppEntry
import com.still.launcher.data.IconStyle
import kotlin.math.roundToInt

/**
 * Draws an app icon in either mono (default) or original style.
 *
 * On Android 13+, apps that provide an adaptive-icon monochrome layer are tinted with the
 * launcher's text colour. Other apps are desaturated, so the home screen stays monochrome even
 * when an app has not adopted themed icons.
 */
@Composable
fun AppIcon(
    app: AppEntry,
    style: IconStyle,
    loadIcon: (AppEntry) -> Drawable?,
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp),
    contentDescription: String? = null,
) {
    val tintKey = if (style == IconStyle.MONO) tint else Color.Unspecified
    val drawable = remember(app.key, style, tintKey) {
        loadIcon(app)?.let { configureIcon(it, style, tint) }
    }
    val described = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Canvas(modifier.then(described)) {
        val icon = drawable
        if (icon != null) {
            icon.setBounds(0, 0, size.width.roundToInt(), size.height.roundToInt())
            drawIntoCanvas { canvas -> icon.draw(canvas.nativeCanvas) }
        } else {
            // Extremely rare: the app has no loadable icon. Keep its slot quiet and legible.
            val stroke = size.minDimension * 0.07f
            drawRoundRect(
                color = tint.copy(alpha = 0.45f),
                topLeft = Offset(size.width * 0.14f, size.height * 0.14f),
                size = Size(size.width * 0.72f, size.height * 0.72f),
                cornerRadius = CornerRadius(size.minDimension * 0.2f),
                style = Stroke(stroke),
            )
        }
    }
}

private fun configureIcon(source: Drawable, style: IconStyle, tint: Color): Drawable {
    // Never mutate the cached drawable from LauncherApps: mono and original views can coexist.
    val copy = source.constantState?.newDrawable()?.mutate() ?: source.mutate()

    if (style == IconStyle.ORIGINAL) {
        copy.colorFilter = null
        return copy
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val monochrome = monochromeLayer(source)
        if (monochrome != null) {
            val layer = monochrome.constantState?.newDrawable()?.mutate() ?: monochrome.mutate()
            layer.colorFilter = PorterDuffColorFilter(
                tint.copy(alpha = 0.94f).toArgb(),
                PorterDuff.Mode.SRC_IN,
            )
            return layer
        }
    }

    copy.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
    copy.alpha = 232
    return copy
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun monochromeLayer(source: Drawable): Drawable? =
    (source as? AdaptiveIconDrawable)?.monochrome
