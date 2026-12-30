package com.apps.voicetoaction.eval

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseResult
import com.apps.voicetoaction.domain.UtteranceParser
import com.apps.voicetoaction.llm.GeminiParser
import com.apps.voicetoaction.llm.createCloudHttpClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/**
 * Calls the real Gemini API. Skipped unless GEMINI_API_KEY and GEMINI_MODEL are set.
 * Optional: EVAL_LIMIT (number of cases) and EVAL_DELAY_MS (pause between calls).
 */
class GeminiLiveEvalTest {

    @Test
    fun geminiAccuracyReport() {
        val apiKey = System.getenv("GEMINI_API_KEY")
        val model = System.getenv("GEMINI_MODEL")
        if (apiKey.isNullOrBlank() || model.isNullOrBlank()) {
            println("Skipped: set GEMINI_API_KEY and GEMINI_MODEL to run the live evaluation")
            return
        }
        val limit = System.getenv("EVAL_LIMIT")?.toIntOrNull() ?: EvalSet.cases.size
        val pauseMs = System.getenv("EVAL_DELAY_MS")?.toLongOrNull() ?: 4_000L

        val client = createCloudHttpClient()
        try {
            val gemini = GeminiParser(client, apiKey, model)
            // Free tiers have low rate limits, so pace the calls
            val paced = object : UtteranceParser {
                override suspend fun parse(text: String, context: ParseContext): ParseResult {
                    delay(pauseMs)
                    return gemini.parse(text, context)
                }
            }
            val outcomes = runBlocking {
                Evaluator.run(paced, EvalSet.cases.take(limit), EvalSet.context)
            }
            println(Evaluator.report("Gemini ($model)", outcomes))
        } finally {
            client.close()
        }
    }
}
