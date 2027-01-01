package com.destiny.now.data.backup

import android.content.Context
import android.net.Uri
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.local.entity.SubTaskEntity
import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.prefs.AppPreferences
import com.destiny.now.data.prefs.SettingsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class DestinyBackupPayload(
    val version: Int = 1,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val tasks: List<TaskEntity>,
    val subTasks: List<SubTaskEntity>,
    val settings: SettingsState
)

class BackupManager(
    private val context: Context,
    private val taskDao: TaskDao,
    private val appPreferences: AppPreferences
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val tasks = taskDao.getAllTasksSnapshot()
            val subTasks = taskDao.getAllSubTasksSnapshot()
            val settings = appPreferences.getSettings()
            val payload = DestinyBackupPayload(
                tasks = tasks,
                subTasks = subTasks,
                settings = settings
            )
            val content = json.encodeToString(payload)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open destination file")
            tasks.size
        }
    }

    suspend fun importFromUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to open backup file")
            val payload = json.decodeFromString<DestinyBackupPayload>(raw)
            taskDao.restoreSnapshot(payload.tasks, payload.subTasks)
            appPreferences.restoreFromBackup(payload.settings)
            payload.tasks.size
        }
    }
}
