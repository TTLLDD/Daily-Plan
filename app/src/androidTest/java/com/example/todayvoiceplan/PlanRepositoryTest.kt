package com.example.todayvoiceplan

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.todayvoiceplan.data.PlanDatabase
import com.example.todayvoiceplan.data.PlanRepository
import com.example.todayvoiceplan.model.DailyTemplateDraft
import com.example.todayvoiceplan.model.DateTimeProvider
import com.example.todayvoiceplan.model.Priority
import com.example.todayvoiceplan.model.SourceType
import com.example.todayvoiceplan.model.TaskDraft
import com.example.todayvoiceplan.model.TaskStatus
import com.example.todayvoiceplan.model.VoiceDraftItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class PlanRepositoryTest {
    private val today = LocalDate.of(2026, 5, 27)
    private lateinit var database: PlanDatabase
    private lateinit var repository: PlanRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PlanDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = PlanRepository(database, FixedClock(today))
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun enabledTemplateOnlyGeneratesOneTaskForTheDay() = runTest {
        repository.saveDailyTemplate(
            null,
            DailyTemplateDraft(
                title = "喝水",
                defaultTime = null,
                durationMinutes = null,
                priority = Priority.NORMAL,
                enabled = true,
                note = null,
            ),
        )

        repository.prepareToday(today)
        repository.prepareToday(today)

        val tasks = database.planDao().observeTasks(today).first()
        assertEquals(1, tasks.size)
        assertEquals(SourceType.DAILY_TEMPLATE, tasks.single().sourceType)
    }

    @Test
    fun futurePlanGeneratesTemplatesButPastBrowseDoesNot() = runTest {
        repository.saveDailyTemplate(
            null,
            DailyTemplateDraft("复盘", null, null, Priority.NORMAL, true, null),
        )

        repository.preparePlanningDate(today.minusDays(1))
        repository.preparePlanningDate(today.plusDays(1))
        repository.preparePlanningDate(today.plusDays(1))

        assertTrue(database.planDao().observeTasks(today.minusDays(1)).first().isEmpty())
        assertEquals(1, database.planDao().observeTasks(today.plusDays(1)).first().size)
    }

    @Test
    fun carryOverPreservesOriginalRecordAndCreatesTomorrowInstance() = runTest {
        repository.saveTask(
            null,
            TaskDraft("整理房间", today, null, null, Priority.NORMAL, null),
        )
        val original = database.planDao().observeTasks(today).first().single()

        repository.carryOverTask(original.id)

        val yesterdayTask = database.planDao().observeTasks(today).first().single()
        val tomorrowTask = database.planDao().observeTasks(today.plusDays(1)).first().single()
        assertEquals(TaskStatus.CARRIED_OVER, yesterdayTask.status)
        assertEquals(original.id, tomorrowTask.carryOverFromTaskId)
        assertEquals(1, tomorrowTask.carryOverCount)
        assertTrue(tomorrowTask.isCarriedOver)
    }

    @Test
    fun decliningPromptStopsItAppearingAgainThatDay() = runTest {
        repository.saveTask(
            null,
            TaskDraft("写文档", today.minusDays(1), null, null, Priority.HIGH, null),
        )

        assertEquals(1, repository.pendingCarryOverPrompt(today).size)
        repository.resolveCarryOverPrompt(today, emptySet())

        assertTrue(repository.pendingCarryOverPrompt(today).isEmpty())
    }

    @Test
    fun confirmedVoiceTaskIsStoredWithVoiceSource() = runTest {
        repository.saveVoiceDrafts(
            listOf(
                VoiceDraftItem.TaskItem(
                    id = "voice-1",
                    originalText = "明天写总结",
                    needsConfirmation = false,
                    draft = TaskDraft("写总结", today.plusDays(1), null, null, Priority.NORMAL, null),
                ),
            ),
        )

        val task = database.planDao().observeTasks(today.plusDays(1)).first().single()
        assertEquals(SourceType.VOICE, task.sourceType)
    }

    private class FixedClock(private val date: LocalDate) : DateTimeProvider {
        override fun today(): LocalDate = date
        override fun now(): LocalDateTime = date.atTime(8, 0)
    }
}
