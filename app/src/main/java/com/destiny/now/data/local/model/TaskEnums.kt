package com.destiny.now.data.local.model

import kotlinx.serialization.Serializable

@Serializable
enum class Priority(val weight: Int, val label: String) {
    HIGH(3, "High"),
    MEDIUM(2, "Medium"),
    LOW(1, "Low")
}

@Serializable
enum class TaskStatus {
    PENDING,
    COMPLETED,
    ARCHIVED
}

@Serializable
enum class RecurrenceRule(val label: String) {
    NONE("Once"),
    DAILY("Daily"),
    WEEKLY("Weekly")
}

@Serializable
enum class EnergyLevel(val label: String) {
    LOW("Low"),
    MEDIUM("Med"),
    HIGH("High")
}
