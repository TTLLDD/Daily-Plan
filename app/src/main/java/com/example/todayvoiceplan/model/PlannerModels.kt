package com.example.todayvoiceplan.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class Priority {
    HIGH,
    NORMAL,
    LOW,
}

enum class TaskStatus {
    PENDING,
    COMPLETED,
    SKIPPED,
    CARRIED_OVER,
}

enum class SourceType {
    ONCE,
    DAILY_TEMPLATE,
    WEEKLY_GOAL,
    VOICE,
}

enum class GoalStatus {
    ACTIVE,
    COMPLETED,
    FAILED,
    ARCHIVED,
}

data class TaskDraft(
    val title: String,
    val date: LocalDate,
    val startTime: LocalTime?,
    val durationMinutes: Int?,
    val priority: Priority,
    val note: String?,
)

data class DailyTemplateDraft(
    val title: String,
    val defaultTime: LocalTime?,
    val durationMinutes: Int?,
    val priority: Priority,
    val enabled: Boolean,
    val note: String?,
)

data class WeeklyGoalDraft(
    val title: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val targetAmount: Double,
    val unit: String,
    val priority: Priority,
    val note: String?,
)

interface DateTimeProvider {
    fun today(): LocalDate
    fun now(): LocalDateTime
}

object SystemDateTimeProvider : DateTimeProvider {
    override fun today(): LocalDate = LocalDate.now()
    override fun now(): LocalDateTime = LocalDateTime.now()
}

