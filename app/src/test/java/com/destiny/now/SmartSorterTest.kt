package com.destiny.now

import com.destiny.now.data.local.entity.TaskEntity
import com.destiny.now.data.local.model.Priority
import com.destiny.now.data.local.model.TaskWithSubTasks
import com.destiny.now.domain.SmartSorter
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SmartSorterTest {
    private val now = 1_700_000_000_000L

    @Test
    fun highPriorityRanksAboveLowWithSameDeadline() {
        val high = TaskEntity(
            id = "h",
            title = "High",
            scheduledDate = "2027-01-01",
            scheduledAtEpochMs = now,
            deadlineEpochMs = now + 3_600_000L,
            priority = Priority.HIGH
        )
        val low = high.copy(id = "l", title = "Low", priority = Priority.LOW)

        val sorted = SmartSorter.sort(
            listOf(TaskWithSubTasks(low, emptyList()), TaskWithSubTasks(high, emptyList())),
            now
        )

        assertThat(sorted.map { it.task.id }).containsExactly("h", "l").inOrder()
    }

    @Test
    fun rolloverBoostIsCappedAtSixty() {
        val rolledFive = TaskEntity(
            id = "5",
            title = "Five",
            scheduledDate = "2027-01-01",
            scheduledAtEpochMs = now,
            deadlineEpochMs = now + 3_600_000L,
            carriedOverCount = 5
        )
        val rolledTen = rolledFive.copy(id = "10", carriedOverCount = 10)

        assertThat(SmartSorter.score(rolledTen, now))
            .isEqualTo(SmartSorter.score(rolledFive, now))
    }
}
