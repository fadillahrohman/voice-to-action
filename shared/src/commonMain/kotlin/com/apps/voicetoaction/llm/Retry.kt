package com.apps.voicetoaction.llm

import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException

/** Runs [block] up to [maxAttempts] times, waiting [delayMillis] between attempts. */
internal suspend fun <T> withRetry(
    maxAttempts: Int,
    delayMillis: Long,
    block: suspend () -> T,
): T {
    var lastError: Exception? = null
    repeat(maxAttempts) { attempt ->
        try {
            return block()
        } catch (e: CancellationException) {
            throw e // never swallow coroutine cancellation
        } catch (e: CloudParseException) {
            if (!e.retryable) throw e
            lastError = e
        } catch (e: Exception) {
            lastError = e
        }
        if (attempt < maxAttempts - 1) delay(delayMillis)
    }
    throw CloudParseException(
        "Cloud parsing failed after $maxAttempts attempts",
        retryable = false,
        cause = lastError,
    )
}
