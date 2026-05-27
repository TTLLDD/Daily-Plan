package com.example.todayvoiceplan.model

import com.example.todayvoiceplan.data.GoalProgress
import com.example.todayvoiceplan.data.TaskInstance
import com.example.todayvoiceplan.data.WeeklyGoal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class GoalSummary(
    val goal: WeeklyGoal,
    val completedAmount: Double,
    val remainingAmount: Double,
    val completionRate: Double,
    val todayAmount: Double,
    val suggestedAmount: Double,
    val resolvedStatus: GoalStatus,
)

data class DayHistorySummary(
    val date: LocalDate,
    val tasks: List<TaskInstance>,
    val completedCount: Int,
    val pendingCount: Int,
    val skippedCount: Int,
    val carriedCount: Int,
    val dailyCompletedCount: Int,
    val dailyTotalCount: Int,
)

data class HistorySnapshot(
    val days: List<DayHistorySummary>,
    val goals: List<GoalSummary>,
)

object PlannerRules {
    val automaticTaskComparator: Comparator<TaskInstance> =
        compareBy<TaskInstance> { automaticRank(it) }
            .thenBy { it.startTime }
            .thenBy { it.sortOrder }
            .thenBy { it.id }

    private fun automaticRank(task: TaskInstance): Int = when {
        task.startTime != null -> 0
        task.priority == Priority.HIGH -> 1
        task.isCarriedOver -> 2
        task.priority == Priority.NORMAL -> 3
        else -> 4
    }

    fun canCarryOver(task: TaskInstance): Boolean =
        task.status == TaskStatus.PENDING &&
            (task.sourceType == SourceType.ONCE || task.sourceType == SourceType.VOICE)

    fun summarizeGoal(
        goal: WeeklyGoal,
        allProgress: List<GoalProgress>,
        referenceDate: LocalDate,
    ): GoalSummary {
        val progress = allProgress.filter {
            it.goalId == goal.id &&
                !it.date.isBefore(goal.startDate) &&
                !it.date.isAfter(goal.endDate)
        }
        val completed = progress.sumOf { it.amount }
        val remaining = (goal.targetAmount - completed).coerceAtLeast(0.0)
        val status = when {
            goal.status == GoalStatus.ARCHIVED -> GoalStatus.ARCHIVED
            completed >= goal.targetAmount -> GoalStatus.COMPLETED
            referenceDate.isAfter(goal.endDate) -> GoalStatus.FAILED
            else -> GoalStatus.ACTIVE
        }
        val todayAmount = progress.firstOrNull { it.date == referenceDate }?.amount ?: 0.0
        val remainingDays = if (
            !referenceDate.isBefore(goal.startDate) &&
            !referenceDate.isAfter(goal.endDate)
        ) {
            ChronoUnit.DAYS.between(referenceDate, goal.endDate).toInt() + 1
        } else {
            0
        }
        val suggestion = if (status == GoalStatus.ACTIVE && remainingDays > 0) {
            remaining / remainingDays
        } else {
            0.0
        }
        return GoalSummary(
            goal = goal,
            completedAmount = completed,
            remainingAmount = remaining,
            completionRate = if (goal.targetAmount == 0.0) 0.0 else {
                (completed / goal.targetAmount).coerceAtMost(1.0)
            },
            todayAmount = todayAmount,
            suggestedAmount = suggestion,
            resolvedStatus = status,
        )
    }

    fun amountText(value: Double): String {
        val formatter = DecimalFormat("0.##").apply {
            roundingMode = RoundingMode.HALF_UP
        }
        return formatter.format(value)
    }
}

