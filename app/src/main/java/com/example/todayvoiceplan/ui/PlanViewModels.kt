package com.example.todayvoiceplan.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.todayvoiceplan.data.DailyPlanTemplate
import com.example.todayvoiceplan.data.DayState
import com.example.todayvoiceplan.data.PlanRepository
import com.example.todayvoiceplan.data.TaskInstance
import com.example.todayvoiceplan.model.DailyTemplateDraft
import com.example.todayvoiceplan.model.GoalSummary
import com.example.todayvoiceplan.model.HistorySnapshot
import com.example.todayvoiceplan.model.TaskDraft
import com.example.todayvoiceplan.model.VoiceDraftItem
import com.example.todayvoiceplan.model.VoiceParseResult
import com.example.todayvoiceplan.model.WeeklyGoalDraft
import com.example.todayvoiceplan.parser.VoiceTaskParser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TodayUiState(
    val date: LocalDate,
    val today: LocalDate,
    val tasks: List<TaskInstance> = emptyList(),
    val dayState: DayState = DayState(date),
    val goals: List<GoalSummary> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(private val repository: PlanRepository) : ViewModel() {
    private val selectedDate = MutableStateFlow(repository.clock.today())
    private val promptItems = MutableStateFlow<List<TaskInstance>?>(null)

    val carryOverPrompt: StateFlow<List<TaskInstance>?> = promptItems

    val state: StateFlow<TodayUiState> = selectedDate.flatMapLatest { currentDate ->
        combine(
            repository.observeTasks(currentDate),
            repository.observeDayState(currentDate),
            repository.observeGoalSummaries(currentDate),
        ) { tasks, dayState, goals ->
            TodayUiState(
                date = currentDate,
                today = repository.clock.today(),
                tasks = tasks,
                dayState = dayState,
                goals = goals,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(selectedDate.value, repository.clock.today()),
    )

    init {
        selectDate(repository.clock.today())
    }

    fun refresh() {
        selectDate(selectedDate.value)
    }

    fun selectDate(date: LocalDate) {
        val today = repository.clock.today()
        selectedDate.value = date
        viewModelScope.launch {
            repository.preparePlanningDate(date)
            if (date == today) {
                repository.pendingCarryOverPrompt(today).takeIf { it.isNotEmpty() }?.let {
                    promptItems.value = it
                }
            }
        }
    }

    fun previousDate() = selectDate(selectedDate.value.minusDays(1))

    fun nextDate() = selectDate(selectedDate.value.plusDays(1))

    fun goToToday() = selectDate(repository.clock.today())

    fun saveTask(taskId: Long?, draft: TaskDraft) {
        viewModelScope.launch { repository.saveTask(taskId, draft) }
    }

    fun toggleCompleted(taskId: Long) {
        viewModelScope.launch { repository.toggleCompleted(taskId) }
    }

    fun skipTask(taskId: Long) {
        viewModelScope.launch { repository.skipTask(taskId) }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch { repository.deleteTask(taskId) }
    }

    fun carryOverTask(taskId: Long) {
        viewModelScope.launch { repository.carryOverTask(taskId) }
    }

    fun reorder(orderedTasks: List<TaskInstance>) {
        viewModelScope.launch { repository.reorderTasks(selectedDate.value, orderedTasks) }
    }

    fun recordProgress(goalId: Long, amount: Double, note: String?) {
        viewModelScope.launch {
            repository.recordGoalProgress(goalId, selectedDate.value, amount, note)
        }
    }

    fun resolveCarryOverPrompt(selectedTaskIds: Set<Long>) {
        val today = repository.clock.today()
        viewModelScope.launch {
            repository.resolveCarryOverPrompt(today, selectedTaskIds)
            promptItems.value = null
        }
    }
}

data class VoiceUiState(
    val recognizedText: String = "",
    val items: List<VoiceDraftItem> = emptyList(),
    val message: String? = null,
    val saved: Boolean = false,
)

class VoiceViewModel(private val repository: PlanRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = mutableState

    fun updateText(text: String) {
        mutableState.value = mutableState.value.copy(recognizedText = text, message = null, saved = false)
    }

    fun parseText(text: String = mutableState.value.recognizedText) {
        if (text.isBlank()) {
            mutableState.value = mutableState.value.copy(items = emptyList(), message = "请先说出或输入计划内容")
            return
        }
        val result: VoiceParseResult = VoiceTaskParser(repository.clock.today()).parse(text)
        mutableState.value = VoiceUiState(
            recognizedText = result.rawText,
            items = result.items,
            message = if (result.items.isEmpty()) "没有识别出可保存的计划" else null,
        )
    }

    fun acceptRecognizedText(text: String) {
        updateText(text)
        parseText(text)
    }

    fun reportVoiceMessage(message: String) {
        mutableState.value = mutableState.value.copy(message = message)
    }

    fun updateItem(updated: VoiceDraftItem) {
        mutableState.value = mutableState.value.copy(
            items = mutableState.value.items.map { if (it.id == updated.id) updated else it },
            saved = false,
        )
    }

    fun removeItem(id: String) {
        mutableState.value = mutableState.value.copy(
            items = mutableState.value.items.filterNot { it.id == id },
            saved = false,
        )
    }

    fun confirmSave() {
        val items = mutableState.value.items
        if (items.isEmpty()) return
        viewModelScope.launch {
            repository.saveVoiceDrafts(items)
            mutableState.value = mutableState.value.copy(items = emptyList(), message = "计划已保存", saved = true)
        }
    }
}

class DailyViewModel(private val repository: PlanRepository) : ViewModel() {
    val templates: StateFlow<List<DailyPlanTemplate>> = repository.observeDailyTemplates().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun saveTemplate(id: Long?, draft: DailyTemplateDraft) {
        viewModelScope.launch { repository.saveDailyTemplate(id, draft) }
    }

    fun toggleEnabled(id: Long) {
        viewModelScope.launch { repository.toggleDailyTemplate(id) }
    }

    fun deleteTemplate(id: Long) {
        viewModelScope.launch { repository.deleteDailyTemplate(id) }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class WeeklyViewModel(private val repository: PlanRepository) : ViewModel() {
    private val date = MutableStateFlow(repository.clock.today())
    val today: LocalDate get() = date.value

    val goals: StateFlow<List<GoalSummary>> = date.flatMapLatest(repository::observeGoalSummaries)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    init {
        viewModelScope.launch { repository.refreshGoalStatuses(date.value) }
    }

    fun saveGoal(id: Long?, draft: WeeklyGoalDraft) {
        viewModelScope.launch { repository.saveWeeklyGoal(id, draft) }
    }

    fun recordProgress(goalId: Long, amount: Double, note: String?) {
        viewModelScope.launch {
            repository.recordGoalProgress(goalId, date.value, amount, note)
        }
    }

    fun archive(goalId: Long) {
        viewModelScope.launch { repository.archiveGoal(goalId) }
    }
}

class HistoryViewModel(private val repository: PlanRepository) : ViewModel() {
    val history: StateFlow<HistorySnapshot> =
        repository.observeHistory(repository.clock.today()).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistorySnapshot(emptyList(), emptyList()),
        )
}

class PlanViewModelFactory(private val repository: PlanRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(TodayViewModel::class.java) -> TodayViewModel(repository) as T
        modelClass.isAssignableFrom(VoiceViewModel::class.java) -> VoiceViewModel(repository) as T
        modelClass.isAssignableFrom(DailyViewModel::class.java) -> DailyViewModel(repository) as T
        modelClass.isAssignableFrom(WeeklyViewModel::class.java) -> WeeklyViewModel(repository) as T
        modelClass.isAssignableFrom(HistoryViewModel::class.java) -> HistoryViewModel(repository) as T
        else -> throw IllegalArgumentException("Unknown ViewModel ${modelClass.name}")
    }
}
