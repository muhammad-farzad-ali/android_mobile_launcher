package com.still.launcher.ui

import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.launcher.data.AppEntry
import com.still.launcher.data.IconStyle
import com.still.launcher.model.AppListRules

@Composable
fun DrawerScreen(
    apps: List<AppEntry>,
    hiddenKeys: Set<String>,
    pinnedKeys: List<String>,
    iconStyle: IconStyle,
    query: String,
    onQueryChange: (String) -> Unit,
    loadIcon: (AppEntry) -> Drawable?,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onClose: () -> Unit,
    onOpenBrainDump: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalStillColors.current

    val visibleApps = remember(apps, hiddenKeys, query) {
        AppListRules.arrangeApps(
            apps = apps,
            hidden = hiddenKeys,
            query = query,
            key = { it.key },
            label = { it.label },
        )
    }
    val pinnedNow = remember(pinnedKeys, hiddenKeys, apps) {
        AppListRules.activePins(
            pinned = pinnedKeys,
            availableKeys = apps.asSequence().map { it.key }.toSet(),
            hidden = hiddenKeys,
        ).toSet()
    }
    val rows = remember(visibleApps) {
        buildList {
            AppListRules.sections(visibleApps) { it.label }.forEach { (letter, entries) ->
                add(DrawerRow.Header(letter))
                entries.forEach { add(DrawerRow.Item(it)) }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                StillGlyph(glyph = Glyph.DOWN, contentDescription = "Back to home")
            }
            Spacer(Modifier.width(2.dp))
            Text(
                text = "Apps",
                modifier = Modifier.weight(1f),
                color = colors.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.4).sp,
            )
            IconButton(onClick = onOpenBrainDump) {
                StillGlyph(
                    glyph = Glyph.NOTE,
                    color = colors.text,
                    contentDescription = "Brain dump",
                )
            }
            IconButton(onClick = onOpenSettings) {
                StillGlyph(
                    glyph = Glyph.SETTINGS,
                    color = colors.text,
                    cutoutColor = colors.background,
                    contentDescription = "Settings",
                )
            }
        }

        SearchField(
            query = query,
            onQueryChange = onQueryChange,
            onClear = { onQueryChange("") },
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp),
        )

        val hint = if (query.isBlank()) {
            "Long-press an app to pin or pause."
        } else if (visibleApps.size == 1) {
            "1 result"
        } else {
            "${visibleApps.size} results"
        }
        Text(
            text = hint,
            modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 12.dp, bottom = 4.dp),
            color = colors.subtle,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )

        if (visibleApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .imePadding()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (query.isBlank()) "No apps to show" else "No apps found",
                        color = colors.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (query.isBlank()) {
                            "Paused apps are hidden here. Restore them in Settings."
                        } else {
                            "Try a shorter or different search."
                        },
                        color = colors.muted,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .imePadding(),
                contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
            ) {
                items(
                    items = rows,
                    key = { row ->
                        when (row) {
                            is DrawerRow.Header -> "header-${row.letter}"
                            is DrawerRow.Item -> "app-${row.app.key}"
                        }
                    },
                    contentType = { row -> if (row is DrawerRow.Header) "header" else "app" },
                ) { row ->
                    when (row) {
                        is DrawerRow.Header -> SectionHeader(row.letter)
                        is DrawerRow.Item -> DrawerAppRow(
                            app = row.app,
                            isPinned = row.app.key in pinnedNow,
                            iconStyle = iconStyle,
                            loadIcon = loadIcon,
                            onClick = { onLaunchApp(row.app) },
                            onLongClick = { onAppLongPress(row.app) },
                        )
                    }
                }
            }
        }
    }
}

private sealed interface DrawerRow {
    data class Header(val letter: Char) : DrawerRow
    data class Item(val app: AppEntry) : DrawerRow
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalStillColors.current
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(18.dp)

    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .semantics { contentDescription = "Search apps" },
        singleLine = true,
        textStyle = TextStyle(
            color = colors.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
        ),
        cursorBrush = SolidColor(colors.text),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = if (query.isEmpty()) 16.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StillGlyph(
                    glyph = Glyph.SEARCH,
                    modifier = Modifier.size(20.dp),
                    color = colors.muted,
                )
                Spacer(Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search apps",
                            color = colors.muted,
                            fontSize = 16.sp,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onClear)
                            .semantics { contentDescription = "Clear search" },
                        contentAlignment = Alignment.Center,
                    ) {
                        StillGlyph(
                            glyph = Glyph.CLOSE,
                            modifier = Modifier.size(16.dp),
                            color = colors.muted,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun SectionHeader(letter: Char) {
    Text(
        text = letter.toString(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 26.dp, end = 24.dp, top = 18.dp, bottom = 4.dp)
            .semantics { heading() },
        color = LocalStillColors.current.muted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.4.sp,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: AppEntry,
    isPinned: Boolean,
    iconStyle: IconStyle,
    loadIcon: (AppEntry) -> Drawable?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = LocalStillColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .combinedClickable(
                onClickLabel = "Open ${app.label}",
                onLongClickLabel = "App options",
                role = Role.Button,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(horizontal = 24.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            app = app,
            style = iconStyle,
            loadIcon = loadIcon,
            tint = colors.text,
            modifier = Modifier.size(32.dp),
        )
        Spacer(Modifier.width(18.dp))
        Text(
            text = app.label,
            modifier = Modifier.weight(1f),
            color = colors.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (isPinned) {
            Spacer(Modifier.width(8.dp))
            StillGlyph(
                glyph = Glyph.BOOKMARK_FILLED,
                modifier = Modifier.size(14.dp),
                color = colors.accent,
                contentDescription = "Pinned",
            )
        }
    }
}
