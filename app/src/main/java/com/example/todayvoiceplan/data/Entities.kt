package com.example.todayvoiceplan.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.todayvoiceplan.model.GoalStatus
import com.example.todayvoiceplan.model.Priority
import com.example.todayvoiceplan.model.SourceType
import com.example.todayvoiceplan.model.TaskStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Entity(
    tableName = "task_instances",
    indices = [Index(value = ["date", "sourceType", "sourceId"], unique = true)],
)
data class TaskInstance(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val date: LocalDate,
    val startTime: LocalTime?,
    val endTime: LocalTime?,
    val durationMinutes: Int?,
    val priority: Priority,
    val status: TaskStatus,
    val sortOrder: Int,
    val sourceType: SourceType,
    val sourceId: Long?,
    val note: String?,
    val completedAt: LocalDateTime?,
    val createdAt: LocalDateTime,
    val carryOverFromTaskId: Long?,
    val isCarriedOver: Boolean,
    val carryOverCount: Int,
)

@Entity(tableName = "daily_plan_templates")
data class DailyPlanTemplate(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val defaultTime: LocalTime?,
    val durationMinutes: Int?,
    val priority: Priority,
    val enabled: Boolean,
    val note: String?,
    val createdAt: LocalDateTime,
)

@Entity(tableName = "weekly_goals")
data class WeeklyGoal(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val targetAmount: Double,
    val unit: String,
    val priority: Priority,
    val status: GoalStatus,
    val note: String?,
    val createdAt: LocalDateTime,
)

@Entity(
    tableName = "goal_progress",
    indices = [Index(value = ["goalId", "date"], unique = true)],
)
data class GoalProgress(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val goalId: Long,
    val date: LocalDate,
    val amount: Double,
    val note: String?,
    val createdAt: LocalDateTime,
)

@Entity(tableName = "day_states")
data class DayState(
    @PrimaryKey
    val date: LocalDate,
    val carryOverPromptHandled: Boolean = false,
    val userSorted: Boolean = false,
)

