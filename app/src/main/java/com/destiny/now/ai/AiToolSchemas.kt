package com.destiny.now.ai

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

object AiToolSchemas {
    const val TOOL_ADD_TASK = "add_task"
    const val TOOL_UPDATE_TASK = "update_task"
    const val TOOL_DELETE_TASK = "delete_task"
    const val TOOL_BULK_RESCHEDULE = "bulk_reschedule"
    const val TOOL_BREAK_DOWN_TASK = "break_down_task"
    const val TOOL_APPLY_TIMETABLE = "apply_timetable"

    fun buildGeminiToolsArray(): JsonArray = buildJsonArray {
        add(
            buildJsonObject {
                put("function_declarations", buildFunctionDeclarations())
            }
        )
    }

    fun buildFunctionDeclarations(): JsonArray = buildJsonArray {
        add(
            fn(
                name = TOOL_ADD_TASK,
                description = "Create a new task with an exact ISO-8601 deadline and priority.",
                properties = buildJsonObject {
                    put("title", strProp("Short action-oriented task title"))
                    put("startTimeIso", strProp("Optional ISO-8601 start date-time with offset for time-blocking"))
                    put("deadlineIso", strProp("ISO-8601 date-time with offset, e.g. 2027-01-01T18:30:00+05:30"))
                    put("priority", enumProp("Task priority", listOf("HIGH", "MEDIUM", "LOW")))
                    put("estimatedMinutes", intProp("Optional estimated duration in minutes"))
                },
                required = listOf("title", "deadlineIso", "priority")
            )
        )
        add(
            fn(
                name = TOOL_UPDATE_TASK,
                description = "Update an existing task's title, deadline, priority, or scheduled date.",
                properties = buildJsonObject {
                    put("id", strProp("Exact task ID from the provided task list"))
                    put("title", strProp("Updated task title"))
                    put("startTimeIso", strProp("Optional ISO-8601 start date-time with offset for time-blocking"))
                    put("deadlineIso", strProp("Updated ISO-8601 date-time with offset"))
                    put("priority", enumProp("Updated priority", listOf("HIGH", "MEDIUM", "LOW")))
                    put("scheduledDate", strProp("Updated local date YYYY-MM-DD"))
                },
                required = listOf("id")
            )
        )
        add(
            fn(
                name = TOOL_DELETE_TASK,
                description = "Delete a task and its subtasks by ID.",
                properties = buildJsonObject {
                    put("id", strProp("Exact task ID to delete"))
                },
                required = listOf("id")
            )
        )
        add(
            fn(
                name = TOOL_BULK_RESCHEDULE,
                description = "Move all PENDING tasks scheduled on fromDate to toDate, optionally filtered by priority.",
                properties = buildJsonObject {
                    put("fromDate", strProp("Source local date YYYY-MM-DD"))
                    put("toDate", strProp("Target local date YYYY-MM-DD"))
                    put("priorityFilter", enumProp("Optional priority filter", listOf("HIGH", "MEDIUM", "LOW")))
                },
                required = listOf("fromDate", "toDate")
            )
        )
        add(
            fn(
                name = TOOL_BREAK_DOWN_TASK,
                description = "Split an overwhelming task into small actionable subtask checkboxes.",
                properties = buildJsonObject {
                    put("parentId", strProp("Exact ID of parent task"))
                    put(
                        "subtasks",
                        buildJsonObject {
                            put("type", "ARRAY")
                            put("description", "Ordered list of 2 to 8 small actionable micro-steps")
                            put("items", buildJsonObject { put("type", "STRING") })
                        }
                    )
                },
                required = listOf("parentId", "subtasks")
            )
        )
        add(
            fn(
                name = TOOL_APPLY_TIMETABLE,
                description = "Arrange multiple existing tasks into a non-overlapping time-blocked timetable with start and end times.",
                properties = buildJsonObject {
                    put(
                        "blocks",
                        buildJsonObject {
                            put("type", "ARRAY")
                            put("description", "Ordered list of time-blocked task updates")
                            put(
                                "items",
                                buildJsonObject {
                                    put("type", "OBJECT")
                                    put(
                                        "properties",
                                        buildJsonObject {
                                            put("id", strProp("Exact task ID from the provided task list"))
                                            put("startTimeIso", strProp("ISO-8601 start date-time with offset"))
                                            put("deadlineIso", strProp("ISO-8601 end date-time with offset"))
                                            put("estimatedMinutes", intProp("Optional duration in minutes"))
                                        }
                                    )
                                    put(
                                        "required",
                                        buildJsonArray {
                                            add(kotlinx.serialization.json.JsonPrimitive("id"))
                                            add(kotlinx.serialization.json.JsonPrimitive("startTimeIso"))
                                            add(kotlinx.serialization.json.JsonPrimitive("deadlineIso"))
                                        }
                                    )
                                }
                            )
                        }
                    )
                },
                required = listOf("blocks")
            )
        )
    }

    private fun fn(
        name: String,
        description: String,
        properties: JsonObject,
        required: List<String>
    ): JsonObject = buildJsonObject {
        put("name", name)
        put("description", description)
        put(
            "parameters",
            buildJsonObject {
                put("type", "OBJECT")
                put("properties", properties)
                put("required", buildJsonArray { required.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } })
            }
        )
    }

    private fun strProp(description: String): JsonObject = buildJsonObject {
        put("type", "STRING")
        put("description", description)
    }

    private fun intProp(description: String): JsonObject = buildJsonObject {
        put("type", "INTEGER")
        put("description", description)
    }

    private fun enumProp(description: String, values: List<String>): JsonObject = buildJsonObject {
        put("type", "STRING")
        put("description", description)
        put("enum", buildJsonArray { values.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } })
    }
}
