package com.example.todayvoiceplan

import com.example.todayvoiceplan.model.Priority
import com.example.todayvoiceplan.model.VoiceDraftItem
import com.example.todayvoiceplan.parser.VoiceTaskParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class VoiceTaskParserTest {
    private val today = LocalDate.of(2026, 5, 27)
    private val parser = VoiceTaskParser(today)

    @Test
    fun parsesMultipleTasksAndAppliesPriorityInstruction() {
        val result = parser.parse("今天上午写文档一小时，下午三点去银行，晚上运动半小时，优先写文档")
        val tasks = result.items.filterIsInstance<VoiceDraftItem.TaskItem>()

        assertEquals(3, tasks.size)
        val document = tasks.first { it.draft.title == "写文档" }.draft
        val bank = tasks.first { it.draft.title == "去银行" }.draft
        val sport = tasks.first { it.draft.title == "运动" }.draft
        assertEquals(Priority.HIGH, document.priority)
        assertEquals(LocalTime.of(9, 0), document.startTime)
        assertEquals(60, document.durationMinutes)
        assertEquals(LocalTime.of(15, 0), bank.startTime)
        assertEquals(LocalTime.of(19, 0), sport.startTime)
        assertEquals(30, sport.durationMinutes)
    }

    @Test
    fun parsesFutureTaskDailyTemplateAndWeeklyGoals() {
        val result = parser.parse("明天九点写总结，每天早上八点喝水，本周背100个单词，下周跑步15公里")
        val task = result.items.filterIsInstance<VoiceDraftItem.TaskItem>().single()
        val template = result.items.filterIsInstance<VoiceDraftItem.TemplateItem>().single()
        val goals = result.items.filterIsInstance<VoiceDraftItem.GoalItem>()

        assertEquals(today.plusDays(1), task.draft.date)
        assertEquals(LocalTime.of(9, 0), task.draft.startTime)
        assertEquals("喝水", template.draft.title)
        assertEquals(LocalTime.of(8, 0), template.draft.defaultTime)
        assertEquals(2, goals.size)
        assertTrue(goals.any { it.draft.title == "背单词" && it.draft.startDate == LocalDate.of(2026, 5, 25) })
        assertTrue(goals.any { it.draft.title == "跑步" && it.draft.startDate == LocalDate.of(2026, 6, 1) })
    }
}

