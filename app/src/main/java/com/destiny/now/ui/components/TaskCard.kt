package com.destiny.now.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.destiny.now.data.local.model.Priority
import com.destiny.now.data.local.model.RecurrenceRule
import com.destiny.now.data.local.model.TaskWithSubTasks
import com.destiny.now.data.prefs.CardDensity
import com.destiny.now.data.prefs.MotionMode
import com.destiny.now.ui.theme.LocalAdhdMode
import com.destiny.now.ui.theme.LocalCardDensity
import com.destiny.now.ui.theme.LocalHapticsEnabled
import com.destiny.now.ui.theme.LocalMotionMode
import com.destiny.now.ui.theme.bouncyPress
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TaskCard(
    item: TaskWithSubTasks,
    nowEpochMs: Long,
    onOpenFocus: () -> Unit,
    onToggleComplete: () -> Unit,
    onDeferTomorrow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val task = item.task
    val density = LocalCardDensity.current
    val motionMode = LocalMotionMode.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val adhdMode = LocalAdhdMode.current
    val haptics = LocalHapticFeedback.current

    val (containerColor, contentColor) = when (task.priority) {
        Priority.HIGH -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        Priority.MEDIUM -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        Priority.LOW -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }

    val windowStartMs = task.startTimeEpochMs ?: task.scheduledAtEpochMs
    val totalWindowMs = (task.deadlineEpochMs - windowStartMs).coerceAtLeast(60_000L)
    val remainingMs = task.deadlineEpochMs - nowEpochMs
    val rawProgress = ((remainingMs.toFloat()) / totalWindowMs.toFloat()).coerceIn(0f, 1f)
    val progress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = if (motionMode == MotionMode.EXPRESSIVE) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "task_progress"
    )
    val doneSubs = item.subTasks.count { it.isDone }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && motionMode == MotionMode.EXPRESSIVE) 0.955f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "card_press_scale"
    )

    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleComplete()
                    true
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDeferTomorrow()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    val pad = if (density == CardDensity.COMPACT) 12.dp else 16.dp
    val corner = if (density == CardDensity.COMPACT) 20.dp else 26.dp

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        backgroundContent = {
            val bgColor by animateColorAsState(
                targetValue = when (swipeState.targetValue) {
                    SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primary
                    SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.tertiaryContainer
                    SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                label = "swipe_bg"
            )
            val isStart = swipeState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val labelTint = if (isStart) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onTertiaryContainer
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(corner))
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (isStart) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                if (isStart) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Complete",
                            tint = labelTint
                        )
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                            color = labelTint
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Tomorrow",
                            style = MaterialTheme.typography.labelLarge,
                            color = labelTint
                        )
                        Icon(
                            imageVector = Icons.Rounded.Snooze,
                            contentDescription = "Defer tomorrow",
                            tint = labelTint
                        )
                    }
                }
            }
        }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onOpenFocus
                ),
            shape = RoundedCornerShape(corner),
            border = BorderStroke(1.dp, contentColor.copy(alpha = 0.10f)),
            colors = CardDefaults.cardColors(
                containerColor = containerColor,
                contentColor = contentColor
            )
        ) {
            Column(modifier = Modifier.padding(pad)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val checkInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleComplete()
                        },
                        interactionSource = checkInteraction,
                        modifier = Modifier
                            .size(32.dp)
                            .bouncyPress(checkInteraction, pressedScale = 0.80f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Mark done",
                            tint = contentColor
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title,
                            style = if (density == CardDensity.COMPACT) {
                                MaterialTheme.typography.titleSmall
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatCountdown(
                                remainingMs = remainingMs,
                                deadlineEpochMs = task.deadlineEpochMs,
                                startTimeEpochMs = task.startTimeEpochMs,
                                nowEpochMs = nowEpochMs
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.85f)
                        )
                    }

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = contentColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = task.priority.label,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (density == CardDensity.COMPACT) 8.dp else 12.dp))

                if (adhdMode) {
                    LinearWavyProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = contentColor,
                        trackColor = contentColor.copy(alpha = 0.2f)
                    )
                } else {
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = contentColor,
                        trackColor = contentColor.copy(alpha = 0.2f)
                    )
                }

                Spacer(modifier = Modifier.height(if (density == CardDensity.COMPACT) 6.dp else 8.dp))

                val metaParts = buildList {
                    if (task.recurrenceRule != RecurrenceRule.NONE) add("↻ ${task.recurrenceRule.label}")
                    if (adhdMode) add("⚡ ${task.energyLevel.label}")
                    if (adhdMode && task.carriedOverCount > 0) add("Still here")
                    if (item.subTasks.isNotEmpty()) add("$doneSubs/${item.subTasks.size} steps")
                    task.estimatedMinutes?.let { add("${it}m") }
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun formatCountdown(
    remainingMs: Long,
    deadlineEpochMs: Long,
    startTimeEpochMs: Long? = null,
    nowEpochMs: Long = System.currentTimeMillis()
): String {
    val zone = ZoneId.systemDefault()
    val dueTime = Instant.ofEpochMilli(deadlineEpochMs)
        .atZone(zone)
        .toLocalTime()
        .format(timeFormatter)

    if (startTimeEpochMs != null) {
        val startTime = Instant.ofEpochMilli(startTimeEpochMs)
            .atZone(zone)
            .toLocalTime()
            .format(timeFormatter)
        val untilStartMs = startTimeEpochMs - nowEpochMs
        if (untilStartMs > 0) {
            val sSec = untilStartMs / 1000L
            val sh = sSec / 3600L
            val sm = (sSec % 3600L) / 60L
            val label = if (sh > 0) "Starts in ${sh}h ${sm}m" else "Starts in ${sm}m"
            return "$startTime–$dueTime · $label"
        }
        val absSec = abs(remainingMs) / 1000L
        val hours = absSec / 3600L
        val mins = (absSec % 3600L) / 60L
        return if (remainingMs >= 0) {
            val left = if (hours > 0) "${hours}h ${mins}m left" else "${mins}m left"
            "$startTime–$dueTime · $left"
        } else {
            val past = if (hours > 0) "${hours}h ${mins}m past end" else "${mins}m past end"
            "$startTime–$dueTime · $past"
        }
    }

    val absSec = abs(remainingMs) / 1000L
    val hours = absSec / 3600L
    val mins = (absSec % 3600L) / 60L
    val secs = absSec % 60L

    return if (remainingMs >= 0) {
        val left = when {
            hours > 0 -> "${hours}h ${mins}m left"
            mins > 0 -> "${mins}m ${secs}s left"
            else -> "${secs}s left"
        }
        "Due $dueTime · $left"
    } else {
        val past = when {
            hours > 0 -> "${hours}h ${mins}m past target"
            mins > 0 -> "${mins}m past target"
            else -> "Right now"
        }
        "Target was $dueTime · $past"
    }
}
