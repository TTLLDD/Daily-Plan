package com.example.todayvoiceplan.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.todayvoiceplan.model.DayHistorySummary
import com.example.todayvoiceplan.model.GoalStatus
import com.example.todayvoiceplan.model.GoalSummary
import com.example.todayvoiceplan.model.TaskStatus
import java.time.LocalDate

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    contentPadding: PaddingValues,
) {
    val history by viewModel.history.collectAsState()
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(history.days) {
        if (selectedDate == null) selectedDate = history.days.firstOrNull()?.date
    }
    val selectedDay = history.days.firstOrNull { it.date == selectedDate }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 22.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        item {
            ScreenHeader(title = "历史", subtitle = "最近 7 天完成情况")
        }
        items(history.days, key = { it.date }) { day ->
            HistoryDayCard(
                day = day,
                selected = day.date == selectedDate,
                onClick = { selectedDate = day.date },
            )
        }
        selectedDay?.let { day ->
            item { SectionTitle("${day.date} 明细") }
            if (day.tasks.isEmpty()) {
                item { EmptyHint("这一天没有任务记录。") }
            } else {
                items(day.tasks, key = { it.id }) { task ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Text(
                                task.title,
                                textDecoration = if (task.status == TaskStatus.COMPLETED) {
                                    TextDecoration.LineThrough
                                } else {
                                    null
                                },
                            )
                            Text(
                                taskHistoryText(task),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (history.goals.isNotEmpty()) {
            item { SectionTitle("周目标状态") }
            items(history.goals.filter { it.resolvedStatus != GoalStatus.ARCHIVED }, key = { it.goal.id }) {
                GoalHistoryCard(it)
            }
        }
    }
}

@Composable
private fun HistoryDayCard(
    day: DayHistorySummary,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(13.dp),
        ) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(day.date.toString(), fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                Text("完成 ${day.completedCount} · 未完成 ${day.pendingCount}")
            }
            Text(
                "跳过 ${day.skippedCount} · 顺延 ${day.carriedCount}",
                style = MaterialTheme.typography.bodySmall,
            )
            if (day.dailyTotalCount > 0) {
                val rate = day.dailyCompletedCount.toFloat() / day.dailyTotalCount
                LinearProgressIndicator(progress = { rate }, modifier = Modifier.fillMaxWidth())
                Text(
                    "每日固定计划完成率 ${day.dailyCompletedCount}/${day.dailyTotalCount}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun GoalHistoryCard(summary: GoalSummary) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(summary.goal.title)
                Text(goalStatusText(summary.resolvedStatus))
            }
            Text(
                "${amountText(summary.completedAmount)} / ${amountText(summary.goal.targetAmount)} ${summary.goal.unit}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun taskHistoryText(task: com.example.todayvoiceplan.data.TaskInstance): String {
    val status = when (task.status) {
        TaskStatus.PENDING -> "未完成"
        TaskStatus.COMPLETED -> "已完成"
        TaskStatus.SKIPPED -> "已跳过"
        TaskStatus.CARRIED_OVER -> "已顺延"
    }
    val completion = task.completedAt?.let { " · ${it.toLocalTime()} 完成" }.orEmpty()
    return status + completion
}

