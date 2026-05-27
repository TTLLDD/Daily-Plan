package com.example.todayvoiceplan.data

import androidx.room.withTransaction
import com.example.todayvoiceplan.model.DailyTemplateDraft
import com.example.todayvoiceplan.model.DateTimeProvider
import com.example.todayvoiceplan.model.DayHistorySummary
import com.example.todayvoiceplan.model.GoalStatus
import com.example.todayvoiceplan.model.GoalSummary
import com.example.todayvoiceplan.model.HistorySnapshot
import com.example.todayvoiceplan.model.PlannerRules
import com.example.todayvoiceplan.model.SourceType
import com.example.todayvoiceplan.model.SystemDateTimeProvider
import com.example.todayvoiceplan.model.TaskDraft
import com.example.todayvoiceplan.model.TaskStatus
import com.example.todayvoiceplan.model.VoiceDraftItem
import com.example.todayvoiceplan.model.WeeklyGoalDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class PlanRepository(
    private val database: PlanDatabase,
    val clock: DateTimeProvider = SystemDateTimeProvider,
) {
    private val dao = database.planDao()

    fun observeTasks(date: LocalDate): Flow<List<TaskInstance>> = dao.observeTasks(date)

    fun observeDayState(date: LocalDate): Flow<DayState> =
        dao.observeDayState(date).map { it ?: DayState(date) }

    fun observeDailyTemplates(): Flow<List<DailyPlanTemplate>> = dao.observeDailyTemplates()

    fun observeGoalSummaries(referenceDate: LocalDate): Flow<List<GoalSummary>> =
        combine(dao.observeWeeklyGoals(), dao.observeGoalProgress()) { goals, progress ->
            goals.map { PlannerRules.summarizeGoal(it, progress, referenceDate) }
        }

    fun observeHistory(referenceDate: LocalDate): Flow<HistorySnapshot> {
        val startDate = referenceDate.minusDays(6)
        return combine(
            dao.observeTasksBetween(startDate, referenceDate),
            observeGoalSummaries(referenceDate),
        ) { tasks, goals ->
            val days = (0L..6L).map { offset ->
                val date = referenceDate.minusDays(offset)
                val dailyTasks = tasks.filter { it.date == date }
                val templateTasks = dailyTasks.filter { it.sourceType == SourceType.DAILY_TEMPLATE }
                DayHistorySummary(
                    date = date,
                    tasks = dailyTasks,
                    completedCount = dailyTasks.count { it.status == TaskStatus.COMPLETED },
                    pendingCount = dailyTasks.count { it.status == TaskStatus.PENDING },
                    skippedCount = dailyTasks.count { it.status == TaskStatus.SKIPPED },
                    carriedCount = dailyTasks.count { it.status == TaskStatus.CARRIED_OVER },
                    dailyCompletedCount = templateTasks.count { it.status == TaskStatus.COMPLETED },
                    dailyTotalCount = templateTasks.size,
                )
            }
            HistorySnapshot(days = days, goals = goals)
        }
    }

    suspend fun preparePlanningDate(date: LocalDate = clock.today()) {
        database.withTransaction {
            if (!date.isBefore(clock.today())) {
                generateDailyTasks(date)
            }
            refreshGoalStatuses(clock.today())
        }
    }

    suspend fun prepareToday(date: LocalDate = clock.today()) = preparePlanningDate(date)

    private suspend fun generateDailyTasks(date: LocalDate) {
        var order = (dao.maxSortOrder(date) ?: 0) + 10
        dao.enabledDailyTemplates().forEach { template ->
            dao.insertTask(
                TaskInstance(
                    title = template.title,
                    date = date,
                    startTime = template.defaultTime,
                    endTime = template.durationMinutes?.let { duration ->
                        template.defaultTime?.plusMinutes(duration.toLong())
                    },
                    durationMinutes = template.durationMinutes,
                    priority = template.priority,
                    status = TaskStatus.PENDING,
                    sortOrder = order,
                    sourceType = SourceType.DAILY_TEMPLATE,
                    sourceId = template.id,
                    note = template.note,
                    completedAt = null,
                    createdAt = clock.now(),
                    carryOverFromTaskId = null,
                    isCarriedOver = false,
                    carryOverCount = 0,
                ),
            )
            order += 10
        }
    }

    suspend fun saveTask(taskId: Long?, draft: TaskDraft) {
        require(draft.title.isNotBlank())
        database.withTransaction {
            val existing = taskId?.let { dao.getTask(it) }
            if (existing == null) {
                dao.insertTask(
                    TaskInstance(
                        title = draft.title.trim(),
                        date = draft.date,
                        startTime = draft.startTime,
                        endTime = draft.durationMinutes?.let { duration ->
                            draft.startTime?.plusMinutes(duration.toLong())
                        },
                        durationMinutes = draft.durationMinutes,
                        priority = draft.priority,
                        status = TaskStatus.PENDING,
                        sortOrder = nextOrder(draft.date),
                        sourceType = SourceType.ONCE,
                        sourceId = null,
                        note = draft.note?.trim()?.takeIf { it.isNotEmpty() },
                        completedAt = null,
                        createdAt = clock.now(),
                        carryOverFromTaskId = null,
                        isCarriedOver = false,
                        carryOverCount = 0,
                    ),
                )
            } else {
                val targetDate = if (existing.sourceType == SourceType.DAILY_TEMPLATE) {
                    existing.date
                } else {
                    draft.date
                }
                dao.updateTask(
                    existing.copy(
                        title = draft.title.trim(),
                        date = targetDate,
                        startTime = draft.startTime,
                        endTime = draft.durationMinutes?.let { duration ->
                            draft.startTime?.plusMinutes(duration.toLong())
                        },
                        durationMinutes = draft.durationMinutes,
                        priority = draft.priority,
                        note = draft.note?.trim()?.takeIf { it.isNotEmpty() },
                        sortOrder = if (targetDate == existing.date) existing.sortOrder else nextOrder(targetDate),
                    ),
                )
            }
        }
    }

    suspend fun saveVoiceDrafts(items: List<VoiceDraftItem>) {
        database.withTransaction {
            items.forEach { item ->
                when (item) {
                    is VoiceDraftItem.TaskItem -> {
                        val draft = item.draft
                        if (draft.title.isBlank()) return@forEach
                        dao.insertTask(
                            TaskInstance(
                                title = draft.title.trim(),
                                date = draft.date,
                                startTime = draft.startTime,
                                endTime = draft.durationMinutes?.let { duration ->
                                    draft.startTime?.plusMinutes(duration.toLong())
                                },
                                durationMinutes = draft.durationMinutes,
                                priority = draft.priority,
                                status = TaskStatus.PENDING,
                                sortOrder = nextOrder(draft.date),
                                sourceType = SourceType.VOICE,
                                sourceId = null,
                                note = draft.note?.trim()?.takeIf { it.isNotEmpty() },
                                completedAt = null,
                                createdAt = clock.now(),
                                carryOverFromTaskId = null,
                                isCarriedOver = false,
                                carryOverCount = 0,
                            ),
                        )
                    }
                    is VoiceDraftItem.TemplateItem -> {
                        val draft = item.draft
                        if (draft.title.isBlank()) return@forEach
                        dao.insertDailyTemplate(
                            DailyPlanTemplate(
                                title = draft.title.trim(),
                                defaultTime = draft.defaultTime,
                                durationMinutes = draft.durationMinutes,
                                priority = draft.priority,
                                enabled = draft.enabled,
                                note = draft.note?.trim()?.takeIf { it.isNotEmpty() },
                                createdAt = clock.now(),
                            ),
                        )
                    }
                    is VoiceDraftItem.GoalItem -> {
                        val draft = item.draft
                        if (
                            draft.title.isBlank() ||
                            draft.unit.isBlank() ||
                            draft.targetAmount <= 0 ||
                            draft.endDate.isBefore(draft.startDate)
                        ) {
                            return@forEach
                        }
                        dao.insertWeeklyGoal(
                            WeeklyGoal(
                                title = draft.title.trim(),
                                startDate = draft.startDate,
                                endDate = draft.endDate,
                                targetAmount = draft.targetAmount,
                                unit = draft.unit.trim(),
                                priority = draft.priority,
                                status = GoalStatus.ACTIVE,
                                note = draft.note?.trim()?.takeIf { it.isNotEmpty() },
                                createdAt = clock.now(),
                            ),
                        )
                    }
                }
            }
            refreshGoalStatuses(clock.today())
        }
    }

    suspend fun toggleCompleted(taskId: Long) {
        database.withTransaction {
            val task = dao.getTask(taskId) ?: return@withTransaction
            when (task.status) {
                TaskStatus.PENDING -> dao.updateTask(
                    task.copy(status = TaskStatus.COMPLETED, completedAt = clock.now()),
                )
                TaskStatus.COMPLETED -> dao.updateTask(
                    task.copy(status = TaskStatus.PENDING, completedAt = null),
                )
                else -> Unit
            }
        }
    }

    suspend fun skipTask(taskId: Long) {
        database.withTransaction {
            val task = dao.getTask(taskId) ?: return@withTransaction
            if (task.status == TaskStatus.PENDING) {
                dao.updateTask(task.copy(status = TaskStatus.SKIPPED, completedAt = null))
            }
        }
    }

    suspend fun deleteTask(taskId: Long) {
        database.withTransaction {
            val task = dao.getTask(taskId) ?: return@withTransaction
            if (task.sourceType == SourceType.DAILY_TEMPLATE) {
                dao.updateTask(task.copy(status = TaskStatus.SKIPPED, completedAt = null))
            } else {
                dao.deleteTask(task)
            }
        }
    }

    suspend fun reorderTasks(date: LocalDate, orderedTasks: List<TaskInstance>) {
        database.withTransaction {
            orderedTasks.forEachIndexed { index, task ->
                dao.updateSortOrder(task.id, (index + 1) * 10)
            }
            val state = dao.getDayState(date) ?: DayState(date)
            dao.upsertDayState(state.copy(userSorted = true))
        }
    }

    suspend fun carryOverTask(taskId: Long) {
        database.withTransaction {
            val task = dao.getTask(taskId) ?: return@withTransaction
            if (PlannerRules.canCarryOver(task)) {
                carryOver(task, task.date.plusDays(1))
            }
        }
    }

    suspend fun pendingCarryOverPrompt(today: LocalDate = clock.today()): List<TaskInstance> {
        val state = dao.getDayState(today)
        if (state?.carryOverPromptHandled == true) return emptyList()
        return dao.getTasksEligibleForCarryOver(
            date = today.minusDays(1),
            status = TaskStatus.PENDING,
            sourceTypes = listOf(SourceType.ONCE, SourceType.VOICE),
        )
    }

    suspend fun resolveCarryOverPrompt(today: LocalDate, selectedTaskIds: Set<Long>) {
        database.withTransaction {
            dao.getTasksEligibleForCarryOver(
                date = today.minusDays(1),
                status = TaskStatus.PENDING,
                sourceTypes = listOf(SourceType.ONCE, SourceType.VOICE),
            ).filter { it.id in selectedTaskIds }.forEach { carryOver(it, today) }
            val state = dao.getDayState(today) ?: DayState(today)
            dao.upsertDayState(state.copy(carryOverPromptHandled = true))
        }
    }

    private suspend fun carryOver(task: TaskInstance, targetDate: LocalDate) {
        dao.updateTask(task.copy(status = TaskStatus.CARRIED_OVER, completedAt = null))
        dao.insertTask(
            task.copy(
                id = 0,
                date = targetDate,
                status = TaskStatus.PENDING,
                sortOrder = nextOrder(targetDate),
                sourceId = null,
                completedAt = null,
                createdAt = clock.now(),
                carryOverFromTaskId = task.id,
                isCarriedOver = true,
                carryOverCount = task.carryOverCount + 1,
            ),
        )
    }

    suspend fun saveDailyTemplate(id: Long?, draft: DailyTemplateDraft) {
        require(draft.title.isNotBlank())
        database.withTransaction {
            val existing = id?.let { dao.getDailyTemplate(it) }
            val template = DailyPlanTemplate(
                id = existing?.id ?: 0,
                title = draft.title.trim(),
                defaultTime = draft.defaultTime,
                durationMinutes = draft.durationMinutes,
                priority = draft.priority,
                enabled = draft.enabled,
                note = draft.note?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = existing?.createdAt ?: clock.now(),
            )
            if (existing == null) dao.insertDailyTemplate(template) else dao.updateDailyTemplate(template)
        }
    }

    suspend fun toggleDailyTemplate(id: Long) {
        database.withTransaction {
            dao.getDailyTemplate(id)?.let { dao.updateDailyTemplate(it.copy(enabled = !it.enabled)) }
        }
    }

    suspend fun deleteDailyTemplate(id: Long) {
        database.withTransaction {
            dao.getDailyTemplate(id)?.let { dao.deleteDailyTemplate(it) }
        }
    }

    suspend fun saveWeeklyGoal(id: Long?, draft: WeeklyGoalDraft) {
        require(draft.title.isNotBlank() && draft.unit.isNotBlank() && draft.targetAmount > 0)
        require(!draft.endDate.isBefore(draft.startDate))
        database.withTransaction {
            val existing = id?.let { dao.getWeeklyGoal(it) }
            val goal = WeeklyGoal(
                id = existing?.id ?: 0,
                title = draft.title.trim(),
                startDate = draft.startDate,
                endDate = draft.endDate,
                targetAmount = draft.targetAmount,
                unit = draft.unit.trim(),
                priority = draft.priority,
                status = if (existing?.status == GoalStatus.ARCHIVED) GoalStatus.ARCHIVED else GoalStatus.ACTIVE,
                note = draft.note?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = existing?.createdAt ?: clock.now(),
            )
            if (existing == null) dao.insertWeeklyGoal(goal) else dao.updateWeeklyGoal(goal)
            refreshGoalStatuses(clock.today())
        }
    }

    suspend fun recordGoalProgress(
        goalId: Long,
        date: LocalDate,
        amount: Double,
        note: String?,
    ) {
        require(amount >= 0)
        database.withTransaction {
            val existing = dao.getGoalProgress(goalId, date)
            dao.upsertGoalProgress(
                GoalProgress(
                    id = existing?.id ?: 0,
                    goalId = goalId,
                    date = date,
                    amount = amount,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    createdAt = existing?.createdAt ?: clock.now(),
                ),
            )
            refreshGoalStatuses(clock.today())
        }
    }

    suspend fun archiveGoal(goalId: Long) {
        database.withTransaction {
            dao.updateWeeklyGoalStatus(goalId, GoalStatus.ARCHIVED)
        }
    }

    suspend fun refreshGoalStatuses(referenceDate: LocalDate = clock.today()) {
        // This method is called from transactions; direct snapshots keep status persistence deterministic.
        val snapshots = mutableListOf<WeeklyGoal>()
        dao.activeAndFinishedGoals().forEach { snapshots += it }
        snapshots.filter { it.status != GoalStatus.ARCHIVED }.forEach { goal ->
            val summary = PlannerRules.summarizeGoal(goal, dao.goalProgress(goal.id), referenceDate)
            if (summary.resolvedStatus != goal.status) {
                dao.updateWeeklyGoalStatus(goal.id, summary.resolvedStatus)
            }
        }
    }

    private suspend fun nextOrder(date: LocalDate): Int = (dao.maxSortOrder(date) ?: 0) + 10
}
