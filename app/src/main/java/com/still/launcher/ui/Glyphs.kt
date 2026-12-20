package com.still.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Hand-drawn, single-weight line icons. They inherit the current text colour. */
enum class Glyph {
    APPS,
    SETTINGS,
    SEARCH,
    CLOSE,
    BACK,
    DOWN,
    BOOKMARK,
    BOOKMARK_FILLED,
    PAUSE,
    INFO,
    CHECK,
    NOTE,
    PLUS,
    TIMER,
    SUN,
    PARTLY_CLOUDY,
    CLOUD,
    FOG,
    RAIN,
    SNOW,
    STORM,
}

@Composable
fun StillGlyph(
    glyph: Glyph,
    modifier: Modifier = Modifier.size(24.dp),
    color: Color = LocalContentColor.current,
    contentDescription: String? = null,
    cutoutColor: Color? = null,
) {
    val described = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(modifier.then(described)) {
        val unit = size.minDimension / 24f
        val stroke = 1.8f * unit
        scale(unit, unit, pivot = Offset.Zero) {
            drawGlyph(glyph, color, stroke, cutoutColor)
        }
    }
}

private fun DrawScope.drawGlyph(
    glyph: Glyph,
    color: Color,
    stroke: Float,
    cutoutColor: Color?,
) {
    val line = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (glyph) {
        Glyph.APPS -> {
            val corner = CornerRadius(1.8f, 1.8f)
            val cell = Size(5.4f, 5.4f)
            drawRoundRect(color, Offset(4.2f, 4.2f), cell, corner, style = Fill)
            drawRoundRect(color, Offset(14.4f, 4.2f), cell, corner, style = Fill)
            drawRoundRect(color, Offset(4.2f, 14.4f), cell, corner, style = Fill)
            drawRoundRect(color, Offset(14.4f, 14.4f), cell, corner, style = Fill)
        }

        Glyph.SETTINGS -> {
            drawLine(color, Offset(3.5f, 6.5f), Offset(20.5f, 6.5f), stroke, StrokeCap.Round)
            drawLine(color, Offset(3.5f, 12f), Offset(20.5f, 12f), stroke, StrokeCap.Round)
            drawLine(color, Offset(3.5f, 17.5f), Offset(20.5f, 17.5f), stroke, StrokeCap.Round)
            // A cut-out halo makes the three knobs read as sliders, not a hamburger menu.
            val knobs = listOf(Offset(15f, 6.5f), Offset(8.5f, 12f), Offset(14f, 17.5f))
            knobs.forEach { center ->
                if (cutoutColor != null) drawCircle(cutoutColor, 3.5f, center)
                drawCircle(color, 2.3f, center)
            }
        }

        Glyph.SEARCH -> {
            drawCircle(color, 6.1f, Offset(10.5f, 10.5f), style = line)
            drawLine(color, Offset(15.2f, 15.2f), Offset(20.5f, 20.5f), stroke, StrokeCap.Round)
        }

        Glyph.CLOSE -> {
            drawLine(color, Offset(6.5f, 6.5f), Offset(17.5f, 17.5f), stroke, StrokeCap.Round)
            drawLine(color, Offset(17.5f, 6.5f), Offset(6.5f, 17.5f), stroke, StrokeCap.Round)
        }

        Glyph.BACK -> {
            val path = Path().apply {
                moveTo(14.5f, 5.5f)
                lineTo(8f, 12f)
                lineTo(14.5f, 18.5f)
            }
            drawPath(path, color, style = line)
        }

        Glyph.DOWN -> {
            val path = Path().apply {
                moveTo(5.5f, 9.5f)
                lineTo(12f, 16f)
                lineTo(18.5f, 9.5f)
            }
            drawPath(path, color, style = line)
        }

        Glyph.BOOKMARK, Glyph.BOOKMARK_FILLED -> {
            val path = Path().apply {
                moveTo(6.5f, 4.5f)
                lineTo(17.5f, 4.5f)
                lineTo(17.5f, 19.5f)
                lineTo(12f, 15.6f)
                lineTo(6.5f, 19.5f)
                close()
            }
            drawPath(
                path = path,
                color = color,
                style = if (glyph == Glyph.BOOKMARK_FILLED) Fill else line,
            )
        }

        Glyph.PAUSE -> {
            drawRoundRect(
                color = color,
                topLeft = Offset(7.4f, 5f),
                size = Size(3.2f, 14f),
                cornerRadius = CornerRadius(1.6f, 1.6f),
                style = Fill,
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(13.4f, 5f),
                size = Size(3.2f, 14f),
                cornerRadius = CornerRadius(1.6f, 1.6f),
                style = Fill,
            )
        }

        Glyph.INFO -> {
            drawCircle(color, 8.4f, Offset(12f, 12f), style = line)
            drawCircle(color, 1.15f, Offset(12f, 8.1f), style = Fill)
            drawLine(color, Offset(12f, 11.3f), Offset(12f, 16.4f), stroke, StrokeCap.Round)
        }

        Glyph.CHECK -> {
            val path = Path().apply {
                moveTo(5f, 12.5f)
                lineTo(10f, 17.4f)
                lineTo(19f, 7.5f)
            }
            drawPath(path, color, style = line)
        }

        Glyph.NOTE -> {
            val outline = Path().apply {
                moveTo(6f, 3.8f)
                lineTo(14.2f, 3.8f)
                lineTo(18.2f, 7.8f)
                lineTo(18.2f, 20.2f)
                lineTo(6f, 20.2f)
                close()
            }
            drawPath(outline, color, style = line)
            val fold = Path().apply {
                moveTo(14.2f, 3.8f)
                lineTo(14.2f, 7.8f)
                lineTo(18.2f, 7.8f)
            }
            drawPath(fold, color, style = line)
            drawLine(color, Offset(9f, 12.4f), Offset(15.2f, 12.4f), stroke, StrokeCap.Round)
            drawLine(color, Offset(9f, 16f), Offset(13.2f, 16f), stroke, StrokeCap.Round)
        }

        Glyph.PLUS -> {
            drawLine(color, Offset(12f, 5f), Offset(12f, 19f), stroke, StrokeCap.Round)
            drawLine(color, Offset(5f, 12f), Offset(19f, 12f), stroke, StrokeCap.Round)
        }

        Glyph.TIMER -> {
            drawCircle(color, 7.4f, Offset(12f, 13.2f), style = line)
            drawLine(color, Offset(10f, 3.6f), Offset(14f, 3.6f), stroke, StrokeCap.Round)
            drawLine(color, Offset(12f, 3.6f), Offset(12f, 5.8f), stroke, StrokeCap.Round)
            drawLine(color, Offset(12f, 13.2f), Offset(12f, 9.4f), stroke, StrokeCap.Round)
            drawLine(color, Offset(12f, 13.2f), Offset(14.8f, 13.2f), stroke, StrokeCap.Round)
        }

        Glyph.SUN -> {
            drawCircle(color, 4f, Offset(12f, 12f), style = line)
            drawSunRays(color, stroke, Offset(12f, 12f), 6.8f, 9.4f, 0f, 7, 8)
        }

        Glyph.PARTLY_CLOUDY -> {
            val sunCenter = Offset(8.3f, 8.2f)
            drawCircle(color, 3.1f, sunCenter, style = line)
            drawSunRays(color, stroke, sunCenter, 5.1f, 7.2f, 180f, 3, 4)
            translate(left = 2.6f, top = 4.4f) {
                scale(0.82f, 0.82f, pivot = Offset(12f, 12f)) {
                    drawPath(cloudPath(), color, style = line)
                }
            }
        }

        Glyph.CLOUD -> drawPath(cloudPath(), color, style = line)

        Glyph.FOG -> {
            drawLine(color, Offset(4f, 7f), Offset(17f, 7f), stroke, StrokeCap.Round)
            drawLine(color, Offset(8f, 11f), Offset(20.5f, 11f), stroke, StrokeCap.Round)
            drawLine(color, Offset(3.5f, 15f), Offset(16f, 15f), stroke, StrokeCap.Round)
            drawLine(color, Offset(8f, 19f), Offset(20f, 19f), stroke, StrokeCap.Round)
        }

        Glyph.RAIN -> {
            translate(top = -2.6f) { drawPath(cloudPath(), color, style = line) }
            drawLine(color, Offset(8.2f, 17.2f), Offset(7.2f, 20.4f), stroke, StrokeCap.Round)
            drawLine(color, Offset(12.2f, 17.2f), Offset(11.2f, 20.4f), stroke, StrokeCap.Round)
            drawLine(color, Offset(16.2f, 17.2f), Offset(15.2f, 20.4f), stroke, StrokeCap.Round)
        }

        Glyph.SNOW -> {
            translate(top = -2.6f) { drawPath(cloudPath(), color, style = line) }
            drawCircle(color, 1.15f, Offset(8f, 18.4f), style = Fill)
            drawCircle(color, 1.15f, Offset(12f, 20.4f), style = Fill)
            drawCircle(color, 1.15f, Offset(16f, 18.4f), style = Fill)
        }

        Glyph.STORM -> {
            translate(top = -3f) { drawPath(cloudPath(), color, style = line) }
            val bolt = Path().apply {
                moveTo(13.2f, 15.4f)
                lineTo(9.2f, 19.9f)
                lineTo(11.8f, 19.9f)
                lineTo(10.3f, 23.4f)
                lineTo(15f, 18.5f)
                lineTo(12.4f, 18.5f)
                close()
            }
            drawPath(bolt, color, style = Fill)
        }
    }
}

