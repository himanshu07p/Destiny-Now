package com.destiny.now.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.prefs.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class BootReceiver : BroadcastReceiver(), KoinComponent {
    private val taskDao: TaskDao by inject()
    private val appPreferences: AppPreferences by inject()
    private val scheduler: DeadlineAlarmScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = appPreferences.getSettings()
                val pending = taskDao.getAllPendingTasks()
                scheduler.syncAll(
                    pendingTasks = pending,
                    defaultPreDeadlineMin = settings.defaultPreDeadlineMinutes,
                    startTimeEnabled = settings.startTimeRemindersEnabled
                )
                Log.d("DestinyNow", "BootReceiver ($action) synced ${pending.size} pending alarms")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
