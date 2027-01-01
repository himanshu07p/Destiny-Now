package com.destiny.now.ui.screens.focus

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.destiny.now.data.prefs.MotionMode
import com.destiny.now.ui.components.TaskEditorSheet
import com.destiny.now.ui.components.formatCountdown
import com.destiny.now.ui.theme.LocalHapticsEnabled
import com.destiny.now.ui.theme.LocalMotionMode
import com.destiny.now.ui.theme.bouncyPress
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FocusScreen(
    taskId: String,
    onBack: () -> Unit,
    viewModel: FocusViewModel = koinViewModel(parameters = { parametersOf(taskId) })
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val item = state.item
    val motionMode = LocalMotionMode.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    var newStepText by remember { mutableStateOf("") }
    var showEditSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Focus Mode") },
                navigationIcon = {
                    val backTopInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onBack,
                        interactionSource = backTopInteraction,
                        modifier = Modifier.bouncyPress(backTopInteraction, pressedScale = 0.86f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (item != null) {
                        val editInteraction = remember { MutableInteractionSource() }
                        val delInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = { showEditSheet = true },
                            interactionSource = editInteraction,
                            modifier = Modifier.bouncyPress(editInteraction, pressedScale = 0.86f)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit task")
                        }
                        IconButton(
                            onClick = { viewModel.deleteTask(onBack) },
                            interactionSource = delInteraction,
                            modifier = Modifier.bouncyPress(delInteraction, pressedScale = 0.86f)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (item == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Task not found.")
            }
            return@Scaffold
        }

        val task = item.task
        val rawProgress = (state.sessionRemainingSec.toFloat() / state.sessionTotalSec.coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)
        val progress by animateFloatAsState(
            targetValue = rawProgress,
            animationSpec = if (motionMode == MotionMode.EXPRESSIVE) {
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            } else {
                spring(stiffness = Spring.StiffnessMedium)
            },
            label = "focus_progress"
        )
        val mins = state.sessionRemainingSec / 60
        val secs = state.sessionRemainingSec % 60

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatCountdown(
                    remainingMs = task.deadlineEpochMs - state.nowEpochMs,
                    deadlineEpochMs = task.deadlineEpochMs,
                    startTimeEpochMs = task.startTimeEpochMs,
                    nowEpochMs = state.nowEpochMs
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(28.dp))

            val isFinished = state.sessionRemainingSec == 0
            val haloScale = if (state.timerRunning && !isFinished) {
                val infiniteTransition = rememberInfiniteTransition(label = "focus_halo")
                val animated by infiniteTransition.animateFloat(
                    initialValue = 0.96f,
                    targetValue = 1.07f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2400),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "halo_scale"
                )
                animated
            } else {
                1f
            }

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(252.dp)) {
                Box(
                    modifier = Modifier
                        .size(236.dp)
                        .graphicsLayer {
                            scaleX = haloScale * 1.03f
                            scaleY = haloScale * 1.03f
                        }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                )
                Box(
                    modifier = Modifier
                        .size(204.dp)
                        .graphicsLayer {
                            scaleX = haloScale
                            scaleY = haloScale
                        }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f))
                )
                CircularWavyProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(220.dp)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isFinished) "Nice!" else "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            isFinished -> "Session complete"
                            state.timerRunning -> "Focusing"
                            else -> "Paused"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Tomato-inspired expressive pill controls
            val resetInteraction = remember { MutableInteractionSource() }
            val toggleInteraction = remember { MutableInteractionSource() }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.resetTimer()
                    },
                    interactionSource = resetInteraction,
                    modifier = Modifier
                        .size(56.dp)
                        .bouncyPress(resetInteraction, pressedScale = 0.90f)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                }
                Button(
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleTimer()
                    },
                    interactionSource = toggleInteraction,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(60.dp)
                        .bouncyPress(toggleInteraction, pressedScale = 0.93f)
                ) {
                    Icon(
                        imageVector = if (state.timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Toggle timer",
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        if (state.timerRunning) "Pause" else "Focus",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                val extendInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = viewModel::extendFiveMinutes,
                    interactionSource = extendInteraction,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(56.dp)
                        .bouncyPress(extendInteraction, pressedScale = 0.90f)
                ) {
                    Text("+5m", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (!task.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(20.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Micro-steps",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    item.orderedSubTasks.forEach { sub ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = sub.isDone,
                                onCheckedChange = { checked ->
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleSubTask(sub.id, checked)
                                }
                            )
                            Text(
                                text = sub.title,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (sub.isDone) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newStepText,
                            onValueChange = { newStepText = it },
                            label = { Text("Add a tiny step...") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        val addStepInteraction = remember { MutableInteractionSource() }
                        FilledTonalIconButton(
                            onClick = {
                                viewModel.addSubTask(newStepText)
                                newStepText = ""
                            },
                            enabled = newStepText.isNotBlank(),
                            interactionSource = addStepInteraction,
                            modifier = Modifier.bouncyPress(addStepInteraction, pressedScale = 0.86f)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add micro-step")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val backBtnInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = onBack,
                    interactionSource = backBtnInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .bouncyPress(backBtnInteraction, pressedScale = 0.92f)
                ) {
                    Text("Back")
                }
                val doneInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.markTaskDone(onBack)
                    },
                    interactionSource = doneInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .bouncyPress(doneInteraction, pressedScale = 0.92f)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Done")
                }
            }
        }
    }

    if (showEditSheet && item != null) {
        TaskEditorSheet(
            initialTask = item.task,
            onDismiss = { showEditSheet = false },
            onSave = { title, notes, deadlineMs, priority, est, recurrence, startMs, preMin, customMs ->
                viewModel.updateTask(
                    title = title,
                    notes = notes,
                    deadlineEpochMs = deadlineMs,
                    priority = priority,
                    estimatedMinutes = est,
                    recurrenceRule = recurrence,
                    startTimeEpochMs = startMs,
                    preDeadlineMinutes = preMin,
                    customReminderEpochMs = customMs
                )
            }
        )
    }
}
