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

    fun scheduleForTask(task: TaskEntity) {
        if (task.status != TaskStatus.PENDING) {
            cancel(task.id)
            return
        }
        val triggerAt = task.snoozeUntilEpochMs ?: task.deadlineEpochMs
        val now = System.currentTimeMillis()
        if (triggerAt <= now - 60_000L && task.snoozeUntilEpochMs == null) {
            // Avoid firing stale historical deadlines immediately on bulk import.
            return
        }
        scheduleAt(task.id, triggerAt.coerceAtLeast(now + 2_000L))
    }

    fun scheduleAt(taskId: String, triggerAtEpochMs: Long) {
        val intent = Intent(context, DeadlineAlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NotificationHelper.notificationIdFor(taskId),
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
            Log.d(TAG, "Scheduled alarm task=$taskId at=$triggerAtEpochMs exact=${canScheduleExactAlarms()}")
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm denied for task=$taskId, falling back", e)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtEpochMs,
                pendingIntent
            )
        }
    }

    fun cancel(taskId: String) {
        val intent = Intent(context, DeadlineAlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NotificationHelper.notificationIdFor(taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        NotificationHelper.cancelNotification(context, taskId)
    }

    fun syncAll(pendingTasks: List<TaskEntity>) {
        pendingTasks.forEach { scheduleForTask(it) }
    }

    companion object {
        private const val TAG = "DestinyNow"
    }
}
