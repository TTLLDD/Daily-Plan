package com.example.todayvoiceplan

import com.example.todayvoiceplan.data.GoalProgress
import com.example.todayvoiceplan.data.TaskInstance
import com.example.todayvoiceplan.data.WeeklyGoal
import com.example.todayvoiceplan.model.GoalStatus
import com.example.todayvoiceplan.model.PlannerRules
import com.example.todayvoiceplan.model.Priority
import com.example.todayvoiceplan.model.SourceType
import com.example.todayvoiceplan.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PlannerRulesTest {
    private val today = LocalDate.of(2026, 5, 27)
    private val now = LocalDateTime.of(2026, 5, 27, 8, 0)

    @Test
    fun suggestionUsesRemainingAmountAndInclusiveRemainingDays() {
        val goal = weeklyGoal(target = 100.0, endDate = today.plusDays(2))
        val summary = PlannerRules.summarizeGoal(
            goal = goal,
            allProgress = listOf(
                GoalProgress(goalId = 1, date = today.minusDays(1), amount = 40.0, note = null, createdAt = now),
            ),
            referenceDate = today,
        )

        assertEquals(20.0, summary.suggestedAmount, 0.001)
        assertEquals(60.0, summary.remainingAmount, 0.001)
        assertEquals(GoalStatus.ACTIVE, summary.resolvedStatus)
    }

    @Test
    fun completedAndExpiredGoalsResolveTheirStatus() {
        val completed = PlannerRules.summarizeGoal(
            weeklyGoal(target = 10.0, endDate = today),
            listOf(GoalProgress(goalId = 1, date = today, amount = 12.0, note = null, createdAt = now)),
            today,
        )
        val failed = PlannerRules.summarizeGoal(
            weeklyGoal(target = 10.0, endDate = today.minusDays(1)),
            emptyList(),
            today,
        )

        assertEquals(GoalStatus.COMPLETED, completed.resolvedStatus)
        assertEquals(1.0, completed.completionRate, 0.001)
        assertEquals(GoalStatus.FAILED, failed.resolvedStatus)
    }

    @Test
    fun carryOverOnlyAllowsPendingTemporaryTasks() {
        assertTrue(PlannerRules.canCarryOver(task(sourceType = SourceType.ONCE)))
        assertTrue(PlannerRules.canCarryOver(task(sourceType = SourceType.VOICE)))
        assertFalse(PlannerRules.canCarryOver(task(sourceType = SourceType.DAILY_TEMPLATE)))
        assertFalse(PlannerRules.canCarryOver(task(status = TaskStatus.COMPLETED)))
    }

    @Test
    fun automaticOrderingPrioritizesFixedTimeThenHighThenCarryOver() {
        val timed = task(id = 1, startTime = LocalTime.of(9, 0), priority = Priority.LOW)
        val high = task(id = 2, priority = Priority.HIGH)
        val carried = task(id = 3, isCarriedOver = true)
        val normal = task(id = 4)

        val ordered = listOf(normal, carried, high, timed).sortedWith(PlannerRules.automaticTaskComparator)

        assertEquals(listOf(1L, 2L, 3L, 4L), ordered.map { it.id })
    }

    private fun weeklyGoal(target: Double, endDate: LocalDate) = WeeklyGoal(
        id = 1,
        title = "背单词",
        startDate = today.minusDays(1),
        endDate = endDate,
        targetAmount = target,
        unit = "个",
        priority = Priority.NORMAL,
        status = GoalStatus.ACTIVE,
        note = null,
        createdAt = now,
    )

    private fun task(
        id: Long = 1,
        status: TaskStatus = TaskStatus.PENDING,
        sourceType: SourceType = SourceType.ONCE,
        startTime: LocalTime? = null,
        priority: Priority = Priority.NORMAL,
        isCarriedOver: Boolean = false,
    ) = TaskInstance(
        id = id,
        title = "任务",
        date = today,
        startTime = startTime,
        endTime = null,
        durationMinutes = null,
        priority = priority,
        status = status,
        sortOrder = id.toInt(),
        sourceType = sourceType,
        sourceId = null,
        note = null,
        completedAt = null,
        createdAt = now,
        carryOverFromTaskId = null,
        isCarriedOver = isCarriedOver,
        carryOverCount = if (isCarriedOver) 1 else 0,
    )
}

