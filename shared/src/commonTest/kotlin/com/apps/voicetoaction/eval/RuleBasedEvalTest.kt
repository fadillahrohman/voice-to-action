package com.apps.voicetoaction.eval

import com.apps.voicetoaction.parser.RuleBasedParser
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Regression suite: every case must pass and no wrong reminder may ever be produced. */
class RuleBasedEvalTest {

    @Test fun evalSetIsWellFormed() {
        assertEquals(100, EvalSet.cases.size)
        assertEquals(EvalSet.cases.size, EvalSet.cases.map { it.text }.toSet().size)
    }

    @Test fun ruleBasedPassesEveryRegressionCase() = runTest {
        val outcomes = Evaluator.run(RuleBasedParser(), EvalSet.cases, EvalSet.context)
        println(Evaluator.report("Rule-based", outcomes))

        assertEquals(0, outcomes.count { it.dangerous }, "A wrong reminder was produced")
        assertEquals(outcomes.size, outcomes.count { it.actionCorrect }, "Some cases regressed")
        assertTrue(outcomes.none { it.titleCorrect == false }, "Some titles regressed")
    }
}
