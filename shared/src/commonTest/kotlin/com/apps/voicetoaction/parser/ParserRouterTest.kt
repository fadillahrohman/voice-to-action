package com.apps.voicetoaction.parser

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseResult
import com.apps.voicetoaction.domain.ParseSource
import com.apps.voicetoaction.domain.ParsedAction
import com.apps.voicetoaction.domain.UtteranceParser
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ParserRouterTest {
    private val context = ParseContext(LocalDateTime(2026, 12, 22, 10, 0), "Asia/Jakarta")
    private val reminder = ParsedAction.Reminder("Beli galon", LocalDateTime(2026, 12, 23, 17, 0))
    private val text = "ingetin beli galon besok jam 5 sore"

    private class FakeParser(private val respond: suspend () -> ParseResult) : UtteranceParser {
        var calls = 0
            private set

        override suspend fun parse(text: String, context: ParseContext): ParseResult {
            calls++
            return respond()
        }
    }

    private fun fakeRuleBased(
        action: ParsedAction = reminder,
        confidence: Double = 0.9,
    ) = FakeParser { ParseResult(action, confidence, ParseSource.RULE_BASED) }

    private fun fakeCloud() =
        FakeParser { ParseResult(reminder, 0.95, ParseSource.CLOUD_LLM) }

    private fun failingCloud(error: Throwable) = FakeParser { throw error }

    // --- OFFLINE_ONLY ---

    @Test fun offlineOnlyNeverCallsCloud() = runTest {
        val cloud = fakeCloud()
        val router = ParserRouter(fakeRuleBased(ParsedAction.Unsupported, 0.0), cloud, { ParserMode.OFFLINE_ONLY })

        val result = router.parse(text, context)

        assertEquals(ParseSource.RULE_BASED, result.source)
        assertEquals(0, cloud.calls)
    }

    // --- AUTO ---

    @Test fun autoKeepsConfidentLocalResult() = runTest {
        val cloud = fakeCloud()
        val result = ParserRouter(fakeRuleBased(confidence = 0.9), cloud).parse(text, context)

        assertEquals(ParseSource.RULE_BASED, result.source)
        assertEquals(0, cloud.calls)
    }

    @Test fun autoEscalatesUnsupportedToCloud() = runTest {
        val cloud = fakeCloud()
        val router = ParserRouter(fakeRuleBased(ParsedAction.Unsupported, 0.0), cloud)

        val result = router.parse(text, context)

        assertEquals(ParseSource.CLOUD_LLM, result.source)
        assertEquals(1, cloud.calls)
    }

    @Test fun autoEscalatesLowConfidenceToCloud() = runTest {
        val cloud = fakeCloud()
        val clarification = ParsedAction.NeedsClarification("Kapan perlu diingatkan?")
        val router = ParserRouter(fakeRuleBased(clarification, 0.4), cloud)

        val result = router.parse(text, context)

        assertEquals(ParseSource.CLOUD_LLM, result.source)
    }

    @Test fun autoDoesNotEscalateLegitimateClarification() = runTest {
        val cloud = fakeCloud()
        val clarification = ParsedAction.NeedsClarification("Jam 5 pagi atau sore?")
        val router = ParserRouter(fakeRuleBased(clarification, 0.7), cloud)

        val result = router.parse(text, context)

        assertEquals(clarification, result.action)
        assertEquals(0, cloud.calls)
    }

    @Test fun confidenceExactlyAtThresholdStaysLocal() = runTest {
        val cloud = fakeCloud()
        val router = ParserRouter(fakeRuleBased(reminder, 0.5), cloud)

        router.parse(text, context)

        assertEquals(0, cloud.calls)
    }

    @Test fun confidenceJustBelowThresholdEscalates() = runTest {
        val cloud = fakeCloud()
        val router = ParserRouter(fakeRuleBased(reminder, 0.49), cloud)

        router.parse(text, context)

        assertEquals(1, cloud.calls)
    }

    @Test fun autoWithoutCloudReturnsLocalResult() = runTest {
        val router = ParserRouter(fakeRuleBased(ParsedAction.Unsupported, 0.0), cloud = null)

        val result = router.parse(text, context)

        assertEquals(ParsedAction.Unsupported, result.action)
        assertEquals(ParseSource.RULE_BASED, result.source)
    }

    @Test fun autoFallsBackToLocalWhenCloudFails() = runTest {
        val local = fakeRuleBased(ParsedAction.Unsupported, 0.0)
        val cloud = failingCloud(IllegalStateException("network down"))

        val result = ParserRouter(local, cloud).parse(text, context)

        assertEquals(ParsedAction.Unsupported, result.action)
        assertEquals(ParseSource.RULE_BASED, result.source)
        assertEquals(1, cloud.calls)
    }

    @Test fun cancellationIsNotSwallowed() = runTest {
        val local = fakeRuleBased(ParsedAction.Unsupported, 0.0)
        val cloud = failingCloud(CancellationException("cancelled"))
        val router = ParserRouter(local, cloud)

        assertFailsWith<CancellationException> { router.parse(text, context) }
    }

    // --- CLOUD_ONLY ---

    @Test fun cloudOnlyUsesCloudWithoutCallingLocal() = runTest {
        val local = fakeRuleBased()
        val cloud = fakeCloud()

        val result = ParserRouter(local, cloud, { ParserMode.CLOUD_ONLY }).parse(text, context)

        assertEquals(ParseSource.CLOUD_LLM, result.source)
        assertEquals(0, local.calls)
    }

    @Test fun cloudOnlyWithoutCloudFallsBackToLocal() = runTest {
        val router = ParserRouter(fakeRuleBased(), cloud = null, modeProvider = { ParserMode.CLOUD_ONLY })

        val result = router.parse(text, context)

        assertEquals(ParseSource.RULE_BASED, result.source)
    }

    @Test fun cloudOnlyFallsBackToLocalWhenCloudFails() = runTest {
        val cloud = failingCloud(IllegalStateException("timeout"))
        val router = ParserRouter(fakeRuleBased(), cloud, { ParserMode.CLOUD_ONLY })

        val result = router.parse(text, context)

        assertEquals(ParseSource.RULE_BASED, result.source)
    }

    // --- Mode changes at runtime ---

    @Test fun modeIsReadOnEveryParseCall() = runTest {
        val cloud = fakeCloud()
        var mode = ParserMode.OFFLINE_ONLY
        val router = ParserRouter(fakeRuleBased(), cloud, { mode })

        router.parse(text, context)
        assertEquals(0, cloud.calls)

        mode = ParserMode.CLOUD_ONLY
        router.parse(text, context)
        assertEquals(1, cloud.calls)
    }
}
