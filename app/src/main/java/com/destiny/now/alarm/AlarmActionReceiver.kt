package com.destiny.now.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.destiny.now.data.local.dao.TaskDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class AlarmActionReceiver : BroadcastReceiver(), KoinComponent {
    private val taskDao: TaskDao by inject()
    private val scheduler: DeadlineAlarmScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(NotificationHelper.EXTRA_TASK_ID) ?: return
        val action = intent.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                when (action) {
                    NotificationHelper.ACTION_MARK_DONE -> {
                        com.destiny.now.domain.RecurrenceHelper.completeAndScheduleNext(
                            taskId = taskId,
                            taskDao = taskDao,
                            alarmScheduler = scheduler,
                            nowEpochMs = now
                        )
                        Log.d("DestinyNow", "Notification action DONE task=$taskId")
                    }

                    NotificationHelper.ACTION_SNOOZE_15M -> {
                        val snoozeUntil = now + 15L * 60_000L
                        taskDao.updateSnoozeState(
                            id = taskId,
                            snoozeUntil = snoozeUntil,
                            autoSnoozeCount = 0,
                            now = now
                        )
                        NotificationHelper.cancelNotification(context, taskId)
                        scheduler.scheduleAt(taskId, snoozeUntil)
                        Log.d("DestinyNow", "Notification action SNOOZE_15M task=$taskId")
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
