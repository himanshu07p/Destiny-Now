package com.destiny.now.domain

import com.destiny.now.alarm.DeadlineAlarmScheduler
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.local.model.RecurrenceRule
import java.time.Instant
import java.time.ZoneId

/**
 * Shared completion helper: marks task completed, cancels its alarm, and if recurring
 * (DAILY / WEEKLY), automatically spawns the next occurrence at the exact same reminder time.
 */
object RecurrenceHelper {
    suspend fun completeAndScheduleNext(
        taskId: String,
        taskDao: TaskDao,
        alarmScheduler: DeadlineAlarmScheduler,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TaskEntity? {
        val task = taskDao.getTaskById(taskId)
        taskDao.markCompleted(taskId, nowEpochMs)
        alarmScheduler.cancel(taskId)

        if (task == null || task.recurrenceRule == RecurrenceRule.NONE) return null

        val daysToAdd = when (task.recurrenceRule) {
            RecurrenceRule.DAILY -> 1L
            RecurrenceRule.WEEKLY -> 7L
            RecurrenceRule.NONE -> return null
        }

        val zone = ZoneId.systemDefault()
        val prevDeadline = Instant.ofEpochMilli(task.deadlineEpochMs).atZone(zone)
        var nextDeadline = prevDeadline.plusDays(daysToAdd)
        while (nextDeadline.toInstant().toEpochMilli() <= nowEpochMs) {
            nextDeadline = nextDeadline.plusDays(daysToAdd)
        }
        val nextTask = TaskEntity(
            title = task.title,
            notes = task.notes,
            scheduledDate = nextDeadline.toLocalDate().toString(),
            scheduledAtEpochMs = nowEpochMs,
            deadlineEpochMs = nextDeadline.toInstant().toEpochMilli(),
            estimatedMinutes = task.estimatedMinutes,
            priority = task.priority,
            recurrenceRule = task.recurrenceRule
        )
        taskDao.upsertTask(nextTask)
        alarmScheduler.scheduleForTask(nextTask)
        return nextTask
    }
}
