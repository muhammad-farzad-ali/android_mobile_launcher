package com.still.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.still.launcher.data.FocusCompletion
import com.still.launcher.data.MAX_NEXT_STEP_LENGTH
import com.still.launcher.model.BrainDumpRules
import com.still.launcher.model.FocusRules
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextStepSheet(
    current: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = LocalStillColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var text by rememberSaveable(current) { mutableStateOf(current) }

    fun hideThen(action: () -> Unit) {
        scope.launch {
            sheetState.hide()
            action()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.text,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(width = 36.dp, height = 4.dp, color = colors.lineStrong)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
        ) {
            Text(
                text = "One Next Step",
                color = colors.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "One thing at a time. Leave it blank to keep home clear.",
                color = colors.muted,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(18.dp))
            QuietTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = "e.g. Send the email I've been avoiding",
                modifier = Modifier.fillMaxWidth(),
                maxLines = 2,
                maxLength = MAX_NEXT_STEP_LENGTH,
                autoFocus = true,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${text.length} / $MAX_NEXT_STEP_LENGTH",
                modifier = Modifier.fillMaxWidth(),
                color = colors.subtle,
                fontSize = 11.sp,
                textAlign = TextAlign.End,
            )
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = "Save next step",
                onClick = {
                    val cleaned = text.trim()
                    hideThen { onSave(cleaned) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = text.isNotBlank(),
            )
            Spacer(Modifier.height(4.dp))
            if (current.isNotBlank()) {
                QuietAction(
                    text = "Clear next step",
                    onClick = { hideThen { onSave("") } },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.muted,
                )
            }
            QuietAction(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                color = colors.muted,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrainDumpCaptureSheet(
    savedCount: Int,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onViewSaved: () -> Unit,
) {
    val colors = LocalStillColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var text by rememberSaveable { mutableStateOf("") }

    fun hideThen(action: () -> Unit) {
        scope.launch {
            sheetState.hide()
            action()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.text,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(width = 36.dp, height = 4.dp, color = colors.lineStrong)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
        ) {
            Text(
                text = "Brain dump",
                color = colors.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Get it out of your head. It stays on this phone and never becomes a reminder.",
                color = colors.muted,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(16.dp))
            QuietTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = "What's on your mind?",
                modifier = Modifier.fillMaxWidth(),
                maxLines = 6,
                maxLength = BrainDumpRules.MAX_TEXT_LENGTH,
                autoFocus = true,
                imeAction = ImeAction.Default,
            )
            if (text.length > 800) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${text.length} / ${BrainDumpRules.MAX_TEXT_LENGTH}",
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.subtle,
                    fontSize = 11.sp,
                    textAlign = TextAlign.End,
                )
            }
            Spacer(Modifier.height(14.dp))
            PrimaryButton(
                text = "Save thought",
                onClick = {
                    val cleaned = text.trim()
                    hideThen { onSave(cleaned) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = text.isNotBlank(),
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuietAction(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    color = colors.muted,
                )
                if (savedCount > 0) {
                    QuietAction(
                        text = "Saved thoughts ($savedCount)",
                        onClick = { hideThen(onViewSaved) },
                        modifier = Modifier.weight(1f),
                        color = colors.text,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusSheet(
    initialTask: String,
    onDismiss: () -> Unit,
    onStart: (minutes: Int, task: String) -> Unit,
) {
    val colors = LocalStillColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var task by rememberSaveable(initialTask) {
        mutableStateOf(FocusRules.cleanTask(initialTask))
    }
    var minutes by rememberSaveable { mutableIntStateOf(25) }

    fun hideThen(action: () -> Unit) {
        scope.launch {
            sheetState.hide()
            action()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.text,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(width = 36.dp, height = 4.dp, color = colors.lineStrong)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
        ) {
            Text(
                text = "Focus block",
                color = colors.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "A quiet timer for one small step. Nothing is blocked, and nothing interrupts " +
                    "you. If you leave Still, the end note waits here for your return.",
                color = colors.muted,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "What are you working on? (optional)",
                color = colors.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(8.dp))
            QuietTextField(
                value = task,
                onValueChange = { task = it },
                placeholder = "One small next step",
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                maxLength = FocusRules.MAX_TASK_LENGTH,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "How long?",
                color = colors.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(8.dp))
            SegmentedControl(
                options = listOf(10 to "10 min", 25 to "25 min", 45 to "45 min"),
                selected = minutes,
                onSelect = { minutes = it },
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = "Start $minutes min",
                onClick = { hideThen { onStart(minutes, task) } },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            QuietAction(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                color = colors.muted,
            )
        }
    }
}

@Composable
fun FocusCompleteDialog(
    completion: FocusCompletion,
    onDone: () -> Unit,
    onExtend: () -> Unit,
) {
    val colors = LocalStillColors.current
    val shape = RoundedCornerShape(28.dp)
    val body = buildString {
        if (completion.task.isNotBlank()) {
            append("\u201C${completion.task}\u201D\n")
        }
        append("${completion.plannedMinutes} minutes done.")
    }

    Dialog(onDismissRequest = onDone) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.line, shape)
                .padding(24.dp),
        ) {
            Text(
                text = "Focus complete",
                color = colors.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = body,
                color = colors.muted,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(22.dp))
            PrimaryButton(
                text = "Done",
                onClick = onDone,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            QuietAction(
                text = "Add 5 more minutes",
                onClick = onExtend,
                modifier = Modifier.fillMaxWidth(),
                color = colors.text,
            )
        }
    }
}
