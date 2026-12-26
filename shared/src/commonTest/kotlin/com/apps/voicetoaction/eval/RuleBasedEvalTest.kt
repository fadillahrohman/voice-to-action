package com.apps.voicetoaction.eval

import com.apps.voicetoaction.parser.RuleBasedParser
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Regression floor: raise it once you know the real number
private const val ACTION_ACCURACY_FLOOR = 0.70

class RuleBasedEvalTest {

    @Test fun evalSetIsWellFormed() {
        assertEquals(100, EvalSet.cases.size)
        assertEquals(EvalSet.cases.size, EvalSet.cases.map { it.text }.toSet().size)
    }

    @Test fun ruleBasedAccuracyReport() = runTest {
        val outcomes = Evaluator.run(RuleBasedParser(), EvalSet.cases, EvalSet.context)
        println(Evaluator.report("Rule-based", outcomes))

        val accuracy = outcomes.count { it.actionCorrect }.toDouble() / outcomes.size
        assertTrue(accuracy >= ACTION_ACCURACY_FLOOR, "Action accuracy dropped to $accuracy")
    }
}
