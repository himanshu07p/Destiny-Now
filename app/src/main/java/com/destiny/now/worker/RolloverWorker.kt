package com.destiny.now.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.prefs.AppPreferences
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class RolloverWorker(
    appContext: Context,
    params: WorkerParameters,
    private val taskDao: TaskDao,
    private val appPreferences: AppPreferences
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val moved = runRolloverIfNeeded(taskDao, appPreferences)
            Log.d(TAG, "RolloverWorker finished, moved=$moved")
            Result.success()
        }.getOrElse { error ->
            Log.e(TAG, "RolloverWorker failed", error)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "DestinyNow"
        private const val WORK_NAME = "destiny_nightly_rollover"

        suspend fun runRolloverIfNeeded(
            taskDao: TaskDao,
            appPreferences: AppPreferences,
            todayIso: String = LocalDate.now().toString(),
            nowEpochMs: Long = System.currentTimeMillis()
        ): Int {
            val moved = taskDao.rollOverPastPendingTasks(today = todayIso, now = nowEpochMs)
            appPreferences.setLastRolloverDate(todayIso)
            return moved
        }

        fun scheduleNightly(context: Context, hour: Int = 0, minute: Int = 5) {
            val now = LocalDateTime.now()
            var nextRun = now.toLocalDate().atTime(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
            if (!nextRun.isAfter(now)) {
                nextRun = nextRun.plusDays(1)
            }
            val initialDelayMinutes = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1L)

            val request = PeriodicWorkRequestBuilder<RolloverWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
            Log.d(TAG, "Scheduled RolloverWorker initialDelay=${initialDelayMinutes}m")
        }
    }
}
