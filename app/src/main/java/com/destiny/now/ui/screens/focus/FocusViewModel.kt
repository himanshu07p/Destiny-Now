package com.destiny.now.ui.screens.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.destiny.now.alarm.DeadlineAlarmScheduler
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.local.entity.SubTaskEntity
import com.destiny.now.data.local.model.TaskWithSubTasks
import com.destiny.now.data.prefs.AppPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusUiState(
    val item: TaskWithSubTasks? = null,
    val nowEpochMs: Long = System.currentTimeMillis(),
    val timerRunning: Boolean = true,
    val sessionRemainingSec: Int = 25 * 60,
    val sessionTotalSec: Int = 25 * 60
)

class FocusViewModel(
    private val taskId: String,
    private val taskDao: TaskDao,
    private val alarmScheduler: DeadlineAlarmScheduler,
    private val appPreferences: AppPreferences
) : ViewModel() {

    private val runningFlow = MutableStateFlow(true)
    private val elapsedFlow = MutableStateFlow(0)

    private val tickFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000L)
            if (runningFlow.value) {
                elapsedFlow.value = elapsedFlow.value + 1
            }
        }
    }

    val uiState: StateFlow<FocusUiState> = combine(
        taskDao.observeTaskWithSubTasks(taskId),
        tickFlow,
        runningFlow,
        combine(elapsedFlow, appPreferences.settingsFlow) { elapsed, settings -> elapsed to settings }
    ) { item, now, running, (elapsed, settings) ->
        val totalSec = ((item?.task?.estimatedMinutes ?: settings.defaultFocusMinutes).coerceAtLeast(1)) * 60
        FocusUiState(
            item = item,
            nowEpochMs = now,
            timerRunning = running,
            sessionTotalSec = totalSec,
            sessionRemainingSec = (totalSec - elapsed).coerceAtLeast(0)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FocusUiState()
    )

    fun toggleTimer() {
        runningFlow.value = !runningFlow.value
    }

    fun resetTimer() {
        elapsedFlow.value = 0
        runningFlow.value = false
    }

    fun extendFiveMinutes() {
        elapsedFlow.value = (elapsedFlow.value - 300).coerceAtLeast(0)
        runningFlow.value = true
    }

    fun addSubTask(title: String) {
        val cleaned = title.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            val currentCount = uiState.value.item?.subTasks?.size ?: 0
            taskDao.upsertSubTasks(
                listOf(
                    SubTaskEntity(
                        taskId = taskId,
                        title = cleaned,
                        sortOrder = currentCount
                    )
                )
            )
        }
    }

    fun toggleSubTask(subTaskId: String, isDone: Boolean) {
        viewModelScope.launch {
            taskDao.setSubTaskDone(subTaskId, isDone)
        }
    }

    fun markTaskDone(onDone: () -> Unit) {
        viewModelScope.launch {
            com.destiny.now.domain.RecurrenceHelper.completeAndScheduleNext(
                taskId = taskId,
                taskDao = taskDao,
                alarmScheduler = alarmScheduler
            )
            onDone()
        }
    }

    fun updateTask(
        title: String,
        notes: String?,
        deadlineEpochMs: Long,
        priority: com.destiny.now.data.local.model.Priority,
        estimatedMinutes: Int?,
        recurrenceRule: com.destiny.now.data.local.model.RecurrenceRule = com.destiny.now.data.local.model.RecurrenceRule.NONE,
        startTimeEpochMs: Long? = null,
        preDeadlineMinutes: Int? = null,
        customReminderEpochMs: Long? = null
    ) {
        val current = uiState.value.item?.task ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val settings = appPreferences.getSettings()
            val localDate = java.time.Instant.ofEpochMilli(deadlineEpochMs)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
                .toString()
            val updated = current.copy(
                title = title,
                notes = notes,
                scheduledDate = localDate,
                startTimeEpochMs = startTimeEpochMs,
                deadlineEpochMs = deadlineEpochMs,
                customReminderEpochMs = customReminderEpochMs,
                preDeadlineMinutes = preDeadlineMinutes,
                priority = priority,
                estimatedMinutes = estimatedMinutes,
                recurrenceRule = recurrenceRule,
                snoozeUntilEpochMs = null,
                updatedAtEpochMs = now
            )
            taskDao.upsertTask(updated)
            alarmScheduler.scheduleForTask(
                task = updated,
                defaultPreDeadlineMin = settings.defaultPreDeadlineMinutes,
                startTimeEnabled = settings.startTimeRemindersEnabled
            )
        }
    }

    fun deleteTask(onDeleted: () -> Unit) {
        viewModelScope.launch {
            taskDao.deleteTaskById(taskId)
            alarmScheduler.cancel(taskId)
            onDeleted()
        }
    }
}
