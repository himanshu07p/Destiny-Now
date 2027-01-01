package com.destiny.now.ui.screens.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.destiny.now.data.local.model.TaskWithSubTasks
import com.destiny.now.data.prefs.MotionMode
import com.destiny.now.ui.components.AiCommandSheet
import com.destiny.now.ui.components.StreakHeatmapCard
import com.destiny.now.ui.components.TaskCard
import com.destiny.now.ui.components.TaskEditorSheet
import com.destiny.now.ui.theme.LocalHapticsEnabled
import com.destiny.now.ui.theme.LocalMotionMode
import com.destiny.now.ui.theme.bouncyPress
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TodayScreen(
    onOpenFocus: (String) -> Unit,
    onOpenSettings: () -> Unit,
    quickAddDraftTitle: String? = null,
    onConsumeQuickAdd: () -> Unit = {},
    openAiVoiceMode: Boolean = false,
    onConsumeAiVoiceMode: () -> Unit = {},
    viewModel: TodayViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val motionMode = LocalMotionMode.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current

    var showTaskSheet by remember { mutableStateOf(false) }
    var draftTaskTitle by remember { mutableStateOf<String?>(null) }
    var showAiSheet by remember { mutableStateOf(false) }
    var startAiInVoice by remember { mutableStateOf(false) }
    var completedExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(openAiVoiceMode) {
        if (openAiVoiceMode) {
            startAiInVoice = true
            showAiSheet = true
            onConsumeAiVoiceMode()
        }
    }

    LaunchedEffect(quickAddDraftTitle) {
        if (quickAddDraftTitle != null) {
            draftTaskTitle = quickAddDraftTitle.ifBlank { null }
            showTaskSheet = true
            onConsumeQuickAdd()
        }
    }

    val dailyRatio = if (state.totalTodayCount == 0) 0f else {
        state.doneTodayCount.toFloat() / state.totalTodayCount.toFloat()
    }
    val animatedDailyRatio by animateFloatAsState(
        targetValue = dailyRatio,
        animationSpec = if (motionMode == MotionMode.EXPRESSIVE) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "daily_ring"
    )

    val hasUndo = state.undoSnapshot != null || state.undoCompleteTaskId != null
    LaunchedEffect(state.snackbarMessage, hasUndo) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (hasUndo) "Undo" else null,
            duration = if (hasUndo) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && hasUndo) {
            viewModel.performUndo()
        } else {
            viewModel.clearSnackbar()
        }
    }

    val todayDate = remember { LocalDate.now() }
    val todayLabel = remember(todayDate) {
        todayDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
    }
    val zone = remember { ZoneId.systemDefault() }
    val grouped = remember(state.filteredTasks, state.nowEpochMs) {
        val carried = mutableListOf<TaskWithSubTasks>()
        val dueSoon = mutableListOf<TaskWithSubTasks>()
        val todayList = mutableListOf<TaskWithSubTasks>()
        val upcoming = mutableListOf<TaskWithSubTasks>()

        for (item in state.filteredTasks) {
            val t = item.task
            val dueDate = Instant.ofEpochMilli(t.deadlineEpochMs).atZone(zone).toLocalDate()
            val hoursLeft = (t.deadlineEpochMs - state.nowEpochMs) / 3_600_000.0
            when {
                t.carriedOverCount > 0 -> carried.add(item)
                hoursLeft <= 3.0 -> dueSoon.add(item)
                dueDate <= todayDate -> todayList.add(item)
                else -> upcoming.add(item)
            }
        }
        listOf(
            "Carried Over" to carried,
            "Due Soon" to dueSoon,
            "Today" to todayList,
            "Upcoming" to upcoming
        ).filter { it.second.isNotEmpty() }
    }

    val placementSpec = if (motionMode == MotionMode.EXPRESSIVE) {
        spring<IntOffset>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
    } else {
        spring(stiffness = Spring.StiffnessMedium)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = todayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (state.totalTodayCount > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(40.dp)
                        ) {
                            CircularWavyProgressIndicator(
                                progress = { animatedDailyRatio },
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "${state.doneTodayCount}/${state.totalTodayCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    val settingsInteraction = remember { MutableInteractionSource() }
                    FilledTonalIconButton(
                        onClick = onOpenSettings,
                        interactionSource = settingsInteraction,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .bouncyPress(settingsInteraction, pressedScale = 0.86f)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            val aiInteraction = remember { MutableInteractionSource() }
            val addInteraction = remember { MutableInteractionSource() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = { showAiSheet = true },
                    interactionSource = aiInteraction,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.bouncyPress(aiInteraction, pressedScale = 0.88f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Ask AI")
                }
                FloatingActionButton(
                    onClick = { showTaskSheet = true },
                    interactionSource = addInteraction,
                    shape = RoundedCornerShape(20.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.bouncyPress(addInteraction, pressedScale = 0.90f)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add task")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val showFilters = state.activeTasks.size >= 3 || state.selectedFilter != TaskFilter.ALL
            AnimatedVisibility(visible = showFilters) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = state.selectedFilter == filter,
                            onClick = {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.selectFilter(filter)
                            },
                            label = { Text(filter.label) }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 112.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.filteredTasks.isEmpty()) {
                    item(key = "empty_state") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WbSunny,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (state.activeTasks.isEmpty()) "Clear runway" else "No matches",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (state.activeTasks.isEmpty()) {
                                    "Tap + to schedule a task. Swipe right when done, left to defer."
                                } else {
                                    "Tap All to view all active tasks."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.activeTasks.isEmpty()) {
                                Spacer(modifier = Modifier.height(18.dp))
                                val emptyAddInteraction = remember { MutableInteractionSource() }
                                FilledTonalButton(
                                    onClick = { showTaskSheet = true },
                                    interactionSource = emptyAddInteraction,
                                    shape = CircleShape,
                                    modifier = Modifier.bouncyPress(emptyAddInteraction, pressedScale = 0.90f)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Add task")
                                }
                            }
                        }
                    }
                } else {
                    grouped.forEach { (sectionTitle, sectionItems) ->
                        item(key = "header_$sectionTitle") {
                            val headerColor = when (sectionTitle) {
                                "Carried Over" -> MaterialTheme.colorScheme.error
                                "Upcoming" -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, start = 4.dp, end = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sectionTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = headerColor
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "${sectionItems.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        items(
                            items = sectionItems,
                            key = { it.task.id },
                            contentType = { "task_card" }
                        ) { item ->
                            TaskCard(
                                item = item,
                                nowEpochMs = state.nowEpochMs,
                                onOpenFocus = { onOpenFocus(item.task.id) },
                                onToggleComplete = { viewModel.markCompleted(item.task.id) },
                                onDeferTomorrow = { viewModel.deferToTomorrow(item.task) },
                                modifier = Modifier.animateItem(placementSpec = placementSpec)
                            )
                        }
                    }
                }

                if (state.completedTasks.isNotEmpty() && state.selectedFilter == TaskFilter.ALL) {
                    item(key = "completed_header") {
                        Spacer(modifier = Modifier.height(8.dp))
                        val completedHeaderInteraction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyPress(completedHeaderInteraction, pressedScale = 0.97f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(
                                    interactionSource = completedHeaderInteraction,
                                    indication = androidx.compose.foundation.LocalIndication.current
                                ) { completedExpanded = !completedExpanded }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Completed (${state.completedTasks.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = if (completedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle completed",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (completedExpanded) {
                        items(
                            items = state.completedTasks.take(25),
                            key = { "done_${it.task.id}" }
                        ) { done ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val restoreInteraction = remember { MutableInteractionSource() }
                                    IconButton(
                                        onClick = { viewModel.restoreCompleted(done.task.id) },
                                        interactionSource = restoreInteraction,
                                        modifier = Modifier.bouncyPress(restoreInteraction, pressedScale = 0.84f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Restore task",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = done.task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = TextDecoration.LineThrough,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val delDoneInteraction = remember { MutableInteractionSource() }
                                    IconButton(
                                        onClick = { viewModel.deleteCompletedTask(done.task.id) },
                                        interactionSource = delDoneInteraction,
                                        modifier = Modifier.bouncyPress(delDoneInteraction, pressedScale = 0.84f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete completed task",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // GitHub-style 12-week contribution & streak heatmap at end of Home
                item(key = "streak_heatmap") {
                    Spacer(modifier = Modifier.height(10.dp))
                    StreakHeatmapCard(completedTasks = state.completedTasks)
                }
            }
        }
    }

    if (showTaskSheet) {
        TaskEditorSheet(
            initialDraftTitle = draftTaskTitle,
            onDismiss = {
                showTaskSheet = false
                draftTaskTitle = null
            },
            onSave = { title, notes, deadlineMs, priority, est, recurrence, startMs, preMin, customMs ->
                viewModel.createTask(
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

    if (showAiSheet) {
        AiCommandSheet(
            messages = state.aiMessages,
            isLoading = state.aiLoading,
            startInVoiceMode = startAiInVoice,
            onGeminiTts = { text -> viewModel.synthesizeSpeech(text) },
            onSubmit = { viewModel.runAiCommand(it) },
            onDismiss = {
                showAiSheet = false
                startAiInVoice = false
            }
        )
    }
}
