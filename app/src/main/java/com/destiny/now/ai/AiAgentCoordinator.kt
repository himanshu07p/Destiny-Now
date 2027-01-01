package com.destiny.now.ai

import android.util.Log
import com.destiny.now.alarm.DeadlineAlarmScheduler
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.prefs.AppPreferences
import com.destiny.now.data.security.ApiKeyStore
import com.destiny.now.domain.TaskSnapshot
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

data class AiCommandOutcome(
    val message: String,
    val undoSnapshot: TaskSnapshot? = null,
    val actionSummaries: List<String> = emptyList(),
    val isError: Boolean = false
)

class AiAgentCoordinator(
    private val taskDao: TaskDao,
    private val apiKeyStore: ApiKeyStore,
    private val appPreferences: AppPreferences,
    private val aiClient: AiClient,
    private val toolExecutor: AiToolExecutor,
    private val alarmScheduler: DeadlineAlarmScheduler
) {
    suspend fun runCommand(userPrompt: String): AiCommandOutcome {
        val apiKey = apiKeyStore.getApiKey()
            ?: return AiCommandOutcome(
                message = "No Gemini API key configured. Open Settings to add your own key.",
                isError = true
            )

        val settings = appPreferences.getSettings()
        val pending = taskDao.getAllPendingTasksWithSubTasks()
        val compactTasksJson = buildJsonArray {
            pending.forEach { item ->
                val t = item.task
                val deadlineIso = Instant.ofEpochMilli(t.deadlineEpochMs)
                    .atZone(ZoneId.systemDefault())
                    .toOffsetDateTime()
                    .toString()
                add(
                    buildJsonObject {
                        put("id", t.id)
                        put("title", t.title)
                        put("scheduledDate", t.scheduledDate)
                        put("deadlineIso", deadlineIso)
                        put("priority", t.priority.name)
                        put("carriedOverCount", t.carriedOverCount)
                        put("subtaskCount", item.subTasks.size)
                    }
                )
            }
        }

        val nowIso = OffsetDateTime.now().toString()
        val today = LocalDate.now().toString()
        val systemPrompt = """
            You are ${settings.aiNickname}, Destiny Now's calm, ADHD-friendly task assistant.
            Current local date: $today
            Current local timestamp: $nowIso
            Use the provided tools to add, update, delete, bulk reschedule, break down tasks, or build a time-blocked timetable with apply_timetable.
            When asked to plan or organize a timetable, assign realistic non-overlapping startTimeIso and deadlineIso blocks (prioritize HIGH tasks earlier, include short breaks).
            Never shame the user for carried-over tasks. Keep replies brief and encouraging (1-2 sentences).
            If the user asks to break down a task, create 3-6 tiny concrete first steps.
        """.trimIndent()

        val contents = buildJsonArray {
            add(
                buildJsonObject {
                    put("role", "user")
                    put(
                        "parts",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put(
                                        "text",
                                        "CURRENT_PENDING_TASKS_JSON:\n$compactTasksJson\n\nUSER_REQUEST:\n$userPrompt"
                                    )
                                }
                            )
                        }
                    )
                }
            )
        }

        val response = aiClient.generateWithTools(
            apiKey = apiKey,
            model = settings.aiModel,
            systemInstruction = systemPrompt,
            contents = contents
        ).getOrElse { err ->
            Log.e("DestinyNow", "AI request failed", err)
            return AiCommandOutcome(
                message = err.message ?: "Could not reach Gemini API.",
                isError = true
            )
        }

        if (response.functionCalls.isEmpty()) {
            return AiCommandOutcome(
                message = response.text ?: "No task changes needed."
            )
        }

        // Capture full pre-mutation snapshot for reliable Undo snackbar recovery.
        val snapshot = TaskSnapshot(
            tasks = taskDao.getAllTasksSnapshot(),
            subTasks = taskDao.getAllSubTasksSnapshot()
        )

        val results = mutableListOf<ToolExecutionResult>()
        for (call in response.functionCalls) {
            val res = toolExecutor.execute(call)
            results.add(res)
            res.deletedTaskIds.forEach { alarmScheduler.cancel(it) }
            res.affectedTaskIds.forEach { id ->
                taskDao.getTaskById(id)?.let { alarmScheduler.scheduleForTask(it) }
            }
        }

        val summaries = results.map { it.summary }
        val finalMessage = response.text ?: summaries.joinToString("\n")
        Log.d("DestinyNow", "AI executed ${results.size} tool(s): $summaries")
        return AiCommandOutcome(
            message = finalMessage,
            undoSnapshot = snapshot.takeIf { results.any { it.success } },
            actionSummaries = summaries
        )
    }

    suspend fun undoSnapshot(snapshot: TaskSnapshot) {
        taskDao.restoreSnapshot(snapshot.tasks, snapshot.subTasks)
        val pending = taskDao.getAllPendingTasks()
        alarmScheduler.syncAll(pending)
        Log.d("DestinyNow", "Undid AI mutation; restored ${snapshot.tasks.size} tasks")
    }

    suspend fun synthesizeSpeech(text: String): ByteArray? {
        val apiKey = apiKeyStore.getApiKey() ?: return null
        return aiClient.synthesizeSpeechPcm(apiKey = apiKey, text = text).getOrNull()
    }
}
