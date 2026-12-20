package com.still.launcher.ui

import android.graphics.drawable.Drawable
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.still.launcher.data.AppEntry
import com.still.launcher.data.FocusSession
import com.still.launcher.data.HomeRoleState
import com.still.launcher.data.IconStyle
import com.still.launcher.model.AppListRules
import com.still.launcher.model.ClockFormatter
import com.still.launcher.model.FocusRules
import java.time.Duration
import java.time.ZonedDateTime
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    pinnedApps: List<AppEntry>,
    nextStep: String,
    bareHome: Boolean,
    activeFocus: FocusSession?,
    iconStyle: IconStyle,
    role: HomeRoleState,
    onOpenDrawer: () -> Unit,
    onOpenWorld: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onSetDefault: () -> Unit,
    onEditNextStep: () -> Unit,
    onStartFocus: () -> Unit,
    onEndFocus: () -> Unit,
    loadIcon: (AppEntry) -> Drawable?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalStillColors.current
    val now = rememberCurrentTime()
    val context = LocalContext.current
    val locale = Locale.getDefault()
    val is24Hour = DateFormat.is24HourFormat(context)
    val clock = ClockFormatter.clock(now, locale, is24Hour)
    val date = ClockFormatter.date(now, locale)

    val density = LocalDensity.current
    val openThreshold = with(density) { 56.dp.toPx() }
    val currentOnOpenDrawer by rememberUpdatedState(onOpenDrawer)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .pointerInput(openThreshold) {
                var totalDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        totalDrag += dragAmount
                        if (totalDrag < 0f) change.consume()
                    },
                    onDragEnd = {
                        if (totalDrag <= -openThreshold) currentOnOpenDrawer()
                        totalDrag = 0f
                    },
                    onDragCancel = { totalDrag = 0f },
                )
            },
    ) {
        val compact = maxHeight < 500.dp
        val fontScale = LocalDensity.current.fontScale
        val availableWidth = (maxWidth.value - 56f).coerceAtLeast(120f)
        val widthCap = availableWidth / (fontScale * 3.35f)
        val heightCap = if (compact) maxHeight.value * 0.20f / (fontScale * 1.2f) else 100f
        val clockSize = minOf(92f, widthCap, heightCap, if (compact) 58f else 92f).coerceAtLeast(30f)
        val periodSize = if (compact) 12f else 14f

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
        ) {
            Spacer(Modifier.height(if (compact) 8.dp else 20.dp))

            if (!role.isDefaultHome) {
                PreviewBanner(
                    canRequest = role.canRequest,
                    compact = compact,
                    onSetDefault = onSetDefault,
                )
                Spacer(Modifier.height(if (compact) 14.dp else 30.dp))
            } else {
                Spacer(Modifier.height(if (compact) 8.dp else 34.dp))
            }

            Text(
                text = date,
                color = colors.muted,
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = if (compact) 1.2.sp else 1.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = clock.time,
                    modifier = Modifier.alignByBaseline(),
                    color = colors.text,
                    fontSize = clockSize.sp,
                    lineHeight = (clockSize * 1.05f).sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                clock.period?.let { period ->
                    Text(
                        text = period,
                        modifier = Modifier.alignByBaseline().padding(start = 7.dp),
                        color = colors.muted,
                        fontSize = periodSize.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp,
                    )
                }
            }

            if (activeFocus != null) {
                Spacer(Modifier.height(if (compact) 10.dp else 24.dp))
                FocusStrip(
                    session = activeFocus,
                    compact = compact,
                    onEnd = onEndFocus,
                )
            }

            // While a focus block is active its strip carries the task, so the Next card would
            // only repeat it. It returns as soon as the block ends.
            val showNextStep = !bareHome && nextStep.isNotBlank() && activeFocus == null
            if (showNextStep) {
                Spacer(Modifier.height(if (compact) 8.dp else 20.dp))
                NextStepCard(
                    text = nextStep,
                    compact = compact,
                    onClick = onEditNextStep,
                )
            }

            Spacer(Modifier.weight(1f))

            if (!bareHome && pinnedApps.isNotEmpty()) {
                PinnedAppsRow(
                    pinnedApps = pinnedApps,
                    iconStyle = iconStyle,
                    compact = compact,
                    loadIcon = loadIcon,
                    onLaunchApp = onLaunchApp,
                    onAppLongPress = onAppLongPress,
                )
                Spacer(Modifier.height(if (compact) 8.dp else 22.dp))
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (activeFocus == null) {
                    HomePillButton(
                        glyph = Glyph.TIMER,
                        text = "Focus",
                        onClick = onStartFocus,
                    )
                }
                HomePillButton(
                    glyph = Glyph.SUN,
                    text = "World",
                    onClick = onOpenWorld,
                )
                HomePillButton(
                    glyph = Glyph.APPS,
                    text = "Apps",
                    onClick = onOpenDrawer,
                )
            }
            Spacer(Modifier.height(if (compact) 6.dp else 16.dp))
        }
    }
}