private fun cloudPath(): Path = Path().apply {
    moveTo(7.2f, 18f)
    cubicTo(4.7f, 18f, 3f, 16.2f, 3f, 14f)
    cubicTo(3f, 11.9f, 4.5f, 10.2f, 6.6f, 10f)
    cubicTo(7.2f, 7.2f, 9.5f, 5.2f, 12.4f, 5.2f)
    cubicTo(15.4f, 5.2f, 17.8f, 7.2f, 18.5f, 10.1f)
    cubicTo(20.5f, 10.4f, 22f, 12.1f, 22f, 14.2f)
    cubicTo(22f, 16.3f, 20.3f, 18f, 18.2f, 18f)
    close()
}

private fun DrawScope.drawSunRays(
    color: Color,
    stroke: Float,
    center: Offset,
    innerRadius: Float,
    outerRadius: Float,
    startDegrees: Float,
    rayCount: Int,
    stepDegrees: Int,
) {
    repeat(rayCount) { index ->
        val radians = (startDegrees + index * stepDegrees) * PI / 180.0
        val dx = cos(radians).toFloat()
        val dy = sin(radians).toFloat()
        drawLine(
            color = color,
            start = Offset(center.x + dx * innerRadius, center.y + dy * innerRadius),
            end = Offset(center.x + dx * outerRadius, center.y + dy * outerRadius),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}
