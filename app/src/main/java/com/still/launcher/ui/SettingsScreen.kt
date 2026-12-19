package com.still.launcher.ui

import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.launcher.data.AppEntry
import com.still.launcher.data.HomeRoleState
import com.still.launcher.data.IconStyle
import com.still.launcher.data.ThemeMode

@Composable
fun SettingsScreen(
    role: HomeRoleState,
    pinnedApps: List<AppEntry>,
    pausedApps: List<AppEntry>,
    iconStyle: IconStyle,
    themeMode: ThemeMode,
    loadIcon: (AppEntry) -> Drawable?,
    onBack: () -> Unit,
    onSetDefault: () -> Unit,
    onUnpin: (AppEntry) -> Unit,
    onRestoreRequest: (AppEntry) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onIconStyleChange: (IconStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalStillColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 24.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                StillGlyph(glyph = Glyph.BACK, contentDescription = "Back")
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Settings",
                modifier = Modifier.weight(1f),
                color = colors.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.4).sp,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).imePadding(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 28.dp),
        ) {
            item(key = "home-role") {
                SectionLabel("Home screen")
                HomeRoleCard(role = role, onSetDefault = onSetDefault)
            }

            item(key = "pinned") {
                SectionLabel("Pinned to home")
                GroupCard {
                    if (pinnedApps.isEmpty()) {
                        HintText("Nothing pinned yet. Long-press an app in the drawer and choose Pin to home.")
                    } else {
                        Column {
                            pinnedApps.forEachIndexed { index, app ->
                                SettingsAppRow(
                                    app = app,
                                    iconStyle = iconStyle,
                                    loadIcon = loadIcon,
                                    actionLabel = "Unpin",
                                    actionColor = colors.muted,
                                    onAction = { onUnpin(app) },
                                )
                                if (index < pinnedApps.lastIndex) Hairline(startIndent = 60.dp)
                            }
                        }
                    }
                }
            }

            item(key = "paused") {
                SectionLabel("Paused apps")
                GroupCard {
                    if (pausedApps.isEmpty()) {
                        HintText("Nothing is paused. Long-press an app in the drawer and choose Pause app to hide it.")
                    } else {
                        Column {
                            pausedApps.forEachIndexed { index, app ->
                                SettingsAppRow(
                                    app = app,
                                    iconStyle = iconStyle,
                                    loadIcon = loadIcon,
                                    actionLabel = "Restore",
                                    actionColor = colors.text,
                                    onAction = { onRestoreRequest(app) },
                                )
                                if (index < pausedApps.lastIndex) Hairline(startIndent = 60.dp)
                            }
                        }
                    }
                }
            }

            item(key = "appearance") {
                SectionLabel("Appearance")
                GroupCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "Theme",
                        color = colors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Monochrome in every mode. Ink is the default.",
                        color = colors.muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    SegmentedControl(
                        options = listOf(
                            ThemeMode.INK to "Ink",
                            ThemeMode.PAPER to "Paper",
                            ThemeMode.SYSTEM to "System",
                        ),
                        selected = themeMode,
                        onSelect = onThemeChange,
                    )

                    Spacer(Modifier.height(18.dp))
                    Hairline()
                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = "Icons",
                        color = colors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Monochrome tints Android 13 themed icons and desaturates the rest. " +
                            "Original keeps each app's colours.",
                        color = colors.muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    SegmentedControl(
                        options = listOf(
                            IconStyle.MONO to "Monochrome",
                            IconStyle.ORIGINAL to "Original",
                        ),
                        selected = iconStyle,
                        onSelect = onIconStyleChange,
                    )
                }
            }

            item(key = "about") {
                Spacer(Modifier.height(34.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Still 1.0.0",
                        color = colors.muted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "No internet permission  ·  No accounts  ·  No tracking",
                        color = colors.subtle,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalStillColors.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
private fun HintText(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        color = LocalStillColors.current.muted,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    )
}

@Composable
private fun HomeRoleCard(
    role: HomeRoleState,
    onSetDefault: () -> Unit,
) {
    val colors = LocalStillColors.current
    GroupCard(contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (role.isDefaultHome) colors.text else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (role.isDefaultHome) colors.text else colors.lineStrong,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (role.isDefaultHome) {
                    StillGlyph(
                        glyph = Glyph.CHECK,
                        modifier = Modifier.size(14.dp),
                        color = colors.background,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (role.isDefaultHome) {
                        "Still is your home screen"
                    } else {
                        "Still isn't your home screen yet"
                    },
                    color = colors.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 22.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (role.isDefaultHome) {
                        "Pressing Home from anywhere brings you back here."
                    } else {
                        "Choose Still as your default home to replace your current launcher."
                    },
                    color = colors.muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
        }

        if (!role.isDefaultHome && role.canRequest) {
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = "Set as default home",
                onClick = onSetDefault,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!role.isDefaultHome && !role.canRequest) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Default home can't be changed on this device.",
                color = colors.subtle,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
        }
    }
}

@Composable
private fun SettingsAppRow(
    app: AppEntry,
    iconStyle: IconStyle,
    loadIcon: (AppEntry) -> Drawable?,
    actionLabel: String,
    actionColor: Color,
    onAction: () -> Unit,
) {
    val colors = LocalStillColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            app = app,
            style = iconStyle,
            loadIcon = loadIcon,
            tint = colors.text,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = app.label,
            modifier = Modifier.weight(1f),
            color = colors.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(4.dp))
        QuietAction(
            text = actionLabel,
            onClick = onAction,
            color = actionColor,
        )
    }
}
