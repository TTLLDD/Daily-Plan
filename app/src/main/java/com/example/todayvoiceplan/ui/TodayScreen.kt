package com.example.todayvoiceplan.ui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.todayvoiceplan.data.TaskInstance
import com.example.todayvoiceplan.model.GoalStatus
import com.example.todayvoiceplan.model.GoalSummary
import com.example.todayvoiceplan.model.PlannerRules
import com.example.todayvoiceplan.model.Priority
import com.example.todayvoiceplan.model.SourceType
import com.example.todayvoiceplan.model.TaskStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    contentPadding: PaddingValues,
) {
    val state by viewModel.state.collectAsState()
    val prompt by viewModel.carryOverPrompt.collectAsState()
    var editingTask by remember { mutableStateOf<TaskInstance?>(null) }
    var creatingTask by remember { mutableStateOf(false) }
    var progressGoal by remember { mutableStateOf<GoalSummary?>(null) }
    var selectingDate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.refresh() }

    val isToday = state.date == state.today
    val isPast = state.date.isBefore(state.today)
    val pending = state.tasks.filter { it.status == TaskStatus.PENDING }
    val displayedPending = if (state.dayState.userSorted) {
        pending.sortedBy { it.sortOrder }
    } else {
        pending.sortedWith(PlannerRules.automaticTaskComparator)
    }
    val important = displayedPending.filter { it.priority == Priority.HIGH }
    val ordinary = displayedPending.filter { it.priority != Priority.HIGH }
    val completed = state.tasks.filter { it.status == TaskStatus.COMPLETED }.sortedBy { it.sortOrder }
    val handled = state.tasks.filter {
        it.status == TaskStatus.SKIPPED || it.status == TaskStatus.CARRIED_OVER
    }.sortedBy { it.sortOrder }
    val suggestions = state.goals.filter {
        it.resolvedStatus == GoalStatus.ACTIVE &&
            !state.date.isBefore(it.goal.startDate) &&
            !state.date.isAfter(it.goal.endDate)
    }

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
                PlanDateHeader(
                    date = state.date,
                    today = state.today,
                    onPrevious = viewModel::previousDate,
                    onNext = viewModel::nextDate,
                    onToday = viewModel::goToToday,
                    onPickDate = { selectingDate = true },
                )
            }
            if (suggestions.isNotEmpty()) {
                item { SectionTitle("周目标建议") }
                items(suggestions, key = { it.goal.id }) { summary ->
                    GoalSuggestionCard(
                        summary = summary,
                        canRecord = isToday,
                        onClick = { progressGoal = summary },
                    )
                }
            }
            if (important.isNotEmpty()) {
                item { SectionTitle("重要") }
                item {
                    ReorderableTaskSection(
                        tasks = important,
                        canArrange = !isPast,
                        todayActions = isToday,
                        onOrderChanged = viewModel::reorder,
                        onToggle = viewModel::toggleCompleted,
                        onEdit = { editingTask = it },
                        onSkip = viewModel::skipTask,
                        onCarry = viewModel::carryOverTask,
                        onDelete = viewModel::deleteTask,
                    )
                }
            }
            item { SectionTitle("普通") }
            if (ordinary.isEmpty()) {
                item {
                    EmptyHint(if (isPast) "这一天没有未完成任务。" else "这一天还没有普通任务。")
                }
            } else {
                item {
                    ReorderableTaskSection(
                        tasks = ordinary,
                        canArrange = !isPast,
                        todayActions = isToday,
                        onOrderChanged = viewModel::reorder,
                        onToggle = viewModel::toggleCompleted,
                        onEdit = { editingTask = it },
                        onSkip = viewModel::skipTask,
                        onCarry = viewModel::carryOverTask,
                        onDelete = viewModel::deleteTask,
                    )
                }
            }
            if (completed.isNotEmpty()) {
                item { SectionTitle("已完成") }
                items(completed, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        canArrange = isToday,
                        todayActions = isToday,
                        onToggle = { viewModel.toggleCompleted(task.id) },
                        onEdit = { editingTask = task },
                        onSkip = {},
                        onCarry = {},
                        onDelete = { viewModel.deleteTask(task.id) },
                    )
                }
            }
            if (handled.isNotEmpty()) {
                item { SectionTitle("已处理") }
                items(handled, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        canArrange = !isPast,
                        todayActions = false,
                        onToggle = {},
                        onEdit = { editingTask = task },
                        onSkip = {},
                        onCarry = {},
                        onDelete = { viewModel.deleteTask(task.id) },
                    )
                }
            }
        }

        if (!isPast) {
            ExtendedFloatingActionButton(
                onClick = { creatingTask = true },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(if (isToday) "新增任务" else "新增计划") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }

    if (creatingTask) {
        TaskEditorDialog(
            task = null,
            defaultDate = state.date,
            onDismiss = { creatingTask = false },
            onSave = {
                viewModel.saveTask(null, it)
                creatingTask = false
            },
        )
    }
    editingTask?.let { task ->
        TaskEditorDialog(
            task = task,
            defaultDate = state.date,
            onDismiss = { editingTask = null },
            onSave = {
                viewModel.saveTask(task.id, it)
                editingTask = null
            },
        )
    }
    progressGoal?.let { goal ->
        ProgressEditorDialog(
            summary = goal,
            onDismiss = { progressGoal = null },
            onSave = { amount, note ->
                viewModel.recordProgress(goal.goal.id, amount, note)
                progressGoal = null
            },
        )
    }
    if (isToday) {
        prompt?.let { tasks ->
            CarryOverPromptDialog(tasks = tasks, onResolve = viewModel::resolveCarryOverPrompt)
        }
    }
    if (selectingDate) {
        DateJumpDialog(
            initialDate = state.date,
            onDismiss = { selectingDate = false },
            onConfirm = {
                viewModel.selectDate(it)
                selectingDate = false
            },
        )
    }
}

