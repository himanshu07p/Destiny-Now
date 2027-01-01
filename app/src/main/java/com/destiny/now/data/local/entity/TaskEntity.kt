package com.destiny.now.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.destiny.now.data.local.model.EnergyLevel
import com.destiny.now.data.local.model.Priority
import com.destiny.now.data.local.model.RecurrenceRule
import com.destiny.now.data.local.model.TaskStatus
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["status", "scheduledDate"]),
        Index(value = ["deadlineEpochMs"])
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String? = null,
    val scheduledDate: String,
    val scheduledAtEpochMs: Long,
    val startTimeEpochMs: Long? = null,
    val deadlineEpochMs: Long,
    val customReminderEpochMs: Long? = null,
    val preDeadlineMinutes: Int? = null,
    val estimatedMinutes: Int? = null,
    val priority: Priority = Priority.MEDIUM,
    val energyLevel: EnergyLevel = EnergyLevel.MEDIUM,
    val status: TaskStatus = TaskStatus.PENDING,
    val recurrenceRule: RecurrenceRule = RecurrenceRule.NONE,
    val carriedOverCount: Int = 0,
    val snoozeUntilEpochMs: Long? = null,
    val autoSnoozeCount: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val completedAtEpochMs: Long? = null
)
