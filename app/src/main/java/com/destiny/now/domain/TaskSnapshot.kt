package com.destiny.now.domain

import com.destiny.now.data.local.entity.SubTaskEntity
import com.destiny.now.data.local.entity.TaskEntity
import kotlinx.serialization.Serializable

@Serializable
data class TaskSnapshot(
    val tasks: List<TaskEntity>,
    val subTasks: List<SubTaskEntity>,
    val capturedAtEpochMs: Long = System.currentTimeMillis()
)
