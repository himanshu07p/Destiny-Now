package com.destiny.now.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.local.model.Priority
import com.destiny.now.data.local.model.RecurrenceRule
import com.destiny.now.ui.theme.bouncyPress
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    initialTask: TaskEntity? = null,
    initialDraftTitle: String? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, notes: String?, deadlineEpochMs: Long, priority: Priority, estimatedMinutes: Int?, recurrenceRule: RecurrenceRule, startTimeEpochMs: Long?, preDeadlineMinutes: Int?, customReminderEpochMs: Long?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialTask, initialDraftTitle) {
        mutableStateOf(initialTask?.title ?: initialDraftTitle.orEmpty())
    }
    var notes by remember(initialTask) { mutableStateOf(initialTask?.notes.orEmpty()) }
    var priority by remember(initialTask) { mutableStateOf(initialTask?.priority ?: Priority.MEDIUM) }
    var recurrence by remember(initialTask) { mutableStateOf(initialTask?.recurrenceRule ?: RecurrenceRule.NONE) }
    var deadlineEpochMs by remember(initialTask) {
        mutableLongStateOf(initialTask?.deadlineEpochMs ?: (System.currentTimeMillis() + 3_600_000L))
    }
    var useTimeBlock by remember(initialTask) {
        mutableStateOf(initialTask?.startTimeEpochMs != null)
    }
    var startTimeEpochMs by remember(initialTask) {
        mutableLongStateOf(
            initialTask?.startTimeEpochMs ?: (deadlineEpochMs - 3_600_000L).coerceAtLeast(System.currentTimeMillis())
        )
    }
    var estimatedMinutesText by remember(initialTask) {
        mutableStateOf(initialTask?.estimatedMinutes?.toString() ?: "25")
    }
    var preDeadlineMinutes by remember(initialTask) {
        mutableStateOf(initialTask?.preDeadlineMinutes)
    }
    var useCustomReminder by remember(initialTask) {
        mutableStateOf(initialTask?.customReminderEpochMs != null)
    }
    var customReminderEpochMs by remember(initialTask) {
        mutableLongStateOf(
            initialTask?.customReminderEpochMs ?: (deadlineEpochMs - 900_000L).coerceAtLeast(System.currentTimeMillis() + 60_000L)
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showCustomReminderTimePicker by remember { mutableStateOf(false) }

    val zone = remember { ZoneId.systemDefault() }
    val currentZoned = remember(deadlineEpochMs) {
        Instant.ofEpochMilli(deadlineEpochMs).atZone(zone)
    }
    val startZoned = remember(startTimeEpochMs) {
        Instant.ofEpochMilli(startTimeEpochMs).atZone(zone)
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val quickPresets = listOf(15 to "15m", 60 to "1h", 180 to "3h", 1440 to "Tomorrow")

    val saveInteraction = remember { MutableInteractionSource() }
    val dateInteraction = remember { MutableInteractionSource() }
    val timeInteraction = remember { MutableInteractionSource() }
    val fieldShape = RoundedCornerShape(18.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialTask == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What needs doing?") },
                singleLine = true,
                shape = fieldShape,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 2,
                shape = fieldShape,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Priority", style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                Priority.entries.forEachIndexed { index, p ->
                    SegmentedButton(
                        selected = priority == p,
                        onClick = { priority = p },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = Priority.entries.size),
                        label = { Text(p.label) }
                    )
                }
            }

            Text("Repeat", style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                RecurrenceRule.entries.forEachIndexed { index, rule ->
                    SegmentedButton(
                        selected = recurrence == rule,
                        onClick = { recurrence = rule },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = RecurrenceRule.entries.size),
                        label = { Text(rule.label) }
                    )
                }
            }

            Text(if (useTimeBlock) "Time Block" else "Deadline", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Set start & end time",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Switch(
                    checked = useTimeBlock,
                    onCheckedChange = { enabled ->
                        useTimeBlock = enabled
                        if (enabled && startTimeEpochMs >= deadlineEpochMs) {
                            startTimeEpochMs = deadlineEpochMs - 3_600_000L
                        }
                    }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = { showDatePicker = true },
                    interactionSource = dateInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .bouncyPress(dateInteraction)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(currentZoned.format(dateFmt), style = MaterialTheme.typography.labelMedium)
                }
                if (useTimeBlock) {
                    val startInteraction = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = { showStartTimePicker = true },
                        interactionSource = startInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .bouncyPress(startInteraction)
                    ) {
                        Text("Start ${startZoned.format(timeFmt)}", style = MaterialTheme.typography.labelMedium)
                    }
                }
                FilledTonalButton(
                    onClick = { showTimePicker = true },
                    interactionSource = timeInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .bouncyPress(timeInteraction)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        if (useTimeBlock) "End ${currentZoned.format(timeFmt)}" else currentZoned.format(timeFmt),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                quickPresets.forEach { (mins, label) ->
                    AssistChip(
                        onClick = { deadlineEpochMs = System.currentTimeMillis() + mins.toLong() * 60_000L },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = estimatedMinutesText,
                onValueChange = { input -> estimatedMinutesText = input.filter { it.isDigit() } },
                label = { Text("Focus estimate (minutes)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = fieldShape,
                modifier = Modifier.fillMaxWidth()
            )

            // Pre-deadline reminder chips
            Text(
                text = "Pre-deadline reminder",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(null to "Default", 0 to "Off", 10 to "10m", 30 to "30m", 60 to "1h").forEach { (mins, label) ->
                    AssistChip(
                        onClick = { preDeadlineMinutes = mins },
                        label = { Text(label) },
                        shape = RoundedCornerShape(12.dp),
                        border = if (preDeadlineMinutes == mins) {
                            androidx.compose.material3.AssistChipDefaults.assistChipBorder(
                                enabled = true,
                                borderColor = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            androidx.compose.material3.AssistChipDefaults.assistChipBorder(enabled = true)
                        }
                    )
                }
            }

            // Custom reminder toggle + time picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Custom reminder time",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = useCustomReminder,
                    onCheckedChange = { useCustomReminder = it }
                )
            }
            if (useCustomReminder) {
                val customZoned = Instant.ofEpochMilli(customReminderEpochMs).atZone(zone)
                FilledTonalButton(
                    onClick = { showCustomReminderTimePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Remind at ${customZoned.format(dateFmt)} ${customZoned.format(timeFmt)}")
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            title.trim(),
                            notes.trim().takeIf { it.isNotEmpty() },
                            deadlineEpochMs,
                            priority,
                            estimatedMinutesText.toIntOrNull()?.takeIf { it > 0 },
                            recurrence,
                            if (useTimeBlock) startTimeEpochMs.coerceAtMost(deadlineEpochMs - 60_000L) else null,
                            preDeadlineMinutes,
                            if (useCustomReminder) customReminderEpochMs else null
                        )
                        onDismiss()
                    }
                },
                enabled = title.isNotBlank(),
                interactionSource = saveInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .bouncyPress(saveInteraction)
            ) {
                Text(
                    if (initialTask == null) "Add Task" else "Save Changes",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = currentZoned.toLocalDate()
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            deadlineEpochMs = LocalDateTime.of(pickedDate, currentZoned.toLocalTime())
                                .atZone(zone)
                                .toInstant()
                                .toEpochMilli()
                            startTimeEpochMs = LocalDateTime.of(pickedDate, startZoned.toLocalTime())
                                .atZone(zone)
                                .toInstant()
                                .toEpochMilli()
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showStartTimePicker) {
        val startPickerState = rememberTimePickerState(
            initialHour = startZoned.hour,
            initialMinute = startZoned.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showStartTimePicker = false },
            title = { Text("Pick start time") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = startPickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedTime = LocalTime.of(startPickerState.hour, startPickerState.minute)
                        val pickedMs = LocalDateTime.of(currentZoned.toLocalDate(), pickedTime)
                            .atZone(zone)
                            .toInstant()
                            .toEpochMilli()
                        startTimeEpochMs = pickedMs
                        if (deadlineEpochMs <= pickedMs) {
                            deadlineEpochMs = pickedMs + 3_600_000L
                        }
                        showStartTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = currentZoned.hour,
            initialMinute = currentZoned.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pick deadline time") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                        deadlineEpochMs = LocalDateTime.of(currentZoned.toLocalDate(), pickedTime)
                            .atZone(zone)
                            .toInstant()
                            .toEpochMilli()
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showCustomReminderTimePicker) {
        val customZoned = remember(customReminderEpochMs) {
            Instant.ofEpochMilli(customReminderEpochMs).atZone(zone)
        }
        val customPickerState = rememberTimePickerState(
            initialHour = customZoned.hour,
            initialMinute = customZoned.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showCustomReminderTimePicker = false },
            title = { Text("Pick custom reminder time") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = customPickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedTime = LocalTime.of(customPickerState.hour, customPickerState.minute)
                        customReminderEpochMs = LocalDateTime.of(currentZoned.toLocalDate(), pickedTime)
                            .atZone(zone)
                            .toInstant()
                            .toEpochMilli()
                        showCustomReminderTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomReminderTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}
