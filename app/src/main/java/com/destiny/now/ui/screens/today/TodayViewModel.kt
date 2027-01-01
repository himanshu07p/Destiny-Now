package com.destiny.now.ui.screens.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.destiny.now.ai.AiAgentCoordinator
import com.destiny.now.alarm.DeadlineAlarmScheduler
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.local.model.EnergyLevel
import com.destiny.now.data.local.model.Priority
import com.destiny.now.data.local.model.TaskWithSubTasks
import com.destiny.now.data.prefs.AppPreferences
import com.destiny.now.data.prefs.SortBias
import com.destiny.now.domain.SmartSorter
import com.destiny.now.domain.TaskSnapshot
import com.destiny.now.ui.components.AiChatMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

enum class TaskFilter(val label: String) {
    ALL("All"),
    HIGH("High"),
    ROLLED_OVER("Still here"),
    QUICK("Quick ≤15m"),
    ENERGY_LOW("⚡ Low"),
    ENERGY_MED("⚡ Med"),
    ENERGY_HIGH("⚡ High")
}

data class TodayUiState(
    val activeTasks: List<TaskWithSubTasks> = emptyList(),
    val filteredTasks: List<TaskWithSubTasks> = emptyList(),
    val completedTasks: List<TaskWithSubTasks> = emptyList(),
    val selectedFilter: TaskFilter = TaskFilter.ALL,
    val sortBias: SortBias = SortBias.BALANCED,
    val doneTodayCount: Int = 0,
    val totalTodayCount: Int = 0,
    val nowEpochMs: Long = System.currentTimeMillis(),
    val aiLoading: Boolean = false,
    val aiMessages: List<AiChatMessage> = emptyList(),
    val undoSnapshot: TaskSnapshot? = null,
    val undoCompleteTaskId: String? = null,
    val snackbarMessage: String? = null
)

