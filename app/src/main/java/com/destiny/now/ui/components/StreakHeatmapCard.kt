package com.destiny.now.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.destiny.now.data.local.model.TaskWithSubTasks
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun StreakHeatmapCard(
    completedTasks: List<TaskWithSubTasks>,
    modifier: Modifier = Modifier
) {
    val weeks = 12
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }

    val countsByDate = remember(completedTasks) {
        completedTasks
            .mapNotNull { it.task.completedAtEpochMs }
            .groupingBy { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
            .eachCount()
    }

    val currentStreak = remember(countsByDate, today) {
        var streak = 0
        var day = today
        if ((countsByDate[day] ?: 0) == 0) {
            day = day.minusDays(1)
        }
        while ((countsByDate[day] ?: 0) > 0) {
            streak++
            day = day.minusDays(1)
        }
        streak
    }

    val totalLast84 = remember(countsByDate, today) {
        (0 until weeks * 7).sumOf { countsByDate[today.minusDays(it.toLong())] ?: 0 }
    }

    val startDay = remember(today) { today.minusDays((weeks * 7 - 1).toLong()) }
    val scrollState = rememberScrollState()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Consistency",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$totalLast84 completed in last 12 weeks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (currentStreak > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (currentStreak > 0) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = "${currentStreak}d streak",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (currentStreak > 0) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (week in 0 until weeks) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (dayOfWeek in 0 until 7) {
                            val date = startDay.plusDays((week * 7 + dayOfWeek).toLong())
                            val count = countsByDate[date] ?: 0
                            val cellColor = when {
                                date.isAfter(today) -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
                                count == 0 -> MaterialTheme.colorScheme.surfaceContainerHighest
                                count == 1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                count == 2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)
                                count <= 4 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .background(cellColor)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Less", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.size(8.dp))
                listOf(0f, 0.35f, 0.60f, 0.82f, 1f).forEachIndexed { idx, alpha ->
                    val c = if (idx == 0) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = alpha)
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(c)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                }
                Text("More", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
