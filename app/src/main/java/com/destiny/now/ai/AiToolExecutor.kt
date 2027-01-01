package com.destiny.now.ai

import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.local.entity.SubTaskEntity
import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.local.model.Priority
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

data class ToolExecutionResult(
    val toolName: String,
    val success: Boolean,
    val summary: String,
    val affectedTaskIds: List<String> = emptyList(),
    val deletedTaskIds: List<String> = emptyList()
)

class AiToolExecutor(private val taskDao: TaskDao) {

    suspend fun execute(call: AiFunctionCall): ToolExecutionResult = runCatching {
        when (call.name) {
            AiToolSchemas.TOOL_ADD_TASK -> addTask(call.args)
            AiToolSchemas.TOOL_UPDATE_TASK -> updateTask(call.args)
            AiToolSchemas.TOOL_DELETE_TASK -> deleteTask(call.args)
            AiToolSchemas.TOOL_BULK_RESCHEDULE -> bulkReschedule(call.args)
            AiToolSchemas.TOOL_BREAK_DOWN_TASK -> breakDownTask(call.args)
            AiToolSchemas.TOOL_APPLY_TIMETABLE -> applyTimetable(call.args)
            else -> ToolExecutionResult(call.name, false, "Unknown tool: ${call.name}")
        }
    }.getOrElse { err ->
        ToolExecutionResult(call.name, false, "Failed ${call.name}: ${err.message}")
    }