class TodayViewModel(
    private val taskDao: TaskDao,
    private val alarmScheduler: DeadlineAlarmScheduler,
    private val aiCoordinator: AiAgentCoordinator,
    private val appPreferences: AppPreferences
) : ViewModel() {

    // Battery-friendly adaptive ticker: 1s only when a deadline is <1h away, 5s otherwise, 30s when empty.
    private val tickerFlow = flow {
        while (true) {
            val now = System.currentTimeMillis()
            emit(now)
            val soonest = runCatching {
                taskDao.getAllPendingTasks().minOfOrNull { it.deadlineEpochMs }
            }.getOrNull()
            val delayMs = when {
                soonest == null -> 30_000L
                soonest - now <= 3_600_000L -> 1_000L
                else -> 5_000L
            }
            delay(delayMs)
        }
    }

    private data class OverlayState(
        val aiLoading: Boolean = false,
        val aiMessages: List<AiChatMessage> = emptyList(),
        val undoSnapshot: TaskSnapshot? = null,
        val undoCompleteTaskId: String? = null,
        val snackbarMessage: String? = null
    )

    private val overlay = MutableStateFlow(OverlayState())
    private val selectedFilter = MutableStateFlow(TaskFilter.ALL)

    val uiState: StateFlow<TodayUiState> = combine(
        taskDao.observePendingTasks(),
        taskDao.observeCompletedTasks(),
        tickerFlow,
        combine(overlay, selectedFilter, appPreferences.settingsFlow) { ov, filter, settings ->
            Triple(ov, filter, settings)
        }
    ) { pending, completed, now, (ov, filter, settings) ->
        val sorted = SmartSorter.sort(pending, now, settings.sortBias)
        val filtered = when (filter) {
            TaskFilter.ALL -> sorted
            TaskFilter.HIGH -> sorted.filter { it.task.priority == Priority.HIGH }
            TaskFilter.ROLLED_OVER -> sorted.filter { it.task.carriedOverCount > 0 }
            TaskFilter.QUICK -> sorted.filter { (it.task.estimatedMinutes ?: 999) <= 15 }
            TaskFilter.ENERGY_LOW -> sorted.filter { it.task.energyLevel == EnergyLevel.LOW }
            TaskFilter.ENERGY_MED -> sorted.filter { it.task.energyLevel == EnergyLevel.MEDIUM }
            TaskFilter.ENERGY_HIGH -> sorted.filter { it.task.energyLevel == EnergyLevel.HIGH }
        }
        val today = LocalDate.now()
        val doneToday = completed.count { item ->
            val ms = item.task.completedAtEpochMs ?: return@count false
            Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate() == today
        }
        TodayUiState(
            activeTasks = sorted,
            filteredTasks = filtered,
            completedTasks = completed,
            selectedFilter = filter,
            sortBias = settings.sortBias,
            doneTodayCount = doneToday,
            totalTodayCount = doneToday + pending.size,
            nowEpochMs = now,
            aiLoading = ov.aiLoading,
            aiMessages = ov.aiMessages,
            undoSnapshot = ov.undoSnapshot,
            undoCompleteTaskId = ov.undoCompleteTaskId,
            snackbarMessage = ov.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TodayUiState()
    )

    fun selectFilter(filter: TaskFilter) {
        selectedFilter.value = filter
    }

    fun createTask(
        title: String,
        notes: String?,
        deadlineEpochMs: Long,
        priority: Priority,
        estimatedMinutes: Int?,
        recurrenceRule: com.destiny.now.data.local.model.RecurrenceRule = com.destiny.now.data.local.model.RecurrenceRule.NONE,
        startTimeEpochMs: Long? = null,
        energyLevel: EnergyLevel = EnergyLevel.MEDIUM,
        preDeadlineMinutes: Int? = null,
        customReminderEpochMs: Long? = null
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val settings = appPreferences.getSettings()
            val localDate = Instant.ofEpochMilli(deadlineEpochMs)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()
            val task = TaskEntity(
                title = title,
                notes = notes,
                scheduledDate = localDate,
                scheduledAtEpochMs = now,
                startTimeEpochMs = startTimeEpochMs,
                deadlineEpochMs = deadlineEpochMs,
                customReminderEpochMs = customReminderEpochMs,
                preDeadlineMinutes = preDeadlineMinutes,
                estimatedMinutes = estimatedMinutes,
                priority = priority,
                energyLevel = energyLevel,
                recurrenceRule = recurrenceRule
            )
            taskDao.upsertTask(task)
            alarmScheduler.scheduleForTask(
                task = task,
                defaultPreDeadlineMin = settings.defaultPreDeadlineMinutes,
                startTimeEnabled = settings.startTimeRemindersEnabled
            )
        }
    }

    fun markCompleted(taskId: String) {
        viewModelScope.launch {
            val title = taskDao.getTaskById(taskId)?.title ?: "Task"
            val spawned = com.destiny.now.domain.RecurrenceHelper.completeAndScheduleNext(
                taskId = taskId,
                taskDao = taskDao,
                alarmScheduler = alarmScheduler
            )
            overlay.value = overlay.value.copy(
                undoSnapshot = null,
                undoCompleteTaskId = if (spawned == null) taskId else null,
                snackbarMessage = if (spawned != null) "Completed '$title' · Next scheduled" else "Completed '$title'"
            )
        }
    }

    fun restoreCompleted(taskId: String) {
        viewModelScope.launch {
            taskDao.markPending(taskId, System.currentTimeMillis())
            taskDao.getTaskById(taskId)?.let { alarmScheduler.scheduleForTask(it) }
        }
    }

    fun deleteCompletedTask(taskId: String) {
        viewModelScope.launch {
            taskDao.deleteTaskById(taskId)
            alarmScheduler.cancel(taskId)
        }
    }

    fun deferToTomorrow(task: TaskEntity) {
        viewModelScope.launch {
            val tomorrow = LocalDate.now().plusDays(1).toString()
            val updated = task.copy(
                scheduledDate = tomorrow,
                deadlineEpochMs = task.deadlineEpochMs + 86_400_000L,
                snoozeUntilEpochMs = null,
                autoSnoozeCount = 0,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            taskDao.upsertTask(updated)
            alarmScheduler.scheduleForTask(updated)
            overlay.value = overlay.value.copy(
                undoSnapshot = null,
                undoCompleteTaskId = null,
                snackbarMessage = "Deferred '${task.title}' to tomorrow"
            )
        }
    }

    fun runAiCommand(prompt: String) {
        viewModelScope.launch {
            val userMsg = AiChatMessage(
                id = UUID.randomUUID().toString(),
                fromUser = true,
                text = prompt
            )
            overlay.value = overlay.value.copy(
                aiLoading = true,
                aiMessages = overlay.value.aiMessages + userMsg
            )
            val outcome = aiCoordinator.runCommand(prompt)
            val botMsg = AiChatMessage(
                id = UUID.randomUUID().toString(),
                fromUser = false,
                text = outcome.message,
                actionSummaries = outcome.actionSummaries,
                isError = outcome.isError
            )
            overlay.value = overlay.value.copy(
                aiLoading = false,
                aiMessages = overlay.value.aiMessages + botMsg,
                undoSnapshot = outcome.undoSnapshot,
                undoCompleteTaskId = null,
                snackbarMessage = if (outcome.undoSnapshot != null) outcome.message else null
            )
        }
    }

    fun performUndo() {
        val snap = overlay.value.undoSnapshot
        val completedId = overlay.value.undoCompleteTaskId
        viewModelScope.launch {
            when {
                snap != null -> {
                    aiCoordinator.undoSnapshot(snap)
                    overlay.value = overlay.value.copy(
                        undoSnapshot = null,
                        snackbarMessage = "Restored previous tasks"
                    )
                }
                completedId != null -> {
                    taskDao.markPending(completedId, System.currentTimeMillis())
                    taskDao.getTaskById(completedId)?.let { alarmScheduler.scheduleForTask(it) }
                    overlay.value = overlay.value.copy(
                        undoCompleteTaskId = null,
                        snackbarMessage = null
                    )
                }
            }
        }
    }

    fun clearSnackbar() {
        overlay.value = overlay.value.copy(
            snackbarMessage = null,
            undoSnapshot = null,
            undoCompleteTaskId = null
        )
    }

    suspend fun synthesizeSpeech(text: String): ByteArray? =
        aiCoordinator.synthesizeSpeech(text)
}