@Composable
private fun PlanDateHeader(
    date: LocalDate,
    today: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onPickDate: () -> Unit,
) {
    val title = when (date) {
        today -> "今日计划"
        today.plusDays(1) -> "明日计划"
        else -> "${date.monthValue}月${date.dayOfMonth}日计划"
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ScreenHeader(
            title = title,
            subtitle = date.format(DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "前一天")
            }
            OutlinedButton(onClick = onPickDate) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(date.toString())
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "后一天")
            }
            if (date != today) {
                TextButton(onClick = onToday) { Text("今天") }
            }
        }
    }
}

@Composable
private fun DateJumpDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    var text by remember(initialDate) { mutableStateOf(initialDate.toString()) }
    val parsed = runCatching { LocalDate.parse(text.trim()) }.getOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("跳转到日期") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("日期 (YYYY-MM-DD)") },
                singleLine = true,
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(parsed!!) }, enabled = parsed != null) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun ReorderableTaskSection(
    tasks: List<TaskInstance>,
    canArrange: Boolean,
    todayActions: Boolean,
    onOrderChanged: (List<TaskInstance>) -> Unit,
    onToggle: (Long) -> Unit,
    onEdit: (TaskInstance) -> Unit,
    onSkip: (Long) -> Unit,
    onCarry: (Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var ordered by remember { mutableStateOf(tasks) }
    var dragging by remember { mutableStateOf(false) }
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }

    LaunchedEffect(tasks.map { it.id to it.sortOrder }) {
        if (!dragging) ordered = tasks
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ordered.forEach { task ->
            var movement by remember(task.id) { mutableFloatStateOf(0f) }
            val dragModifier = if (canArrange) {
                Modifier.pointerInput(task.id, ordered.size) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            dragging = true
                            movement = 0f
                        },
                        onDragCancel = {
                            dragging = false
                            ordered = tasks
                        },
                        onDragEnd = {
                            dragging = false
                            onOrderChanged(ordered)
                        },
                    ) { change, dragAmount ->
                        change.consume()
                        movement += dragAmount.y
                        val current = ordered.indexOfFirst { it.id == task.id }
                        val target = when {
                            movement > threshold && current < ordered.lastIndex -> current + 1
                            movement < -threshold && current > 0 -> current - 1
                            else -> current
                        }
                        if (target != current && current >= 0) {
                            ordered = ordered.toMutableList().also {
                                val displaced = it[target]
                                it[target] = it[current]
                                it[current] = displaced
                            }
                            movement = 0f
                        }
                    }
                }
            } else {
                Modifier
            }
            TaskCard(
                task = task,
                canArrange = canArrange,
                todayActions = todayActions,
                onToggle = { onToggle(task.id) },
                onEdit = { onEdit(task) },
                onSkip = { onSkip(task.id) },
                onCarry = { onCarry(task.id) },
                onDelete = { onDelete(task.id) },
                modifier = dragModifier,
            )
        }
    }
}

