package com.destiny.now.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.local.model.TaskStatus

class DeadlineAlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    fun scheduleForTask(task: TaskEntity, defaultPreDeadlineMin: Int = 0, startTimeEnabled: Boolean = true) {
        if (task.status != TaskStatus.PENDING) {
            cancel(task.id)
            return
        }
        val now = System.currentTimeMillis()

        // 1. Main deadline / snooze alarm
        val triggerAt = task.snoozeUntilEpochMs ?: task.deadlineEpochMs
        if (triggerAt > now - 60_000L || task.snoozeUntilEpochMs != null) {
            scheduleAt(task.id, triggerAt.coerceAtLeast(now + 2_000L), NotificationHelper.REMINDER_DEADLINE)
        }

        // 2. Pre-deadline reminder
        val preMin = task.preDeadlineMinutes ?: defaultPreDeadlineMin
        val preTrigger = task.deadlineEpochMs - preMin * 60_000L
        if (preMin > 0 && preTrigger > now) {
            scheduleAt(task.id, preTrigger, NotificationHelper.REMINDER_PRE_DEADLINE)
        } else {
            cancelType(task.id, NotificationHelper.REMINDER_PRE_DEADLINE)
        }

        // 3. Start-time reminder
        val startAt = task.startTimeEpochMs
        if (startTimeEnabled && startAt != null && startAt > now) {
            scheduleAt(task.id, startAt, NotificationHelper.REMINDER_START_TIME)
        } else {
            cancelType(task.id, NotificationHelper.REMINDER_START_TIME)
        }

        // 4. Custom per-task reminder
        val customAt = task.customReminderEpochMs
        if (customAt != null && customAt > now) {
            scheduleAt(task.id, customAt, NotificationHelper.REMINDER_CUSTOM)
        } else {
            cancelType(task.id, NotificationHelper.REMINDER_CUSTOM)
        }
    }

    fun scheduleAt(
        taskId: String,
        triggerAtEpochMs: Long,
        type: String = NotificationHelper.REMINDER_DEADLINE
    ) {
        val intent = Intent(context, DeadlineAlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
            putExtra(NotificationHelper.EXTRA_REMINDER_TYPE, type)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NotificationHelper.notificationIdFor(taskId, type),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtEpochMs,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtEpochMs,
                    pendingIntent
                )
            }
            Log.d(TAG, "Scheduled $type alarm task=$taskId at=$triggerAtEpochMs exact=${canScheduleExactAlarms()}")
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm denied for task=$taskId type=$type, falling back", e)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtEpochMs,
                pendingIntent
            )
        }
    }

    private fun cancelType(taskId: String, type: String) {
        val intent = Intent(context, DeadlineAlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
            putExtra(NotificationHelper.EXTRA_REMINDER_TYPE, type)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NotificationHelper.notificationIdFor(taskId, type),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun cancel(taskId: String) {
        listOf(
            NotificationHelper.REMINDER_DEADLINE,
            NotificationHelper.REMINDER_PRE_DEADLINE,
            NotificationHelper.REMINDER_START_TIME,
            NotificationHelper.REMINDER_CUSTOM
        ).forEach { cancelType(taskId, it) }
        NotificationHelper.cancelNotification(context, taskId)
    }

    fun syncAll(
        pendingTasks: List<TaskEntity>,
        defaultPreDeadlineMin: Int = 0,
        startTimeEnabled: Boolean = true
    ) {
        pendingTasks.forEach { scheduleForTask(it, defaultPreDeadlineMin, startTimeEnabled) }
    }

    companion object {
        private const val TAG = "DestinyNow"
    }
}
