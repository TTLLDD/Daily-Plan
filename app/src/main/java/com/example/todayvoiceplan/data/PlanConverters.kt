package com.example.todayvoiceplan.data

import androidx.room.TypeConverter
import com.example.todayvoiceplan.model.GoalStatus
import com.example.todayvoiceplan.model.Priority
import com.example.todayvoiceplan.model.SourceType
import com.example.todayvoiceplan.model.TaskStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PlanConverters {
    @TypeConverter
    fun localDateToString(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun localTimeToString(value: LocalTime?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalTime(value: String?): LocalTime? = value?.let(LocalTime::parse)

    @TypeConverter
    fun localDateTimeToString(value: LocalDateTime?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalDateTime(value: String?): LocalDateTime? = value?.let(LocalDateTime::parse)

    @TypeConverter
    fun priorityToString(value: Priority?): String? = value?.name

    @TypeConverter
    fun stringToPriority(value: String?): Priority? = value?.let(Priority::valueOf)

    @TypeConverter
    fun taskStatusToString(value: TaskStatus?): String? = value?.name

    @TypeConverter
    fun stringToTaskStatus(value: String?): TaskStatus? = value?.let(TaskStatus::valueOf)

    @TypeConverter
    fun sourceTypeToString(value: SourceType?): String? = value?.name

    @TypeConverter
    fun stringToSourceType(value: String?): SourceType? = value?.let(SourceType::valueOf)

    @TypeConverter
    fun goalStatusToString(value: GoalStatus?): String? = value?.name

    @TypeConverter
    fun stringToGoalStatus(value: String?): GoalStatus? = value?.let(GoalStatus::valueOf)
}

