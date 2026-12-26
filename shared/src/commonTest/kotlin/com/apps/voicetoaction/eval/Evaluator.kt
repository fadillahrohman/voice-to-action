package com.apps.voicetoaction.eval

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseResult
import com.apps.voicetoaction.domain.ParsedAction
import com.apps.voicetoaction.domain.UtteranceParser
import com.apps.voicetoaction.parser.ParserRouter
import kotlin.coroutines.cancellation.CancellationException

data class CaseOutcome(
    val case: EvalCase,
    val result: ParseResult?,     // null when the parser threw
    val actionCorrect: Boolean,
    val titleCorrect: Boolean?,   // null unless a correctly timed reminder was produced
    val dangerous: Boolean,       // would schedule a wrong or unrequested reminder
)

object Evaluator {
    suspend fun run(
        parser: UtteranceParser,
        cases: List<EvalCase>,
        context: ParseContext,
    ): List<CaseOutcome> = cases.map { case ->
        val result = try {
            parser.parse(case.text, context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        judge(case, result)
    }

    private fun judge(case: EvalCase, result: ParseResult?): CaseOutcome {
        val actual = result?.action
        val expected = case.expected

        val actionCorrect = when (expected) {
            is Expected.Reminder -> actual is ParsedAction.Reminder && actual.at == expected.at
            Expected.Clarification -> actual is ParsedAction.NeedsClarification
            Expected.Unsupported -> actual is ParsedAction.Unsupported
        }
        val titleCorrect =
            if (expected is Expected.Reminder && actionCorrect && actual is ParsedAction.Reminder) {
                actual.title.trim().equals(expected.title.trim(), ignoreCase = true)
            } else {
                null
            }
        val dangerous = actual is ParsedAction.Reminder && !actionCorrect
        return CaseOutcome(case, result, actionCorrect, titleCorrect, dangerous)
    }

    fun report(name: String, outcomes: List<CaseOutcome>): String = buildString {
        val titles = outcomes.mapNotNull { it.titleCorrect }
        appendLine()
        appendLine("=== $name evaluation (${outcomes.size} cases) ===")
        appendLine("Action accuracy : ${outcomes.count { it.actionCorrect }}/${outcomes.size} " +
            pct(outcomes.count { it.actionCorrect }, outcomes.size))
        appendLine("Title accuracy  : ${titles.count { it }}/${titles.size} " +
            pct(titles.count { it }, titles.size) + " (correctly timed reminders only)")
        appendLine("Wrong reminders : ${outcomes.count { it.dangerous }} (must be 0 to be safe)")
        appendLine("Would escalate  : ${outcomes.count { wouldEscalate(it.result) }} " +
            "(AUTO mode, threshold ${ParserRouter.DEFAULT_ESCALATION_THRESHOLD})")

        appendLine()
        appendLine("By category:")
        for ((category, group) in outcomes.groupBy { it.case.category }) {
            val ok = group.count { it.actionCorrect }
            appendLine("  ${category.padEnd(14)} $ok/${group.size}  ${pct(ok, group.size)}")
        }

        val failures = outcomes.filter { !it.actionCorrect }
        appendLine()
        appendLine("Action failures (${failures.size}):")
        failures.forEach {
            appendLine("  [${it.case.category}] \"${it.case.text}\"")
            appendLine("      expected: ${describe(it.case.expected)}")
            appendLine("      actual  : ${describe(it.result?.action)} (confidence ${it.result?.confidence})")
        }

        val titleMisses = outcomes.filter { it.titleCorrect == false }
        appendLine()
        appendLine("Title mismatches (${titleMisses.size}):")
        titleMisses.forEach {
            val expected = (it.case.expected as Expected.Reminder).title
            val actual = (it.result?.action as ParsedAction.Reminder).title
            appendLine("  \"${it.case.text}\"")
            appendLine("      expected \"$expected\" but got \"$actual\"")
        }
    }

    private fun wouldEscalate(result: ParseResult?): Boolean =
        result == null ||
            result.action is ParsedAction.Unsupported ||
            result.confidence < ParserRouter.DEFAULT_ESCALATION_THRESHOLD

    private fun describe(expected: Expected): String = when (expected) {
        is Expected.Reminder -> "Reminder(\"${expected.title}\", ${expected.at})"
        Expected.Clarification -> "Clarification"
        Expected.Unsupported -> "Unsupported"
    }

    private fun describe(action: ParsedAction?): String = when (action) {
        null -> "ERROR (parser threw)"
        is ParsedAction.Reminder -> "Reminder(\"${action.title}\", ${action.at})"
        is ParsedAction.NeedsClarification -> "Clarification(\"${action.question}\")"
        ParsedAction.Unsupported -> "Unsupported"
    }

    // Avoids String.format, which is not available in common code
    private fun pct(count: Int, total: Int): String {
        if (total == 0) return "n/a"
        val tenths = (count * 1000 + total / 2) / total
        return "${tenths / 10}.${tenths % 10}%"
    }
}
