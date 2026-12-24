package com.apps.voicetoaction.domain

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ActionValidatorTest {
    private val now = LocalDateTime(2026, 12, 22, 10, 0)
    private val future = LocalDateTime(2026, 12, 23, 17, 0)

    private fun validate(
        title: String,
        at: LocalDateTime = future,
    ) = ActionValidator.validate(ParsedAction.Reminder(title, at), now)

    private fun errorsOf(result: ValidationResult) = assertIs<ValidationResult.Invalid>(result).errors

    @Test fun validReminderPasses() {
        val result = assertIs<ValidationResult.Valid>(validate("Buy water jug"))
        assertEquals(ParsedAction.Reminder("Buy water jug", future), result.action)
    }

    @Test fun titleIsTrimmed() {
        val result = assertIs<ValidationResult.Valid>(validate("  Beli galon  "))
        assertEquals("Beli galon", result.action.title)
    }

    @Test fun blankTitleIsRejected() = assertEquals(listOf(ValidationError.EMPTY_TITLE), errorsOf(validate("   ")))

    @Test fun emptyTitleIsRejected() = assertEquals(listOf(ValidationError.EMPTY_TITLE), errorsOf(validate("")))

    @Test fun titleOfExactlyMaxLengthIsValid() {
        assertIs<ValidationResult.Valid>(validate("a".repeat(ActionValidator.MAX_TITLE_LENGTH)))
    }

    @Test fun titleLongerThanMaxIsRejected() =
        assertEquals(
            listOf(ValidationError.TITLE_TOO_LONG),
            errorsOf(validate("a".repeat(ActionValidator.MAX_TITLE_LENGTH + 1))),
        )

    @Test fun trailingSpacesDoNotCountTowardsLength() {
        assertIs<ValidationResult.Valid>(validate("a".repeat(ActionValidator.MAX_TITLE_LENGTH) + "   "))
    }

    @Test fun timeInThePastIsRejected() =
        assertEquals(
            listOf(ValidationError.TIME_IN_PAST),
            errorsOf(validate("Beli galon", LocalDateTime(2026, 12, 22, 9, 59))),
        )

    @Test fun timeEqualToNowIsRejected() = assertEquals(listOf(ValidationError.TIME_IN_PAST), errorsOf(validate("Beli galon", now)))

    @Test fun oneMinuteInTheFutureIsValid() {
        assertIs<ValidationResult.Valid>(validate("Beli galon", LocalDateTime(2026, 12, 22, 10, 1)))
    }

    @Test fun allViolationsAreReportedTogether() =
        assertEquals(
            listOf(ValidationError.EMPTY_TITLE, ValidationError.TIME_IN_PAST),
            errorsOf(validate("", LocalDateTime(2026, 12, 21, 8, 0))),
        )
}
