package com.example.todayvoiceplan.model

sealed interface VoiceDraftItem {
    val id: String
    val originalText: String
    val needsConfirmation: Boolean

    data class TaskItem(
        override val id: String,
        override val originalText: String,
        override val needsConfirmation: Boolean,
        val draft: TaskDraft,
    ) : VoiceDraftItem

    data class TemplateItem(
        override val id: String,
        override val originalText: String,
        override val needsConfirmation: Boolean,
        val draft: DailyTemplateDraft,
    ) : VoiceDraftItem

    data class GoalItem(
        override val id: String,
        override val originalText: String,
        override val needsConfirmation: Boolean,
        val draft: WeeklyGoalDraft,
    ) : VoiceDraftItem
}

data class VoiceParseResult(
    val rawText: String,
    val items: List<VoiceDraftItem>,
)

