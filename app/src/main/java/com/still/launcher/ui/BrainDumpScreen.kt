package com.still.launcher.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.launcher.data.BrainDumpNote
import com.still.launcher.model.ClockFormatter
import java.time.ZoneId
import java.util.Locale

@Composable
fun BrainDumpScreen(
    notes: List<BrainDumpNote>,
    onBack: () -> Unit,
    onCapture: () -> Unit,
    onShare: (BrainDumpNote) -> Unit,
    onDeleteRequest: (BrainDumpNote) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalStillColors.current
    val context = LocalContext.current
    val locale = Locale.getDefault()
    val is24Hour = DateFormat.is24HourFormat(context)
    val zone = ZoneId.systemDefault()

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
            IconButton(onClick = onBack) {
                StillGlyph(glyph = Glyph.BACK, contentDescription = "Back")
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Brain dump",
                modifier = Modifier.weight(1f),
                color = colors.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onCapture) {
                StillGlyph(
                    glyph = Glyph.PLUS,
                    color = colors.text,
                    contentDescription = "Capture a thought",
                )
            }
        }

        if (notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StillGlyph(
                        glyph = Glyph.NOTE,
                        modifier = Modifier.size(30.dp),
                        color = colors.subtle,
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Nothing saved",
                        color = colors.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Put a thought here so it stops circling. It stays on this phone " +
                            "and never becomes a reminder or a badge.",
                        color = colors.muted,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    PrimaryButton(
                        text = "Capture a thought",
                        onClick = onCapture,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items = notes, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        timestamp = ClockFormatter.noteTimestamp(
                            epochMillis = note.createdAtMillis,
                            zone = zone,
                            locale = locale,
                            is24Hour = is24Hour,
                        ),
                        onShare = { onShare(note) },
                        onDelete = { onDeleteRequest(note) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: BrainDumpNote,
    timestamp: String,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalStillColors.current
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 2.dp),
    ) {
        Text(
            text = note.text,
            modifier = Modifier.padding(end = 8.dp),
            color = colors.text,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = timestamp,
            modifier = Modifier.padding(start = 2.dp),
            color = colors.subtle,
            fontSize = 12.sp,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuietAction(
                text = "Share",
                onClick = onShare,
                color = colors.muted,
            )
            QuietAction(
                text = "Delete",
                onClick = onDelete,
                color = colors.muted,
            )
        }
    }
}
