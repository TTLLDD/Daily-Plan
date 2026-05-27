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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import com.example.todayvoiceplan.data.DailyPlanTemplate

@Composable
fun DailyScreen(
    viewModel: DailyViewModel,
    contentPadding: PaddingValues,
) {
    val templates by viewModel.templates.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<DailyPlanTemplate?>(null) }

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
                    title = "每日固定计划",
                    subtitle = "设置一次，启用后每天自动出现在今日计划",
                )
            }
            if (templates.isEmpty()) {
                item { EmptyHint("还没有每日计划，可从喝水、运动或复盘开始。") }
            } else {
                items(templates, key = { it.id }) { template ->
                    TemplateCard(
                        template = template,
                        onToggle = { viewModel.toggleEnabled(template.id) },
                        onEdit = { editing = template },
                        onDelete = { viewModel.deleteTemplate(template.id) },
                    )
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { creating = true },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text("新增每日") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )
    }

    if (creating) {
        TemplateEditorDialog(
            template = null,
            onDismiss = { creating = false },
            onSave = {
                viewModel.saveTemplate(null, it)
                creating = false
            },
        )
    }
    editing?.let { template ->
        TemplateEditorDialog(
            template = template,
            onDismiss = { editing = null },
            onSave = {
                viewModel.saveTemplate(template.id, it)
                editing = null
            },
        )
    }
}

@Composable
private fun TemplateCard(
    template: DailyPlanTemplate,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(template.title, fontWeight = FontWeight.SemiBold)
                val detail = buildList {
                    template.defaultTime?.let { add(it.toString()) }
                    template.durationMinutes?.let { add("$it 分钟") }
                    add("${priorityText(template.priority)}优先级")
                }.joinToString(" · ")
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                template.note?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            }
            Switch(checked = template.enabled, onCheckedChange = { onToggle() })
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "编辑")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除")
            }
        }
    }
}