@Composable
private fun TaskCard(
    task: TaskInstance,
    canArrange: Boolean,
    todayActions: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onSkip: () -> Unit,
    onCarry: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val canToggle = todayActions && (task.status == TaskStatus.PENDING || task.status == TaskStatus.COMPLETED)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            if (canArrange && task.status == TaskStatus.PENDING) {
                Icon(
                    Icons.Outlined.DragIndicator,
                    contentDescription = "长按拖拽排序",
                    tint = MaterialTheme.colorScheme.outline,
                )
            } else {
                Spacer(Modifier.width(24.dp))
            }
            Checkbox(
                checked = task.status == TaskStatus.COMPLETED,
                enabled = canToggle,
                onCheckedChange = { onToggle() },
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = task.title,
                    style = if (task.status == TaskStatus.COMPLETED) {
                        MaterialTheme.typography.bodyLarge.merge(TextStyle(textDecoration = TextDecoration.LineThrough))
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    task.startTime?.let { TinyTag(it.toString()) }
                    task.durationMinutes?.let { TinyTag("$it 分钟") }
                    when {
                        task.isCarriedOver && task.carryOverCount > 1 -> TinyTag("已顺延 ${task.carryOverCount} 次")
                        task.isCarriedOver -> TinyTag("昨日顺延")
                        task.sourceType == SourceType.DAILY_TEMPLATE -> TinyTag("每日")
                        task.sourceType == SourceType.VOICE -> TinyTag("语音")
                    }
                    if (task.priority != Priority.NORMAL) TinyTag("${priorityText(task.priority)}优先级")
                    if (task.status == TaskStatus.SKIPPED) TinyTag("已跳过")
                    if (task.status == TaskStatus.CARRIED_OVER) TinyTag("已顺延")
                }
                if (task.carryOverCount >= 3 && task.status == TaskStatus.PENDING) {
                    Text(
                        "已多次顺延，可考虑拆分或重新安排。",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            if (canArrange) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "任务操作")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("编辑") },
                            onClick = { menuOpen = false; onEdit() },
                        )
                        if (todayActions && task.status == TaskStatus.PENDING) {
                            DropdownMenuItem(
                                text = { Text("跳过") },
                                onClick = { menuOpen = false; onSkip() },
                            )
                            if (PlannerRules.canCarryOver(task)) {
                                DropdownMenuItem(
                                    text = { Text("顺延到明天") },
                                    onClick = { menuOpen = false; onCarry() },
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text("删除") },
                            onClick = { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalSuggestionCard(summary: GoalSummary, canRecord: Boolean, onClick: () -> Unit) {
    Card(onClick = { if (canRecord) onClick() }, modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(summary.goal.title, fontWeight = FontWeight.SemiBold)
                Text("${if (canRecord) "今日" else "当日"}建议 ${amountText(summary.suggestedAmount)} ${summary.goal.unit}")
            }
            LinearProgressIndicator(
                progress = { summary.completionRate.toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                if (canRecord) {
                    "已完成 ${amountText(summary.completedAmount)} / ${amountText(summary.goal.targetAmount)} ${summary.goal.unit}，点击记录今天进度"
                } else {
                    "已完成 ${amountText(summary.completedAmount)} / ${amountText(summary.goal.targetAmount)} ${summary.goal.unit}，仅今天可记录进度"
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun CarryOverPromptDialog(
    tasks: List<TaskInstance>,
    onResolve: (Set<Long>) -> Unit,
) {
    var selecting by remember { mutableStateOf(false) }
    var chosen by remember(tasks) { mutableStateOf(tasks.map { it.id }.toSet()) }
    AlertDialog(
        onDismissRequest = {},
        title = { Text("昨天有 ${tasks.size} 个任务未完成") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (selecting) "请选择需要顺延到今天的任务：" else "是否将它们顺延到今天？")
                if (selecting) {
                    tasks.forEach { task ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = task.id in chosen,
                                onCheckedChange = { checked ->
                                    chosen = if (checked) chosen + task.id else chosen - task.id
                                },
                            )
                            Text(task.title)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onResolve(if (selecting) chosen else tasks.map { it.id }.toSet()) }) {
                Text(if (selecting) "确认顺延" else "全部顺延")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { selecting = true }) { Text("选择任务") }
                TextButton(onClick = { onResolve(emptySet()) }) { Text("不顺延") }
            }
        },
    )
}

@Composable
fun ScreenHeader(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        subtitle?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
fun EmptyHint(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun TinyTag(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
    }
}
