package com.destiny.now

import com.destiny.now.ai.AiFunctionCall
import com.destiny.now.ai.AiToolExecutor
import com.destiny.now.ai.AiToolSchemas
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.local.entity.SubTaskEntity
import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.local.model.Priority
import com.destiny.now.data.local.model.TaskStatus
import com.destiny.now.data.local.model.TaskWithSubTasks
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Test

class AiToolExecutorTest {

    private class FakeTaskDao : TaskDao {
        val tasks = mutableMapOf<String, TaskEntity>()
        val subTasks = mutableMapOf<String, SubTaskEntity>()

        override fun observePendingTasks(): Flow<List<TaskWithSubTasks>> = flowOf(emptyList())
        override fun observeTasksForDate(date: String): Flow<List<TaskWithSubTasks>> = flowOf(emptyList())
        override fun observeCompletedTasks(): Flow<List<TaskWithSubTasks>> = flowOf(emptyList())
        override fun observeTaskWithSubTasks(id: String): Flow<TaskWithSubTasks?> = flowOf(null)
        override suspend fun getTaskWithSubTasks(id: String): TaskWithSubTasks? =
            tasks[id]?.let { TaskWithSubTasks(it, subTasks.values.filter { s -> s.taskId == id }) }
        override suspend fun getTaskById(id: String): TaskEntity? = tasks[id]
        override suspend fun getAllPendingTasks(): List<TaskEntity> =
            tasks.values.filter { it.status == TaskStatus.PENDING }
        override suspend fun getAllPendingTasksWithSubTasks(): List<TaskWithSubTasks> =
            getAllPendingTasks().map { TaskWithSubTasks(it, subTasks.values.filter { s -> s.taskId == it.id }) }
        override suspend fun getTasksToRollOver(today: String): List<TaskEntity> =
            tasks.values.filter { it.status == TaskStatus.PENDING && it.scheduledDate < today }
        override suspend fun getAllTasksSnapshot(): List<TaskEntity> = tasks.values.toList()
        override suspend fun getAllSubTasksSnapshot(): List<SubTaskEntity> = subTasks.values.toList()
        override suspend fun upsertTask(task: TaskEntity) { tasks[task.id] = task }
        override suspend fun upsertTasks(tasks: List<TaskEntity>) { tasks.forEach { this.tasks[it.id] = it } }
        override suspend fun upsertSubTasks(subTasks: List<SubTaskEntity>) { subTasks.forEach { this.subTasks[it.id] = it } }
        override suspend fun markCompleted(id: String, now: Long) {
            tasks[id]?.let { tasks[id] = it.copy(status = TaskStatus.COMPLETED, completedAtEpochMs = now) }
        }
        override suspend fun markPending(id: String, now: Long) {
            tasks[id]?.let { tasks[id] = it.copy(status = TaskStatus.PENDING, completedAtEpochMs = null) }
        }
        override suspend fun rollOverPastPendingTasks(today: String, now: Long): Int {
            var count = 0
            tasks.values.filter { it.status == TaskStatus.PENDING && it.scheduledDate < today }.forEach {
                tasks[it.id] = it.copy(scheduledDate = today, carriedOverCount = it.carriedOverCount + 1)
                count++
            }
            return count
        }
        override suspend fun bulkReschedule(fromDate: String, toDate: String, priority: Priority?, now: Long): Int {
            var count = 0
            tasks.values.filter {
                it.status == TaskStatus.PENDING && it.scheduledDate == fromDate &&
                    (priority == null || it.priority == priority)
            }.forEach {
                tasks[it.id] = it.copy(scheduledDate = toDate)
                count++
            }
            return count
        }
        override suspend fun updateSnoozeState(id: String, snoozeUntil: Long?, autoSnoozeCount: Int, now: Long) {}
        override suspend fun setSubTaskDone(subTaskId: String, isDone: Boolean) {}
        override suspend fun deleteTaskById(id: String) {
            tasks.remove(id)
            subTasks.entries.removeIf { it.value.taskId == id }
        }
        override suspend fun deleteSubTasksForTask(taskId: String) {
            subTasks.entries.removeIf { it.value.taskId == taskId }
        }
        override suspend fun clearCompletedTasks(): Int {
            val before = tasks.size
            tasks.entries.removeIf { it.value.status == TaskStatus.COMPLETED }
            return before - tasks.size
        }
        override suspend fun clearTasks() { tasks.clear() }
        override suspend fun clearSubTasks() { subTasks.clear() }
    }

    @Test
    fun addAndBreakDownTaskWorkAndRestoreSnapshot() = runTest {
        val dao = FakeTaskDao()
        val executor = AiToolExecutor(dao)

        val addRes = executor.execute(
            AiFunctionCall(
                name = AiToolSchemas.TOOL_ADD_TASK,
                args = buildJsonObject {
                    put("title", "File quarterly taxes")
                    put("deadlineIso", "2027-01-02T17:00:00+05:30")
                    put("priority", "HIGH")
                    put("estimatedMinutes", 45)
                }
            )
        )
        assertThat(addRes.success).isTrue()
        val createdId = addRes.affectedTaskIds.single()
        val snapshotTasks = dao.getAllTasksSnapshot()
        val snapshotSubs = dao.getAllSubTasksSnapshot()

        val breakRes = executor.execute(
            AiFunctionCall(
                name = AiToolSchemas.TOOL_BREAK_DOWN_TASK,
                args = buildJsonObject {
                    put("parentId", createdId)
                    put(
                        "subtasks",
                        buildJsonArray {
                            add(kotlinx.serialization.json.JsonPrimitive("Open folder"))
                            add(kotlinx.serialization.json.JsonPrimitive("Export CSV"))
                        }
                    )
                }
            )
        )
        assertThat(breakRes.success).isTrue()
        assertThat(dao.getAllSubTasksSnapshot()).hasSize(2)

        dao.restoreSnapshot(snapshotTasks, snapshotSubs)
        assertThat(dao.getAllSubTasksSnapshot()).isEmpty()
        assertThat(dao.getAllTasksSnapshot()).hasSize(1)
    }

    @Test
    fun bulkRescheduleRespectsPriorityFilter() = runTest {
        val dao = FakeTaskDao()
        val executor = AiToolExecutor(dao)
        dao.upsertTask(
            TaskEntity(
                id = "t1",
                title = "Low task",
                scheduledDate = "2027-01-01",
                scheduledAtEpochMs = 1000L,
                deadlineEpochMs = 2000L,
                priority = Priority.LOW
            )
        )
        dao.upsertTask(
            TaskEntity(
                id = "t2",
                title = "High task",
                scheduledDate = "2027-01-01",
                scheduledAtEpochMs = 1000L,
                deadlineEpochMs = 2000L,
                priority = Priority.HIGH
            )
        )

        val res = executor.execute(
            AiFunctionCall(
                name = AiToolSchemas.TOOL_BULK_RESCHEDULE,
                args = buildJsonObject {
                    put("fromDate", "2027-01-01")
                    put("toDate", "2027-01-02")
                    put("priorityFilter", "LOW")
                }
            )
        )
        assertThat(res.success).isTrue()
        assertThat(dao.getTaskById("t1")?.scheduledDate).isEqualTo("2027-01-02")
        assertThat(dao.getTaskById("t2")?.scheduledDate).isEqualTo("2027-01-01")
    }
}
