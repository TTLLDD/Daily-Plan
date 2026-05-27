package com.example.todayvoiceplan.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.todayvoiceplan.data.DailyPlanTemplate
import com.example.todayvoiceplan.data.TaskInstance
import com.example.todayvoiceplan.model.DailyTemplateDraft
import com.example.todayvoiceplan.model.GoalSummary
import com.example.todayvoiceplan.model.Priority
import com.example.todayvoiceplan.model.SourceType
import com.example.todayvoiceplan.model.TaskDraft
import com.example.todayvoiceplan.model.WeeklyGoalDraft
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TaskEditorDialog(
    task: TaskInstance?,
    defaultDate: LocalDate,
    initialDraft: TaskDraft? = null,
    onDismiss: () -> Unit,
    onSave: (TaskDraft) -> Unit,
) {
    var title by remember(task?.id, initialDraft) { mutableStateOf(task?.title ?: initialDraft?.title.orEmpty()) }
    var dateText by remember(task?.id, initialDraft) {
        mutableStateOf((task?.date ?: initialDraft?.date ?: defaultDate).toString())
    }
    var timeText by remember(task?.id, initialDraft) {
        mutableStateOf((task?.startTime ?: initialDraft?.startTime)?.toString().orEmpty())
    }
    var durationText by remember(task?.id, initialDraft) {
        mutableStateOf((task?.durationMinutes ?: initialDraft?.durationMinutes)?.toString().orEmpty())
    }
    var priority by remember(task?.id, initialDraft) {
        mutableStateOf(task?.priority ?: initialDraft?.priority ?: Priority.NORMAL)
    }
    var note by remember(task?.id, initialDraft) { mutableStateOf(task?.note ?: initialDraft?.note.orEmpty()) }
    val parsedDate = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull()
    val parsedTime = timeText.trim().takeIf { it.isNotEmpty() }?.let {
        runCatching { LocalTime.parse(it) }.getOrNull()
    }
    val duration = durationText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
    val valid = title.isNotBlank() &&
        parsedDate != null &&
        (timeText.isBlank() || parsedTime != null) &&
        (durationText.isBlank() || (duration != null && duration > 0))
    val canEditDate = task?.sourceType != SourceType.DAILY_TEMPLATE

    EditorDialog(
        title = when {
            task != null -> "编辑任务"
            initialDraft != null -> "确认语音任务"
            else -> "新增任务"
        },
        onDismiss = onDismiss,
        valid = valid,
        onConfirm = {
            onSave(
                TaskDraft(
                    title = title,
                    date = parsedDate!!,
                    startTime = parsedTime,
                    durationMinutes = duration,
                    priority = priority,
                    note = note,
                ),
            )
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("标题") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = dateText,
            onValueChange = { if (canEditDate) dateText = it },
            enabled = canEditDate,
            label = { Text(if (canEditDate) "日期 (YYYY-MM-DD)" else "日期 (每日实例不可移动)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        TimeAndDurationInputs(
            timeText = timeText,
            durationText = durationText,
            onTimeChange = { timeText = it },
            onDurationChange = { durationText = it },
        )
        PriorityPicker(priority = priority, onSelected = { priority = it })
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("备注") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun TemplateEditorDialog(
    template: DailyPlanTemplate?,
    initialDraft: DailyTemplateDraft? = null,
    onDismiss: () -> Unit,
    onSave: (DailyTemplateDraft) -> Unit,
) {
    var title by remember(template?.id, initialDraft) { mutableStateOf(template?.title ?: initialDraft?.title.orEmpty()) }
    var timeText by remember(template?.id, initialDraft) {
        mutableStateOf((template?.defaultTime ?: initialDraft?.defaultTime)?.toString().orEmpty())
    }
    var durationText by remember(template?.id, initialDraft) {
        mutableStateOf((template?.durationMinutes ?: initialDraft?.durationMinutes)?.toString().orEmpty())
    }
    var priority by remember(template?.id, initialDraft) {
        mutableStateOf(template?.priority ?: initialDraft?.priority ?: Priority.NORMAL)
    }
    var note by remember(template?.id, initialDraft) { mutableStateOf(template?.note ?: initialDraft?.note.orEmpty()) }
    val enabled = template?.enabled ?: initialDraft?.enabled ?: true
    val time = timeText.trim().takeIf { it.isNotEmpty() }?.let {
        runCatching { LocalTime.parse(it) }.getOrNull()
    }
    val duration = durationText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
    val valid = title.isNotBlank() &&
        (timeText.isBlank() || time != null) &&
        (durationText.isBlank() || (duration != null && duration > 0))

    EditorDialog(
        title = when {
            template != null -> "编辑每日计划"
            initialDraft != null -> "确认每日计划"
            else -> "新增每日计划"
        },
        onDismiss = onDismiss,
        valid = valid,
        onConfirm = {
            onSave(
                DailyTemplateDraft(
                    title = title,
                    defaultTime = time,
                    durationMinutes = duration,
                    priority = priority,
                    enabled = enabled,
                    note = note,
                ),
            )
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("标题") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        TimeAndDurationInputs(timeText, durationText, { timeText = it }, { durationText = it })
        PriorityPicker(priority = priority, onSelected = { priority = it })
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("备注") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun GoalEditorDialog(
    summary: GoalSummary?,
    today: LocalDate,
    initialDraft: WeeklyGoalDraft? = null,
    onDismiss: () -> Unit,
    onSave: (WeeklyGoalDraft) -> Unit,
) {
    val goal = summary?.goal
    var title by remember(goal?.id, initialDraft) { mutableStateOf(goal?.title ?: initialDraft?.title.orEmpty()) }
    var startText by remember(goal?.id, initialDraft) {
        mutableStateOf((goal?.startDate ?: initialDraft?.startDate ?: today).toString())
    }
    var endText by remember(goal?.id, initialDraft) {
        mutableStateOf((goal?.endDate ?: initialDraft?.endDate ?: today.plusDays(6)).toString())
    }
    var targetText by remember(goal?.id, initialDraft) {
        mutableStateOf((goal?.targetAmount ?: initialDraft?.targetAmount)?.let(::amountText).orEmpty())
    }
    var unit by remember(goal?.id, initialDraft) { mutableStateOf(goal?.unit ?: initialDraft?.unit.orEmpty()) }
    var priority by remember(goal?.id, initialDraft) {
        mutableStateOf(goal?.priority ?: initialDraft?.priority ?: Priority.NORMAL)
    }
    var note by remember(goal?.id, initialDraft) { mutableStateOf(goal?.note ?: initialDraft?.note.orEmpty()) }
    val start = runCatching { LocalDate.parse(startText.trim()) }.getOrNull()
    val end = runCatching { LocalDate.parse(endText.trim()) }.getOrNull()
    val target = targetText.toDoubleOrNull()
    val valid = title.isNotBlank() && unit.isNotBlank() && start != null && end != null &&
        !end.isBefore(start) && target != null && target > 0

    EditorDialog(
        title = when {
            goal != null -> "编辑周目标"
            initialDraft != null -> "确认周目标"
            else -> "新增周目标"
        },
        onDismiss = onDismiss,
        valid = valid,
        onConfirm = {
            onSave(
                WeeklyGoalDraft(
                    title = title,
                    startDate = start!!,
                    endDate = end!!,
                    targetAmount = target!!,
                    unit = unit,
                    priority = priority,
                    note = note,
                ),
            )
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("目标名称") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = startText,
                onValueChange = { startText = it },
                label = { Text("开始日期") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            OutlinedTextField(
                value = endText,
                onValueChange = { endText = it },
                label = { Text("结束日期") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = targetText,
                onValueChange = { targetText = it },
                label = { Text("目标量") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            OutlinedTextField(
                value = unit,
                onValueChange = { unit = it },
                label = { Text("单位") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
        }
        PriorityPicker(priority = priority, onSelected = { priority = it })
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("备注") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun ProgressEditorDialog(
    summary: GoalSummary,
    onDismiss: () -> Unit,
    onSave: (Double, String?) -> Unit,
) {
    var amount by remember(summary.goal.id) { mutableStateOf(amountText(summary.todayAmount)) }
    var note by remember(summary.goal.id) { mutableStateOf("") }
    val number = amount.toDoubleOrNull()
    EditorDialog(
        title = "记录今日完成量",
        onDismiss = onDismiss,
        valid = number != null && number >= 0,
        onConfirm = { onSave(number!!, note) },
    ) {
        Text("${summary.goal.title} (${summary.goal.unit})")
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("今天已完成") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("备注") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EditorDialog(
    title: String,
    onDismiss: () -> Unit,
    valid: Boolean,
    onConfirm: () -> Unit,
    fields: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 4.dp),
                content = fields,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = valid) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun TimeAndDurationInputs(
    timeText: String,
    durationText: String,
    onTimeChange: (String) -> Unit,
    onDurationChange: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = timeText,
            onValueChange = onTimeChange,
            label = { Text("时间 (HH:mm)") },
            modifier = Modifier.weight(1f),
            singleLine = true,
        )
        OutlinedTextField(
            value = durationText,
            onValueChange = onDurationChange,
            label = { Text("分钟") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
            singleLine = true,
        )
    }
}

@Composable
fun PriorityPicker(priority: Priority, onSelected: (Priority) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Priority.entries.forEach { choice ->
            FilterChip(
                selected = choice == priority,
                onClick = { onSelected(choice) },
                label = { Text(priorityText(choice)) },
            )
        }
    }
}

fun priorityText(priority: Priority): String = when (priority) {
    Priority.HIGH -> "高"
    Priority.NORMAL -> "普通"
    Priority.LOW -> "低"
}

fun amountText(amount: Double): String =
    com.example.todayvoiceplan.model.PlannerRules.amountText(amount)
