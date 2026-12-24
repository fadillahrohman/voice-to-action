package com.apps.voicetoaction.domain

import kotlinx.datetime.LocalDateTime

enum class ValidationError { EMPTY_TITLE, TITLE_TOO_LONG, TIME_IN_PAST }

sealed interface ValidationResult {
    /** The action is safe to show or schedule. The title is already trimmed. */
    data class Valid(val action: ParsedAction.Reminder) : ValidationResult

    data class Invalid(val errors: List<ValidationError>) : ValidationResult
}

object ActionValidator {
    const val MAX_TITLE_LENGTH = 100

    fun validate(action: ParsedAction.Reminder, now: LocalDateTime): ValidationResult {
        val title = action.title.trim()
        val errors = buildList {
            if (title.isEmpty()) add(ValidationError.EMPTY_TITLE)
            if (title.length > MAX_TITLE_LENGTH) add(ValidationError.TITLE_TOO_LONG)
            if (action.at <= now) add(ValidationError.TIME_IN_PAST)
        }
        return if (errors.isEmpty()) {
            ValidationResult.Valid(action.copy(title = title))
        } else {
            ValidationResult.Invalid(errors)
        }
    }
}