    private suspend fun addTask(args: JsonObject): ToolExecutionResult {
        val title = args.str("title")?.trim().takeIf { !it.isNullOrEmpty() }
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_ADD_TASK, false, "Missing title")
        val deadlineIso = args.str("deadlineIso")
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_ADD_TASK, false, "Missing deadlineIso")
        val priority = parsePriority(args.str("priority")) ?: Priority.MEDIUM
        val estMin = args["estimatedMinutes"]?.jsonPrimitive?.intOrNull

        val deadlineEpoch = parseIsoToEpochMs(deadlineIso)
        val startTimeEpoch = args.str("startTimeIso")?.let { parseIsoToEpochMs(it) }
        val localDate = Instant.ofEpochMilli(deadlineEpoch)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()

        val task = TaskEntity(
            title = title,
            scheduledDate = localDate,
            scheduledAtEpochMs = System.currentTimeMillis(),
            startTimeEpochMs = startTimeEpoch,
            deadlineEpochMs = deadlineEpoch,
            estimatedMinutes = estMin?.takeIf { it > 0 },
            priority = priority
        )
        taskDao.upsertTask(task)
        return ToolExecutionResult(
            toolName = AiToolSchemas.TOOL_ADD_TASK,
            success = true,
            summary = "Added '$title' (${priority.name}, due $localDate)",
            affectedTaskIds = listOf(task.id)
        )
    }

    private suspend fun updateTask(args: JsonObject): ToolExecutionResult {
        val id = args.str("id")
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_UPDATE_TASK, false, "Missing task id")
        val existing = taskDao.getTaskById(id)
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_UPDATE_TASK, false, "Task $id not found")

        val newTitle = args.str("title")?.trim()?.takeIf { it.isNotEmpty() } ?: existing.title
        val newStart = args.str("startTimeIso")?.let { parseIsoToEpochMs(it) } ?: existing.startTimeEpochMs
        val newDeadline = args.str("deadlineIso")?.let { parseIsoToEpochMs(it) } ?: existing.deadlineEpochMs
        val newPriority = args.str("priority")?.let { parsePriority(it) } ?: existing.priority
        val newDate = args.str("scheduledDate")?.takeIf { it.isNotBlank() } ?: existing.scheduledDate

        val updated = existing.copy(
            title = newTitle,
            startTimeEpochMs = newStart,
            deadlineEpochMs = newDeadline,
            priority = newPriority,
            scheduledDate = newDate,
            snoozeUntilEpochMs = null,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        taskDao.upsertTask(updated)
        return ToolExecutionResult(
            toolName = AiToolSchemas.TOOL_UPDATE_TASK,
            success = true,
            summary = "Updated '$newTitle'",
            affectedTaskIds = listOf(updated.id)
        )
    }

    private suspend fun deleteTask(args: JsonObject): ToolExecutionResult {
        val id = args.str("id")
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_DELETE_TASK, false, "Missing task id")
        val existing = taskDao.getTaskById(id)
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_DELETE_TASK, false, "Task $id not found")
        taskDao.deleteTaskById(id)
        return ToolExecutionResult(
            toolName = AiToolSchemas.TOOL_DELETE_TASK,
            success = true,
            summary = "Deleted '${existing.title}'",
            deletedTaskIds = listOf(id)
        )
    }

    private suspend fun bulkReschedule(args: JsonObject): ToolExecutionResult {
        val fromDate = args.str("fromDate")
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_BULK_RESCHEDULE, false, "Missing fromDate")
        val toDate = args.str("toDate")
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_BULK_RESCHEDULE, false, "Missing toDate")
        val priorityFilter = args.str("priorityFilter")?.let { parsePriority(it) }
        val count = taskDao.bulkReschedule(
            fromDate = fromDate,
            toDate = toDate,
            priority = priorityFilter,
            now = System.currentTimeMillis()
        )
        val filterLabel = priorityFilter?.name ?: "all"
        return ToolExecutionResult(
            toolName = AiToolSchemas.TOOL_BULK_RESCHEDULE,
            success = true,
            summary = "Moved $count $filterLabel task(s) from $fromDate to $toDate"
        )
    }

    private suspend fun breakDownTask(args: JsonObject): ToolExecutionResult {
        val parentId = args.str("parentId")
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_BREAK_DOWN_TASK, false, "Missing parentId")
        val parent = taskDao.getTaskById(parentId)
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_BREAK_DOWN_TASK, false, "Task $parentId not found")
        val stepsArray: JsonArray = args["subtasks"]?.jsonArray
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_BREAK_DOWN_TASK, false, "Missing subtasks array")

        val steps = stepsArray.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf(String::isNotEmpty) }
        if (steps.isEmpty()) {
            return ToolExecutionResult(AiToolSchemas.TOOL_BREAK_DOWN_TASK, false, "No valid subtasks provided")
        }

        taskDao.deleteSubTasksForTask(parentId)
        val entities = steps.mapIndexed { idx, title ->
            SubTaskEntity(taskId = parentId, title = title, sortOrder = idx)
        }
        taskDao.upsertSubTasks(entities)
        return ToolExecutionResult(
            toolName = AiToolSchemas.TOOL_BREAK_DOWN_TASK,
            success = true,
            summary = "Split '${parent.title}' into ${entities.size} micro-steps"
        )
    }

    private suspend fun applyTimetable(args: JsonObject): ToolExecutionResult {
        val blocks = args["blocks"]?.jsonArray
            ?: return ToolExecutionResult(AiToolSchemas.TOOL_APPLY_TIMETABLE, false, "Missing blocks array")
        val affected = mutableListOf<String>()
        val zone = ZoneId.systemDefault()
        for (el in blocks) {
            val obj = el as? JsonObject ?: continue
            val id = obj.str("id") ?: continue
            val startIso = obj.str("startTimeIso") ?: continue
            val endIso = obj.str("deadlineIso") ?: continue
            val existing = taskDao.getTaskById(id) ?: continue
            val startMs = parseIsoToEpochMs(startIso)
            val endMs = parseIsoToEpochMs(endIso)
            if (endMs <= startMs) continue
            val estMin = obj["estimatedMinutes"]?.jsonPrimitive?.intOrNull
                ?: ((endMs - startMs) / 60_000L).toInt().takeIf { it > 0 }
            val dateStr = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate().toString()
            val updated = existing.copy(
                scheduledDate = dateStr,
                startTimeEpochMs = startMs,
                deadlineEpochMs = endMs,
                estimatedMinutes = estMin ?: existing.estimatedMinutes,
                snoozeUntilEpochMs = null,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            taskDao.upsertTask(updated)
            affected.add(updated.id)
        }
        return ToolExecutionResult(
            toolName = AiToolSchemas.TOOL_APPLY_TIMETABLE,
            success = affected.isNotEmpty(),
            summary = "Time-blocked ${affected.size} task(s) into timetable",
            affectedTaskIds = affected
        )
    }

    private fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

    private fun parsePriority(raw: String?): Priority? =
        raw?.uppercase()?.let { runCatching { Priority.valueOf(it) }.getOrNull() }

    private fun parseIsoToEpochMs(iso: String): Long =
        runCatching { OffsetDateTime.parse(iso).toInstant().toEpochMilli() }
            .recoverCatching { Instant.parse(iso).toEpochMilli() }
            .recoverCatching {
                LocalDate.parse(iso).atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            .getOrThrow()
}
