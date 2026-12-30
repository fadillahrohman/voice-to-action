package com.apps.voicetoaction.eval

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseResult
import com.apps.voicetoaction.domain.UtteranceParser
import com.apps.voicetoaction.llm.GeminiParser
import com.apps.voicetoaction.llm.createCloudHttpClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test

/**
 * Calls the real Gemini API. Skipped unless GEMINI_API_KEY and GEMINI_MODEL are set.
 * Optional: EVAL_LIMIT (number of cases), EVAL_DELAY_MS (pause between calls),
 * EVAL_TIMEOUT_MS (request timeout).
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
        val timeoutMs = System.getenv("EVAL_TIMEOUT_MS")?.toLongOrNull() ?: 60_000L

        val cases = EvalSet.cases.take(limit)
        val client = createCloudHttpClient(requestTimeoutMs = timeoutMs)
        try {
            val gemini = GeminiParser(client, apiKey, model, retryDelayMillis = 5_000L)
            var counter = 0

            // Free tiers have low rate limits, so pace the calls and show what happens to each
            val observed = object : UtteranceParser {
                override suspend fun parse(text: String, context: ParseContext): ParseResult {
                    delay(pauseMs)
                    val n = ++counter
                    val started = System.currentTimeMillis()
                    return try {
                        gemini.parse(text, context).also {
                            println("[$n/${cases.size}] ok in ${System.currentTimeMillis() - started} ms")
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        println(
                            "[$n/${cases.size}] FAILED after ${System.currentTimeMillis() - started} ms: " +
                                describe(e, apiKey),
                        )
                        throw e
                    }
                }
            }

            val outcomes = runBlocking { Evaluator.run(observed, cases, EvalSet.context) }
            println(Evaluator.report("Gemini ($model)", outcomes))
        } finally {
            client.close()
        }
    }

    // Walks the cause chain; the key is masked defensively even though it is never in messages
    private fun describe(error: Throwable, apiKey: String): String =
        generateSequence(error) { it.cause }
            .joinToString(" <- ") { "${it::class.simpleName}: ${it.message}" }
            .replace(apiKey, "***")
            .take(400)
}
