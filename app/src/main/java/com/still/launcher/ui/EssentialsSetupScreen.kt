package com.still.launcher.ui

import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.launcher.data.AppEntry
import com.still.launcher.data.IconStyle
import com.still.launcher.model.AppListRules

/**
 * One-time first-run picker and the editor behind Settings > Essentials. Selection order becomes
 * home order, so the first app picked lands in the first fixed spot.
 */
@Composable
fun EssentialsSetupScreen(
    apps: List<AppEntry>,
    initialSelection: List<String>,
    isFirstRun: Boolean,
    iconStyle: IconStyle,
    loadIcon: (AppEntry) -> Drawable?,
    onApply: (List<String>) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalStillColors.current
    val availableKeys = apps.asSequence().map { it.key }.toSet()
    var selectedCsv by rememberSaveable(initialSelection) {
        mutableStateOf(initialSelection.filter { it in availableKeys }.joinToString("\n"))
    }
    val selectedKeys = if (selectedCsv.isEmpty()) emptyList() else selectedCsv.split("\n")
    val atLimit = selectedKeys.size >= AppListRules.MAX_PINNED

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(Unit) { detectTapGestures { } }
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp, end = 28.dp, top = 24.dp),
        ) {
            Text(
                text = if (isFirstRun) "FIRST SETUP" else "EDIT ESSENTIALS",
                color = colors.subtle,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Pick up to four apps",
                color = colors.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 34.sp,
                letterSpacing = (-0.4).sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "These live in fixed spots on your home screen. Everything else stays " +
                    "one tap away in Apps.",
                color = colors.muted,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (atLimit) {
                    "4 of 4 selected · Unselect one to swap."
                } else {
                    "${selectedKeys.size} of 4 selected"
                },
                color = colors.subtle,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }

        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No launchable apps were found. You can skip this for now.",
                    color = colors.muted,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp),
            ) {
                items(items = apps, key = { it.key }) { app ->
                    val isSelected = app.key in selectedKeys
                    EssentialAppRow(
                        app = app,
                        isSelected = isSelected,
                        enabled = isSelected || !atLimit,
                        iconStyle = iconStyle,
                        loadIcon = loadIcon,
                        onToggle = {
                            selectedCsv = AppListRules.toggleEssential(selectedKeys, app.key)
                                .joinToString("\n")
                        },
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 10.dp),
        ) {
            val count = selectedKeys.size
            val primaryLabel = when {
                count == 0 && isFirstRun -> "Start with empty home"
                count == 0 -> "Save essentials"
                count == 1 -> "Pin 1 app"
                else -> "Pin $count apps"
            }
            PrimaryButton(
                text = primaryLabel,
                onClick = { onApply(selectedKeys.toList()) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            QuietAction(
                text = if (isFirstRun) "Skip for now" else "Cancel",
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth(),
                color = colors.muted,
            )
        }
    }
}

@Composable
private fun EssentialAppRow(
    app: AppEntry,
    isSelected: Boolean,
    enabled: Boolean,
    iconStyle: IconStyle,
    loadIcon: (AppEntry) -> Drawable?,
    onToggle: () -> Unit,
) {
    val colors = LocalStillColors.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(shape)
            .toggleable(
                value = isSelected,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            app = app,
            style = iconStyle,
            loadIcon = loadIcon,
            tint = colors.text,
            modifier = Modifier.size(30.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = app.label,
            modifier = Modifier.weight(1f),
            color = if (enabled || isSelected) colors.text else colors.subtle,
            fontSize = 16.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (isSelected) colors.accent else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (isSelected) colors.accent else colors.lineStrong,
                    shape = RoundedCornerShape(9.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                StillGlyph(
                    glyph = Glyph.CHECK,
                    modifier = Modifier.size(16.dp),
                    color = colors.onAccent,
                )
            }
        }
    }
}
