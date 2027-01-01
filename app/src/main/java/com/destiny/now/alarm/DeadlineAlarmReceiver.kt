package com.destiny.now.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.local.model.TaskStatus
import com.destiny.now.data.prefs.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class DeadlineAlarmReceiver : BroadcastReceiver(), KoinComponent {
    private val taskDao: TaskDao by inject()
    private val appPreferences: AppPreferences by inject()
    private val scheduler: DeadlineAlarmScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(NotificationHelper.EXTRA_TASK_ID) ?: return
        val reminderType = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_TYPE)
            ?: NotificationHelper.REMINDER_DEADLINE
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = taskDao.getTaskById(taskId)
                if (task == null || task.status != TaskStatus.PENDING) {
                    NotificationHelper.cancelNotification(context, taskId)
                    return@launch
                }
                val settings = appPreferences.getSettings()
                if (reminderType != NotificationHelper.REMINDER_DEADLINE) {
                    val preMin = task.preDeadlineMinutes ?: settings.defaultPreDeadlineMinutes
                    NotificationHelper.showReminderNotification(
                        context = context,
                        task = task,
                        type = reminderType,
                        preDeadlineMin = preMin
                    )
                    Log.d("DestinyNow", "Fired $reminderType reminder task=$taskId")
                    return@launch
                }

                val nextNudgeCount = task.autoSnoozeCount + 1
                val nextTrigger = System.currentTimeMillis() + settings.autoSnoozeMinutes * 60_000L

                taskDao.updateSnoozeState(
                    id = taskId,
                    snoozeUntil = if (settings.adhdMode) nextTrigger else null,
                    autoSnoozeCount = nextNudgeCount,
                    now = System.currentTimeMillis()
                )
                NotificationHelper.showPersistentDeadlineNotification(
                    context = context,
                    task = task,
                    autoSnoozeMin = settings.autoSnoozeMinutes,
                    nudgeCount = nextNudgeCount,
                    userName = settings.userName
                )
                // Auto-snooze anti-swipe loop runs only in ADHD Mode.
                if (settings.adhdMode) {
                    scheduler.scheduleAt(taskId, nextTrigger, NotificationHelper.REMINDER_DEADLINE)
                }
                Log.d("DestinyNow", "Fired deadline alarm task=$taskId nudge=$nextNudgeCount nextInMin=${settings.autoSnoozeMinutes}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
