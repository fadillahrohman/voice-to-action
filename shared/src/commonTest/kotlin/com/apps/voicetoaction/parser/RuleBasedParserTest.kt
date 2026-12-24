package com.apps.voicetoaction.parser

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseSource
import com.apps.voicetoaction.domain.ParsedAction
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RuleBasedParserTest {
    // Tuesday 22 Dec 2026, 10:00
    private val context = ParseContext(
        now = LocalDateTime(2026, 12, 22, 10, 0),
        timeZoneId = "Asia/Jakarta",
    )

    private suspend fun parse(text: String) = RuleBasedParser().parse(text, context)

    @Test fun completeReminderWithRelativeDate() = runTest {
        val result = parse("Ingetin beli galon besok jam 5 sore")
        assertEquals(
            ParsedAction.Reminder("Beli galon", LocalDateTime(2026, 12, 23, 17, 0)),
            result.action,
        )
        assertEquals(0.9, result.confidence)
        assertEquals(ParseSource.RULE_BASED, result.source)
    }

    @Test fun wakeUpRequestFallsBackToDefaultTitle() = runTest {
        val result = parse("Bangunin gue lusa subuh jam 4")
        assertEquals(
            ParsedAction.Reminder("Bangun", LocalDateTime(2026, 12, 24, 4, 0)),
            result.action,
        )
    }

    @Test fun weekdayWithTime() = runTest {
        val result = parse("Ingetin kirim laporan Jumat jam 3 sore")
        assertEquals(
            ParsedAction.Reminder("Kirim laporan", LocalDateTime(2026, 12, 25, 15, 0)),
            result.action,
        )
    }

    @Test fun politeWordsAndPronounsAreStrippedFromTitle() = runTest {
        val result = parse("Tolong ingetin aku buat telepon ibu besok jam 10 pagi")
        assertEquals(
            ParsedAction.Reminder("Telepon ibu", LocalDateTime(2026, 12, 23, 10, 0)),
            result.action,
        )
    }

    @Test fun timeOnlyLaterTodayUsesToday() = runTest {
        val result = parse("Ingetin minum obat jam 8 malam")
        assertEquals(
            ParsedAction.Reminder("Minum obat", LocalDateTime(2026, 12, 22, 20, 0)),
            result.action,
        )
        assertEquals(0.8, result.confidence)
    }

    @Test fun timeOnlyAlreadyPassedRollsToTomorrowWithLowerConfidence() = runTest {
        val result = parse("Ingetin minum obat jam 9 pagi")
        assertEquals(
            ParsedAction.Reminder("Minum obat", LocalDateTime(2026, 12, 23, 9, 0)),
            result.action,
        )
        assertEquals(0.6, result.confidence)
    }

    @Test fun ambiguousHourAsksForClarification() = runTest {
        val result = parse("Ingetin telepon ibu jam 5")
        val action = assertIs<ParsedAction.NeedsClarification>(result.action)
        assertEquals("Jam 5 pagi atau sore?", action.question)
    }

    @Test fun ambiguousHourWithMinutesKeepsMinutesInQuestion() = runTest {
        val result = parse("Ingetin telepon ibu jam 5.30")
        val action = assertIs<ParsedAction.NeedsClarification>(result.action)
        assertEquals("Jam 5.30 pagi atau sore?", action.question)
    }

    @Test fun dateWithoutTimeAsksForTime() = runTest {
        val result = parse("Ingetin bayar listrik tanggal 25")
        val action = assertIs<ParsedAction.NeedsClarification>(result.action)
        assertEquals("Jam berapa?", action.question)
    }

    @Test fun explicitTimeInThePastAsksForClarification() = runTest {
        val result = parse("Ingetin rapat 22 desember jam 5 pagi")
        val action = assertIs<ParsedAction.NeedsClarification>(result.action)
        assertTrue("lewat" in action.question)
    }

    @Test fun missingTitleAsksWhatToRemind() = runTest {
        val result = parse("Ingetin besok jam 5 sore")
        val action = assertIs<ParsedAction.NeedsClarification>(result.action)
        assertEquals("Mau diingatkan tentang apa?", action.question)
    }

    @Test fun noDateAndNoTimeHasLowConfidence() = runTest {
        val result = parse("Ingetin beli galon")
        assertIs<ParsedAction.NeedsClarification>(result.action)
        assertEquals(0.4, result.confidence)
    }

    @Test fun nonCommandIsUnsupported() = runTest {
        val result = parse("Cuaca besok gimana?")
        assertEquals(ParsedAction.Unsupported, result.action)
        assertEquals(0.0, result.confidence)
    }
}
