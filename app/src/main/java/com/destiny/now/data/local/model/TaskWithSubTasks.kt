package com.destiny.now.data.local.model

import androidx.room.Embedded
import androidx.room.Relation
import com.destiny.now.data.local.entity.SubTaskEntity
import com.destiny.now.data.local.entity.TaskEntity

data class TaskWithSubTasks(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val subTasks: List<SubTaskEntity>
) {
    val orderedSubTasks: List<SubTaskEntity>
        get() = subTasks.sortedBy { it.sortOrder }
}
