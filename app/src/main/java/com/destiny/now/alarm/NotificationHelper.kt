package com.destiny.now.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.destiny.now.MainActivity
import com.destiny.now.R
import com.destiny.now.data.local.entity.TaskEntity

object NotificationHelper {
    const val CHANNEL_DEADLINES = "destiny_deadlines"
    const val CHANNEL_PRE_DEADLINE = "destiny_pre_deadline"
    const val CHANNEL_START_TIME = "destiny_start_time"
    const val CHANNEL_CUSTOM = "destiny_custom_reminders"

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_REMINDER_TYPE = "extra_reminder_type"

    const val REMINDER_DEADLINE = "deadline"
    const val REMINDER_PRE_DEADLINE = "pre_deadline"
    const val REMINDER_START_TIME = "start_time"
    const val REMINDER_CUSTOM = "custom"

    const val ACTION_MARK_DONE = "com.destiny.now.ACTION_MARK_DONE"
    const val ACTION_SNOOZE_15M = "com.destiny.now.ACTION_SNOOZE_15M"

    private const val TAG = "DestinyNow"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(
                CHANNEL_DEADLINES,
                context.getString(R.string.notif_channel_deadlines),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_deadlines_desc)
                enableVibration(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            },
            NotificationChannel(
                CHANNEL_PRE_DEADLINE,
                context.getString(R.string.notif_channel_pre_deadline),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_pre_deadline_desc)
                enableVibration(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            },
            NotificationChannel(
                CHANNEL_START_TIME,
                context.getString(R.string.notif_channel_start_time),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_start_time_desc)
                enableVibration(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            },
            NotificationChannel(
                CHANNEL_CUSTOM,
                context.getString(R.string.notif_channel_custom),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_custom_desc)
                enableVibration(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun notificationIdFor(taskId: String, type: String = REMINDER_DEADLINE): Int {
        val offset = when (type) {
            REMINDER_PRE_DEADLINE -> 100_000
            REMINDER_START_TIME -> 200_000
            REMINDER_CUSTOM -> 300_000
            else -> 0
        }
        return ((taskId.hashCode() and 0x00FFFFFF) + offset) and 0x7FFFFFFF
    }

    private fun canPost(context: Context): Boolean {
        val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!enabled) {
            Log.w(TAG, "Notifications are disabled by system settings.")
        }
        return enabled
    }

    private fun post(context: Context, notifId: Int, notification: android.app.Notification) {
        if (!canPost(context)) return
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(notifId, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS denied for notifId=$notifId", e)
        }
    }

    private fun openPendingIntent(context: Context, notifId: Int, taskId: String): PendingIntent {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun donePendingIntent(context: Context, notifId: Int, taskId: String): PendingIntent {
        val doneIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = ACTION_MARK_DONE
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            notifId + 1,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun snoozePendingIntent(context: Context, notifId: Int, taskId: String): PendingIntent {
        val snoozeIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_15M
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            notifId + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showPersistentDeadlineNotification(
        context: Context,
        task: TaskEntity,
        autoSnoozeMin: Int,
        nudgeCount: Int,
        userName: String = ""
    ) {
        ensureChannels(context)
        val notifId = notificationIdFor(task.id, REMINDER_DEADLINE)
        val details = buildString {
            append("${task.priority.label} priority")
            if (nudgeCount > 1) append(" · Gentle nudge #$nudgeCount")
            append(" · Re-nudges every ${autoSnoozeMin}m until Done or Snooze")
        }
        val cleanName = userName.trim()
        val titleText = if (cleanName.isNotEmpty()) {
            "Hey $cleanName, time to finish this task"
        } else {
            task.title
        }
        val bodyText = if (cleanName.isNotEmpty()) "${task.title} · $details" else details

        val notification = NotificationCompat.Builder(context, CHANNEL_DEADLINES)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(titleText)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(false)
            .setContentIntent(openPendingIntent(context, notifId, task.id))
            .addAction(0, "Done", donePendingIntent(context, notifId, task.id))
            .addAction(0, "Snooze 15m", snoozePendingIntent(context, notifId, task.id))
            .build()

        post(context, notifId, notification)
    }

    fun showReminderNotification(
        context: Context,
        task: TaskEntity,
        type: String,
        preDeadlineMin: Int? = null
    ) {
        ensureChannels(context)
        val channelId = when (type) {
            REMINDER_PRE_DEADLINE -> CHANNEL_PRE_DEADLINE
            REMINDER_START_TIME -> CHANNEL_START_TIME
            REMINDER_CUSTOM -> CHANNEL_CUSTOM
            else -> CHANNEL_DEADLINES
        }
        val title = when (type) {
            REMINDER_PRE_DEADLINE -> "Upcoming: ${task.title}"
            REMINDER_START_TIME -> "Time to start: ${task.title}"
            REMINDER_CUSTOM -> "Reminder: ${task.title}"
            else -> task.title
        }
        val body = when (type) {
            REMINDER_PRE_DEADLINE -> {
                val mins = preDeadlineMin ?: 15
                "Due in ${mins}m · ${task.priority.label} priority"
            }
            REMINDER_START_TIME -> "Scheduled start time · ${task.priority.label} priority"
            REMINDER_CUSTOM -> task.notes?.takeIf { it.isNotBlank() } ?: "${task.priority.label} priority"
            else -> "${task.priority.label} priority"
        }

        val notifId = notificationIdFor(task.id, type)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent(context, notifId, task.id))
            .addAction(0, "Done", donePendingIntent(context, notifId, task.id))
            .addAction(0, "Snooze 15m", snoozePendingIntent(context, notifId, task.id))
            .build()

        post(context, notifId, notification)
    }

    fun cancelNotification(context: Context, taskId: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        listOf(
            REMINDER_DEADLINE,
            REMINDER_PRE_DEADLINE,
            REMINDER_START_TIME,
            REMINDER_CUSTOM
        ).forEach { type ->
            manager.cancel(notificationIdFor(taskId, type))
        }
    }
}
