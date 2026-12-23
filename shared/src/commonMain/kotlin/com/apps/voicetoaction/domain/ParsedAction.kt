package com.apps.voicetoaction.domain

import kotlinx.datetime.LocalDateTime

sealed interface ParsedAction {
    data class Reminder(val title: String, val at: LocalDateTime) : ParsedAction
    data class NeedsClarification(val question: String) : ParsedAction
    data object Unsupported : ParsedAction
}
