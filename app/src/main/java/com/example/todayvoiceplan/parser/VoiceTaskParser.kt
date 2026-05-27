package com.example.todayvoiceplan.parser

import com.example.todayvoiceplan.model.DailyTemplateDraft
import com.example.todayvoiceplan.model.Priority
import com.example.todayvoiceplan.model.TaskDraft
import com.example.todayvoiceplan.model.VoiceDraftItem
import com.example.todayvoiceplan.model.VoiceParseResult
import com.example.todayvoiceplan.model.WeeklyGoalDraft
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

class VoiceTaskParser(private val today: LocalDate) {
    private val splitPattern = Regex("""[，。；、,;]+|然后|还有|另外|顺便|并且|(?<!优)再""")
    private val explicitTimePattern =
        Regex("""(早上|上午|中午|下午|晚上)?\s*([零一二两三四五六七八九十百\d]{1,3})\s*点(?:\s*(半|[零一二两三四五六七八九十百\d]{1,3})\s*分?)?""")
    private val colonTimePattern = Regex("""(?<!\d)(\d{1,2})\s*[:：]\s*(\d{1,2})(?!\d)""")
    private val durationPattern =
        Regex("""半小时|([零一二两三四五六七八九十百\d]+)\s*小时|([零一二两三四五六七八九十百\d]+)\s*分钟""")
    private val amountPattern =
        Regex("""([零一二两三四五六七八九十百\d]+(?:\.\d+)?)\s*(个|公里|小时|页|次|分钟)""")
    private val highPriorityPattern = Regex("""优先|重要|必须|尽快""")
    private val dailyPattern = Regex("""以后每天|每天|每日""")
    private val weeklyPattern = Regex("""本周|这周|下周|一周|周目标""")

    fun parse(text: String): VoiceParseResult {
        val fragments = splitPattern.split(text)
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val priorityCandidates = fragments.filter { priorityTarget(it) != null }
        val normalFragments = fragments.filterNot { it in priorityCandidates }
        val parsed = normalFragments.mapIndexed { index, fragment -> parseFragment(fragment, index) }.toMutableList()

        priorityCandidates.forEachIndexed { index, fragment ->
            val target = priorityTarget(fragment).orEmpty()
            val matchIndex = parsed.indexOfFirst { item ->
                item is VoiceDraftItem.TaskItem && normalized(item.draft.title).contains(normalized(target))
            }
            if (matchIndex >= 0) {
                val task = parsed[matchIndex] as VoiceDraftItem.TaskItem
                parsed[matchIndex] = task.copy(draft = task.draft.copy(priority = Priority.HIGH))
            } else {
                parsed += parseFragment(fragment, normalFragments.size + index)
            }
        }
        return VoiceParseResult(rawText = text, items = parsed)
    }

    private fun parseFragment(fragment: String, index: Int): VoiceDraftItem {
        val priority = if (highPriorityPattern.containsMatchIn(fragment) || fragment.startsWith("先")) {
            Priority.HIGH
        } else {
            Priority.NORMAL
        }
        val title = extractTitle(fragment)
        val confirm = title.isBlank()
        val resolvedTitle = title.ifBlank { fragment }
        val id = "voice-$index"

        val amountMatch = amountPattern.find(fragment)
        if (weeklyPattern.containsMatchIn(fragment) && amountMatch != null) {
            val amount = parseAmount(amountMatch.groupValues[1]) ?: 0.0
            val (startDate, endDate) = weekRange(fragment)
            return VoiceDraftItem.GoalItem(
                id = id,
                originalText = fragment,
                needsConfirmation = confirm || amount <= 0,
                draft = WeeklyGoalDraft(
                    title = resolvedTitle,
                    startDate = startDate,
                    endDate = endDate,
                    targetAmount = amount.coerceAtLeast(1.0),
                    unit = amountMatch.groupValues[2],
                    priority = priority,
                    note = null,
                ),
            )
        }

        val time = parseTime(fragment)
        val duration = parseDuration(fragment)
        if (dailyPattern.containsMatchIn(fragment)) {
            return VoiceDraftItem.TemplateItem(
                id = id,
                originalText = fragment,
                needsConfirmation = confirm,
                draft = DailyTemplateDraft(
                    title = resolvedTitle,
                    defaultTime = time,
                    durationMinutes = duration,
                    priority = priority,
                    enabled = true,
                    note = null,
                ),
            )
        }

        return VoiceDraftItem.TaskItem(
            id = id,
            originalText = fragment,
            needsConfirmation = confirm,
            draft = TaskDraft(
                title = resolvedTitle,
                date = parseDate(fragment),
                startTime = time,
                durationMinutes = duration,
                priority = priority,
                note = null,
            ),
        )
    }

