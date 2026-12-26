package com.apps.voicetoaction.parser

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParsedAction
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class RuleBasedParserTitleTest {
    // Tuesday 22 Dec 2026, 10:00
    private val context = ParseContext(LocalDateTime(2026, 12, 22, 10, 0), "Asia/Jakarta")

    private suspend fun parse(text: String) = RuleBasedParser().parse(text, context).action

    @Test fun jangan_lupa_isStrippedFromTitle() = runTest {
        assertEquals(
            ParsedAction.Reminder("Beli kado", LocalDateTime(2026, 12, 24, 16, 0)),
            parse("jangan lupa ingetin beli kado lusa jam 4 sore"),
        )
    }

    @Test fun elongatedFillerIsStrippedFromTitle() = runTest {
        assertEquals(
            ParsedAction.Reminder("Transfer uang", LocalDateTime(2026, 12, 23, 9, 0)),
            parse("ingetin yaa transfer uang besok jam 9 pagi"),
        )
    }

    @Test fun periodWordInTitleIsKeptWhenTimeHasItsOwnPeriod() = runTest {
        assertEquals(
            ParsedAction.Reminder("Makan malam", LocalDateTime(2026, 12, 22, 19, 30)),
            parse("ingetin makan malam jam 7.30 malam"),
        )
    }

    @Test fun sameWordBeforeAndAfterTimeKeepsTitleWord() = runTest {
        assertEquals(
            ParsedAction.Reminder("Makan siang", LocalDateTime(2026, 12, 23, 12, 0)),
            parse("ingetin makan siang besok jam 12 siang"),
        )
    }

    @Test fun leadingPeriodWordStillRemovedWhenItIsTheTime() = runTest {
        assertEquals(
            ParsedAction.Reminder("Bangun", LocalDateTime(2026, 12, 24, 4, 0)),
            parse("bangunin gue lusa subuh jam 4"),
        )
    }

    @Test fun trailingPeriodWordIsRemovedFromTitle() = runTest {
        assertEquals(
            ParsedAction.Reminder("Sahur", LocalDateTime(2026, 12, 23, 3, 0)),
            parse("ingetin sahur besok jam 3 subuh"),
        )
    }
}
