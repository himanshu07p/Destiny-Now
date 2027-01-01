package com.destiny.now.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.destiny.now.data.local.entity.SubTaskEntity
import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.local.model.Priority
import com.destiny.now.data.local.model.TaskWithSubTasks
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Transaction
    @Query("SELECT * FROM tasks WHERE status = 'PENDING' ORDER BY deadlineEpochMs ASC")
    fun observePendingTasks(): Flow<List<TaskWithSubTasks>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE scheduledDate = :date AND status = 'PENDING'")
    fun observeTasksForDate(date: String): Flow<List<TaskWithSubTasks>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE status = 'COMPLETED' ORDER BY completedAtEpochMs DESC LIMIT 500")
    fun observeCompletedTasks(): Flow<List<TaskWithSubTasks>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeTaskWithSubTasks(id: String): Flow<TaskWithSubTasks?>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskWithSubTasks(id: String): TaskWithSubTasks?

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE status = 'PENDING'")
    suspend fun getAllPendingTasks(): List<TaskEntity>

    @Transaction
    @Query("SELECT * FROM tasks WHERE status = 'PENDING'")
    suspend fun getAllPendingTasksWithSubTasks(): List<TaskWithSubTasks>

    @Query("SELECT * FROM tasks WHERE status = 'PENDING' AND scheduledDate < :today")
    suspend fun getTasksToRollOver(today: String): List<TaskEntity>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksSnapshot(): List<TaskEntity>

    @Query("SELECT * FROM subtasks")
    suspend fun getAllSubTasksSnapshot(): List<SubTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubTasks(subTasks: List<SubTaskEntity>)

    @Query(
        "UPDATE tasks SET status = 'COMPLETED', completedAtEpochMs = :now, " +
            "autoSnoozeCount = 0, snoozeUntilEpochMs = NULL, updatedAtEpochMs = :now WHERE id = :id"
    )
    suspend fun markCompleted(id: String, now: Long)

    @Query(
        "UPDATE tasks SET status = 'PENDING', completedAtEpochMs = NULL, " +
            "updatedAtEpochMs = :now WHERE id = :id"
    )
    suspend fun markPending(id: String, now: Long)

    @Query(
        "UPDATE tasks SET scheduledDate = :today, carriedOverCount = carriedOverCount + 1, " +
            "updatedAtEpochMs = :now WHERE status = 'PENDING' AND scheduledDate < :today"
    )
    suspend fun rollOverPastPendingTasks(today: String, now: Long): Int

    @Query(
        "UPDATE tasks SET scheduledDate = :toDate, updatedAtEpochMs = :now " +
            "WHERE status = 'PENDING' AND scheduledDate = :fromDate " +
            "AND (:priority IS NULL OR priority = :priority)"
    )
    suspend fun bulkReschedule(fromDate: String, toDate: String, priority: Priority?, now: Long): Int

    @Query(
        "UPDATE tasks SET snoozeUntilEpochMs = :snoozeUntil, autoSnoozeCount = :autoSnoozeCount, " +
            "updatedAtEpochMs = :now WHERE id = :id"
    )
    suspend fun updateSnoozeState(id: String, snoozeUntil: Long?, autoSnoozeCount: Int, now: Long)

    @Query("UPDATE subtasks SET isDone = :isDone WHERE id = :subTaskId")
    suspend fun setSubTaskDone(subTaskId: String, isDone: Boolean)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: String)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteSubTasksForTask(taskId: String)

    @Query("DELETE FROM tasks WHERE status = 'COMPLETED'")
    suspend fun clearCompletedTasks(): Int

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM subtasks")
    suspend fun clearSubTasks()

    @Transaction
    suspend fun restoreSnapshot(tasks: List<TaskEntity>, subTasks: List<SubTaskEntity>) {
        clearSubTasks()
        clearTasks()
        upsertTasks(tasks)
        upsertSubTasks(subTasks)
    }
}