    private fun parseDate(fragment: String): LocalDate = when {
        fragment.contains("后天") -> today.plusDays(2)
        fragment.contains("明天") -> today.plusDays(1)
        else -> today
    }

    private fun weekRange(fragment: String): Pair<LocalDate, LocalDate> {
        if (fragment.contains("一周") && !fragment.contains("本周") && !fragment.contains("这周")) {
            return today to today.plusDays(6)
        }
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val start = if (fragment.contains("下周")) monday.plusWeeks(1) else monday
        return start to start.plusDays(6)
    }

    private fun parseTime(fragment: String): LocalTime? {
        colonTimePattern.find(fragment)?.let { match ->
            val hour = match.groupValues[1].toIntOrNull() ?: return@let
            val minute = match.groupValues[2].toIntOrNull() ?: return@let
            if (hour in 0..23 && minute in 0..59) return LocalTime.of(hour, minute)
        }
        explicitTimePattern.find(fragment)?.let { match ->
            val period = match.groupValues[1]
            var hour = parseInt(match.groupValues[2]) ?: return@let
            val minute = if (match.groupValues[3] == "半") 30 else {
                parseInt(match.groupValues[3]).takeIf { match.groupValues[3].isNotBlank() } ?: 0
            }
            if ((period == "下午" || period == "晚上") && hour < 12) hour += 12
            if (period == "中午" && hour < 11) hour += 12
            if (hour in 0..23 && minute in 0..59) return LocalTime.of(hour, minute)
        }
        return when {
            fragment.contains("早上") || fragment.contains("上午") -> LocalTime.of(9, 0)
            fragment.contains("中午") -> LocalTime.of(12, 0)
            fragment.contains("下午") -> LocalTime.of(14, 0)
            fragment.contains("晚上") -> LocalTime.of(19, 0)
            else -> null
        }
    }

    private fun parseDuration(fragment: String): Int? {
        if (fragment.contains("半小时")) return 30
        val match = durationPattern.find(fragment) ?: return null
        return when {
            match.groupValues[1].isNotBlank() -> parseInt(match.groupValues[1])?.times(60)
            match.groupValues[2].isNotBlank() -> parseInt(match.groupValues[2])
            else -> null
        }
    }

    private fun extractTitle(fragment: String): String {
        var title = fragment
        title = title.replace(dailyPattern, "")
            .replace(weeklyPattern, "")
            .replace(Regex("""今天|明天|后天"""), "")
            .replace(explicitTimePattern, "")
            .replace(colonTimePattern, "")
            .replace(Regex("""早上|上午|中午|下午|晚上"""), "")
            .replace(durationPattern, "")
            .replace(highPriorityPattern, "")
            .replace(Regex("""^先"""), "")
        if (weeklyPattern.containsMatchIn(fragment)) {
            title = title.replace(amountPattern, "")
        }
        return title.trim(' ', '，', '。', '；', '、', ',', ';')
    }

    private fun priorityTarget(fragment: String): String? {
        if (!fragment.startsWith("优先") && !fragment.startsWith("先")) return null
        if (fragment.contains("必须") || fragment.contains("时间")) return null
        return fragment.removePrefix("优先").removePrefix("先").trim().takeIf { it.isNotBlank() }
    }

    private fun normalized(text: String): String = text.replace(" ", "").trim()

    private fun parseAmount(text: String): Double? = text.toDoubleOrNull() ?: parseInt(text)?.toDouble()

    private fun parseInt(text: String): Int? {
        if (text.isBlank()) return null
        text.toIntOrNull()?.let { return it }
        val values = mapOf('零' to 0, '一' to 1, '二' to 2, '两' to 2, '三' to 3, '四' to 4, '五' to 5, '六' to 6, '七' to 7, '八' to 8, '九' to 9)
        if (text == "十") return 10
        var total = 0
        var current = 0
        text.forEach { char ->
            when (char) {
                '百' -> {
                    total += (if (current == 0) 1 else current) * 100
                    current = 0
                }
                '十' -> {
                    total += (if (current == 0) 1 else current) * 10
                    current = 0
                }
                else -> current = values[char] ?: return null
            }
        }
        return total + current
    }
}

