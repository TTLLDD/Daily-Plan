package com.example.todayvoiceplan.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.todayvoiceplan.model.GoalStatus
import com.example.todayvoiceplan.model.SourceType
import com.example.todayvoiceplan.model.TaskStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface PlanDao {
    @Query("SELECT * FROM task_instances WHERE date = :date ORDER BY sortOrder, id")
    fun observeTasks(date: LocalDate): Flow<List<TaskInstance>>

    @Query("SELECT * FROM task_instances WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC, sortOrder, id")
    fun observeTasksBetween(startDate: LocalDate, endDate: LocalDate): Flow<List<TaskInstance>>

    @Query("SELECT * FROM task_instances WHERE id = :id")
    suspend fun getTask(id: Long): TaskInstance?

    @Query("SELECT * FROM task_instances WHERE date = :date AND status = :status AND sourceType IN (:sourceTypes) ORDER BY sortOrder, id")
    suspend fun getTasksEligibleForCarryOver(
        date: LocalDate,
        status: TaskStatus,
        sourceTypes: List<SourceType>,
    ): List<TaskInstance>

    @Query("SELECT MAX(sortOrder) FROM task_instances WHERE date = :date")
    suspend fun maxSortOrder(date: LocalDate): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTask(task: TaskInstance): Long

    @Update
    suspend fun updateTask(task: TaskInstance)

    @Delete
    suspend fun deleteTask(task: TaskInstance)

    @Query("UPDATE task_instances SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int)

    @Query("SELECT * FROM daily_plan_templates ORDER BY enabled DESC, createdAt, id")
    fun observeDailyTemplates(): Flow<List<DailyPlanTemplate>>

    @Query("SELECT * FROM daily_plan_templates WHERE enabled = 1 ORDER BY createdAt, id")
    suspend fun enabledDailyTemplates(): List<DailyPlanTemplate>

    @Query("SELECT * FROM daily_plan_templates WHERE id = :id")
    suspend fun getDailyTemplate(id: Long): DailyPlanTemplate?

    @Insert
    suspend fun insertDailyTemplate(template: DailyPlanTemplate): Long

    @Update
    suspend fun updateDailyTemplate(template: DailyPlanTemplate)

    @Delete
    suspend fun deleteDailyTemplate(template: DailyPlanTemplate)

    @Query("SELECT * FROM weekly_goals ORDER BY startDate DESC, createdAt DESC")
    fun observeWeeklyGoals(): Flow<List<WeeklyGoal>>

    @Query("SELECT * FROM weekly_goals ORDER BY startDate DESC, createdAt DESC")
    suspend fun activeAndFinishedGoals(): List<WeeklyGoal>

    @Query("SELECT * FROM weekly_goals WHERE id = :id")
    suspend fun getWeeklyGoal(id: Long): WeeklyGoal?

    @Insert
    suspend fun insertWeeklyGoal(goal: WeeklyGoal): Long

    @Update
    suspend fun updateWeeklyGoal(goal: WeeklyGoal)

    @Query("UPDATE weekly_goals SET status = :status WHERE id = :id")
    suspend fun updateWeeklyGoalStatus(id: Long, status: GoalStatus)

    @Query("SELECT * FROM goal_progress ORDER BY date, id")
    fun observeGoalProgress(): Flow<List<GoalProgress>>

    @Query("SELECT * FROM goal_progress WHERE goalId = :goalId")
    suspend fun goalProgress(goalId: Long): List<GoalProgress>

    @Query("SELECT * FROM goal_progress WHERE goalId = :goalId AND date = :date LIMIT 1")
    suspend fun getGoalProgress(goalId: Long, date: LocalDate): GoalProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoalProgress(progress: GoalProgress): Long

    @Query("SELECT * FROM day_states WHERE date = :date")
    fun observeDayState(date: LocalDate): Flow<DayState?>

    @Query("SELECT * FROM day_states WHERE date = :date")
    suspend fun getDayState(date: LocalDate): DayState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayState(dayState: DayState)
}
