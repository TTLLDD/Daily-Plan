package com.example.todayvoiceplan.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.todayvoiceplan.model.GoalStatus
import com.example.todayvoiceplan.model.GoalSummary

@Composable
fun WeeklyScreen(
    viewModel: WeeklyViewModel,
    contentPadding: PaddingValues,
) {
    val goals by viewModel.goals.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<GoalSummary?>(null) }
    var progress by remember { mutableStateOf<GoalSummary?>(null) }
    val today = viewModel.today

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 88.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                ScreenHeader(
                    title = "周计划",
                    subtitle = "灵活记录每日完成量，今日建议会自动更新",
                )
            }
            if (goals.isEmpty()) {
                item { EmptyHint("还没有周目标，例如本周背 100 个单词。") }
            } else {
                items(goals, key = { it.goal.id }) { summary ->
                    WeeklyGoalCard(
                        summary = summary,
                        today = today,
                        onProgress = { progress = summary },
                        onEdit = { editing = summary },
                        onArchive = { viewModel.archive(summary.goal.id) },
                    )
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { creating = true },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text("新增目标") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )
    }

    if (creating) {
        GoalEditorDialog(
            summary = null,
            today = today,
            onDismiss = { creating = false },
            onSave = {
                viewModel.saveGoal(null, it)
                creating = false
            },
        )
    }
    editing?.let { summary ->
        GoalEditorDialog(
            summary = summary,
            today = today,
            onDismiss = { editing = null },
            onSave = {
                viewModel.saveGoal(summary.goal.id, it)
                editing = null
            },
        )
    }
    progress?.let { summary ->
        ProgressEditorDialog(
            summary = summary,
            onDismiss = { progress = null },
            onSave = { amount, note ->
                viewModel.recordProgress(summary.goal.id, amount, note)
                progress = null
            },
        )
    }
}

@Composable
private fun WeeklyGoalCard(
    summary: GoalSummary,
    today: java.time.LocalDate,
    onProgress: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
) {
    val goal = summary.goal
    val canRecordToday = summary.resolvedStatus != GoalStatus.ARCHIVED &&
        !today.isBefore(goal.startDate) &&
        !today.isAfter(goal.endDate)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(goal.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                AssistChip(onClick = {}, label = { Text(goalStatusText(summary.resolvedStatus)) })
            }
            Text(
                "${goal.startDate} 至 ${goal.endDate} · ${priorityText(goal.priority)}优先级",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { summary.completionRate.toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "已完成 ${amountText(summary.completedAmount)} / ${amountText(goal.targetAmount)} ${goal.unit}  ·  剩余 ${amountText(summary.remainingAmount)} ${goal.unit}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (summary.resolvedStatus == GoalStatus.ACTIVE && summary.suggestedAmount > 0) {
                Text(
                    "今日建议：${amountText(summary.suggestedAmount)} ${goal.unit}",
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                if (canRecordToday) {
                    IconButton(onClick = onProgress) {
                        Icon(Icons.Outlined.PostAdd, contentDescription = "记录今日进度")
                    }
                }
                if (summary.resolvedStatus != GoalStatus.ARCHIVED) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "编辑")
                    }
                    IconButton(onClick = onArchive) {
                        Icon(Icons.Outlined.Archive, contentDescription = "归档")
                    }
                }
            }
        }
    }
}

fun goalStatusText(status: GoalStatus): String = when (status) {
    GoalStatus.ACTIVE -> "进行中"
    GoalStatus.COMPLETED -> "已达成"
    GoalStatus.FAILED -> "未达标"
    GoalStatus.ARCHIVED -> "已归档"
}