@Composable
internal fun rememberCurrentTime(): ZonedDateTime {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }

    LaunchedEffect(Unit) {
        while (isActive) {
            val current = ZonedDateTime.now()
            now = current
            val nextMinute = current.withSecond(0).withNano(0).plusMinutes(1)
            val waitMillis = Duration.between(current, nextMinute).toMillis().coerceAtLeast(250L)
            delay(waitMillis)
        }
    }

    // On waking from sleep or returning from another app, catch up immediately.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        now = ZonedDateTime.now()
    }

    return now
}

@Composable
private fun PreviewBanner(
    canRequest: Boolean,
    compact: Boolean,
    onSetDefault: () -> Unit,
) {
    val colors = LocalStillColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .padding(
                start = 16.dp,
                end = if (canRequest) 8.dp else 16.dp,
                top = if (compact) 6.dp else 12.dp,
                bottom = if (compact) 6.dp else 12.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!compact) {
                Text(
                    text = "PREVIEW",
                    color = colors.subtle,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.3.sp,
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = if (compact) "Not your home screen yet" else "Still isn't your home screen yet",
                color = colors.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (canRequest) {
            Spacer(Modifier.width(4.dp))
            TextButton(
                onClick = onSetDefault,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
            ) {
                Text(
                    text = "Set default",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HomePillButton(
    glyph: Glyph,
    text: String,
    onClick: () -> Unit,
) {
    val colors = LocalStillColors.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(shape)
            .background(colors.surface)
            .border(BorderStroke(1.dp, colors.line), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        StillGlyph(glyph = glyph, modifier = Modifier.size(17.dp), color = colors.text)
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            color = colors.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
        )
    }
}

@Composable
private fun FocusStrip(
    session: FocusSession,
    compact: Boolean,
    onEnd: () -> Unit,
) {
    val colors = LocalStillColors.current
    val shape = RoundedCornerShape(22.dp)
    var nowMillis by remember(session) { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(session) {
        while (isActive) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        nowMillis = System.currentTimeMillis()
    }

    val progress = FocusRules.progress(session, nowMillis)
    val remaining = FocusRules.remainingLabel(session, nowMillis)
    val barWidth = progress.coerceIn(0.02f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .padding(
                start = 16.dp,
                end = 6.dp,
                top = if (compact) 6.dp else 10.dp,
                bottom = if (compact) 8.dp else 12.dp,
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FOCUS",
                    color = colors.subtle,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.3.sp,
                )
                if (session.task.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = session.task,
                        color = colors.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = remaining,
                color = colors.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            Spacer(Modifier.width(2.dp))
            QuietAction(
                text = "End",
                onClick = onEnd,
                color = colors.muted,
            )
        }
        Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 10.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.line),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barWidth)
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.accent),
            )
        }
    }
}

@Composable
private fun NextStepCard(
    text: String,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalStillColors.current
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .clickable(
                onClickLabel = "Edit next step",
                role = Role.Button,
                onClick = onClick,
            )
            .padding(
                start = 16.dp,
                end = 14.dp,
                top = if (compact) 8.dp else 12.dp,
                bottom = if (compact) 8.dp else 12.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "NEXT",
                color = colors.subtle,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.3.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = text,
                color = colors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 20.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Edit",
            color = colors.muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun PinnedAppsRow(
    pinnedApps: List<AppEntry>,
    iconStyle: IconStyle,
    compact: Boolean,
    loadIcon: (AppEntry) -> Drawable?,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        pinnedApps.forEach { app ->
            PinnedAppTile(
                app = app,
                iconStyle = iconStyle,
                compact = compact,
                loadIcon = loadIcon,
                onClick = { onLaunchApp(app) },
                onLongClick = { onAppLongPress(app) },
                modifier = Modifier.weight(1f),
            )
        }
        repeat((AppListRules.MAX_PINNED - pinnedApps.size).coerceAtLeast(0)) {
            Spacer(Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedAppTile(
    app: AppEntry,
    iconStyle: IconStyle,
    compact: Boolean,
    loadIcon: (AppEntry) -> Drawable?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalStillColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClickLabel = "Open ${app.label}",
                onLongClickLabel = "App options",
                role = Role.Button,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(horizontal = 2.dp, vertical = if (compact) 4.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(if (compact) 38.dp else 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                app = app,
                style = iconStyle,
                loadIcon = loadIcon,
                tint = colors.text,
                modifier = Modifier.size(if (compact) 30.dp else 36.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = app.label,
            color = colors.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
