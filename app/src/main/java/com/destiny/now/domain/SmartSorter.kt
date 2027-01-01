package com.destiny.now.domain

import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.local.model.TaskWithSubTasks
import com.destiny.now.data.prefs.SortBias

object SmartSorter {
    fun score(
        task: TaskEntity,
        nowEpochMs: Long,
        bias: SortBias = SortBias.BALANCED
    ): Double {
        val (priorityMul, urgencyMul) = when (bias) {
            SortBias.BALANCED -> 1.0 to 1.0
            SortBias.PRIORITY_FIRST -> 1.8 to 0.65
            SortBias.DEADLINE_FIRST -> 0.6 to 1.8
        }
        val priorityScore = task.priority.weight * 40.0 * priorityMul
        val hoursToDeadline = (task.deadlineEpochMs - nowEpochMs) / 3_600_000.0
        val urgencyScore = when {
            hoursToDeadline <= 0.0 -> 100.0
            hoursToDeadline <= 2.0 -> 90.0
            hoursToDeadline <= 6.0 -> 70.0
            hoursToDeadline <= 24.0 -> 50.0
            else -> (50.0 / (1.0 + (hoursToDeadline - 24.0) / 24.0)).coerceAtLeast(5.0)
        } * urgencyMul
        val rolloverBoost = (task.carriedOverCount * 15.0).coerceAtMost(60.0)
        return priorityScore + urgencyScore + rolloverBoost
    }

    fun sort(
        items: List<TaskWithSubTasks>,
        nowEpochMs: Long,
        bias: SortBias = SortBias.BALANCED
    ): List<TaskWithSubTasks> =
        items.sortedWith(
            compareBy<TaskWithSubTasks> { it.task.deadlineEpochMs < nowEpochMs }
                .thenByDescending { score(it.task, nowEpochMs, bias) }
                .thenBy { it.task.deadlineEpochMs }
        )
}
