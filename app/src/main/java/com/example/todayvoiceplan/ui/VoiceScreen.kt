package com.example.todayvoiceplan.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.todayvoiceplan.model.VoiceDraftItem
import com.example.todayvoiceplan.speech.OfflineSpeechTranscriber
import com.example.todayvoiceplan.speech.TranscriptionStatus

@Composable
fun VoiceScreen(
    viewModel: VoiceViewModel,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var editingItem by remember { mutableStateOf<VoiceDraftItem?>(null) }
    val transcriber = remember { OfflineSpeechTranscriber(context.applicationContext) }
    val transcription by transcriber.state.collectAsState()

    fun beginRecording() {
        transcriber.startRecording { text ->
            if (text.isBlank()) {
                viewModel.reportVoiceMessage("没有识别到内容，请再试一次或手动输入。")
            } else {
                viewModel.acceptRecognizedText(text)
            }
        }
    }

    val microphonePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            beginRecording()
        } else {
            viewModel.reportVoiceMessage("需要麦克风权限才能进行离线语音录入。")
        }
    }

    fun toggleRecording() {
        if (transcription.status == TranscriptionStatus.RECORDING) {
            transcriber.stopRecording()
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            beginRecording()
        } else {
            microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(transcriber) {
        onDispose { transcriber.close() }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 28.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        item {
            ScreenHeader(
                title = "语音录入",
                subtitle = "本机离线转文字，一次说出多项计划后确认保存",
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = ::toggleRecording,
                    enabled = transcription.status == TranscriptionStatus.READY ||
                        transcription.status == TranscriptionStatus.RECORDING,
                ) {
                    Icon(
                        if (transcription.status == TranscriptionStatus.RECORDING) {
                            Icons.Outlined.Stop
                        } else {
                            Icons.Outlined.Mic
                        },
                        contentDescription = null,
                    )
                    Text(
                        if (transcription.status == TranscriptionStatus.RECORDING) {
                            " 停止录音"
                        } else {
                            " 开始录音"
                        },
                    )
                }
                FilledTonalButton(onClick = { viewModel.parseText() }) {
                    Text("解析文字")
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Text(transcription.message, color = MaterialTheme.colorScheme.primary)
                    if (transcription.liveText.isNotBlank()) {
                        Text("识别中：${transcription.liveText}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = state.recognizedText,
                onValueChange = viewModel::updateText,
                label = { Text("识别文字，也可手动输入") },
                placeholder = { Text("例如：明天下午三点去银行，然后晚上运动半小时") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        state.message?.let { message ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        message,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
        if (state.items.isNotEmpty()) {
            item { SectionTitle("解析结果") }
            items(state.items, key = { it.id }) { item ->
                VoiceDraftCard(
                    item = item,
                    onEdit = { editingItem = item },
                    onDelete = { viewModel.removeItem(item.id) },
                )
            }
            item {
                Button(
                    onClick = viewModel::confirmSave,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("确认保存 ${state.items.size} 项计划")
                }
            }
        } else if (state.recognizedText.isBlank() && state.message == null) {
            item {
                EmptyHint("可以离线语音输入，也可以在上方直接输入文字后解析。")
            }
        }
    }

    when (val item = editingItem) {
        is VoiceDraftItem.TaskItem -> TaskEditorDialog(
            task = null,
            defaultDate = item.draft.date,
            initialDraft = item.draft,
            onDismiss = { editingItem = null },
            onSave = {
                viewModel.updateItem(item.copy(draft = it, needsConfirmation = false))
                editingItem = null
            },
        )
        is VoiceDraftItem.TemplateItem -> TemplateEditorDialog(
            template = null,
            initialDraft = item.draft,
            onDismiss = { editingItem = null },
            onSave = {
                viewModel.updateItem(item.copy(draft = it, needsConfirmation = false))
                editingItem = null
            },
        )
        is VoiceDraftItem.GoalItem -> GoalEditorDialog(
            summary = null,
            today = item.draft.startDate,
            initialDraft = item.draft,
            onDismiss = { editingItem = null },
            onSave = {
                viewModel.updateItem(item.copy(draft = it, needsConfirmation = false))
                editingItem = null
            },
        )
        null -> Unit
    }
}

@Composable
private fun VoiceDraftCard(
    item: VoiceDraftItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f),
            ) {
                val (type, title, detail) = when (item) {
                    is VoiceDraftItem.TaskItem -> Triple(
                        "任务",
                        item.draft.title,
                        listOfNotNull(
                            item.draft.date.toString(),
                            item.draft.startTime?.toString(),
                            item.draft.durationMinutes?.let { "$it 分钟" },
                            "${priorityText(item.draft.priority)}优先级",
                        ).joinToString(" · "),
                    )
                    is VoiceDraftItem.TemplateItem -> Triple(
                        "每日",
                        item.draft.title,
                        listOfNotNull(
                            item.draft.defaultTime?.toString(),
                            item.draft.durationMinutes?.let { "$it 分钟" },
                            "${priorityText(item.draft.priority)}优先级",
                        ).joinToString(" · "),
                    )
                    is VoiceDraftItem.GoalItem -> Triple(
                        "周目标",
                        item.draft.title,
                        "${amountText(item.draft.targetAmount)} ${item.draft.unit} · " +
                            "${item.draft.startDate} 至 ${item.draft.endDate}",
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(type, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    if (item.needsConfirmation) {
                        Text("请确认", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodySmall)
                Text("识别自：${item.originalText}", style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "编辑")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "移除")
            }
        }
    }
}
