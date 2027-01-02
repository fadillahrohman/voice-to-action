package com.apps.voicetoaction.parser

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParsedAction
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class RuleBasedParserVariantTest {
    // Tuesday 22 Dec 2026, 10:00
    private val context = ParseContext(LocalDateTime(2026, 12, 22, 10, 0), "Asia/Jakarta")

    private suspend fun parse(text: String) = RuleBasedParser().parse(text, context).action

    @Test fun malemSpellingIsScheduledForTheEvening() = runTest {
        assertEquals(
            ParsedAction.Reminder("Bayar cicilan", LocalDateTime(2026, 12, 22, 21, 0)),
            parse("ingetin bayar cicilan jam 9 malem"),
        )
    }

    @Test fun pmSuffixIsScheduledForTheEvening() = runTest {
        assertEquals(
            ParsedAction.Reminder("Minum obat", LocalDateTime(2026, 12, 22, 20, 0)),
            parse("ingetin minum obat jam 8 pm"),
        )
    }

    @Test fun periodNextToTheTimeIsUsedWhenTitleHasAnotherPeriodWord() = runTest {
        assertEquals(
            ParsedAction.Reminder("Makan siang", LocalDateTime(2026, 12, 22, 19, 0)),
            parse("ingetin makan siang jam 7 malam"),
        )
    }
}
