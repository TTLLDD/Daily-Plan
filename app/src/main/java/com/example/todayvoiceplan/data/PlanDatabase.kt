package com.example.todayvoiceplan.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        TaskInstance::class,
        DailyPlanTemplate::class,
        WeeklyGoal::class,
        GoalProgress::class,
        DayState::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(PlanConverters::class)
abstract class PlanDatabase : RoomDatabase() {
    abstract fun planDao(): PlanDao

    companion object {
        @Volatile
        private var instance: PlanDatabase? = null

        fun getInstance(context: Context): PlanDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlanDatabase::class.java,
                    "today_plan.db",
                ).build().also { instance = it }
            }
    }
}

