package com.apps.voicetoaction.eval

import com.apps.voicetoaction.parser.RuleBasedParser
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** Prints a report only. It asserts nothing until the known gaps are fixed. */
class StressEvalTest {
    @Test fun stressReport() = runTest {
        val outcomes = Evaluator.run(RuleBasedParser(), StressSet.cases, EvalSet.context)
        println(Evaluator.report("Rule-based STRESS (probes, not accuracy)", outcomes))
    }
}
