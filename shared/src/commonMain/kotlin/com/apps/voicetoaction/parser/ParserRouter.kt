package com.apps.voicetoaction.parser

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseResult
import com.apps.voicetoaction.domain.ParsedAction
import com.apps.voicetoaction.domain.UtteranceParser
import kotlin.coroutines.cancellation.CancellationException

enum class ParserMode { AUTO, CLOUD_ONLY, OFFLINE_ONLY }

/**
 * Chooses between the offline rule-based parser and an optional cloud parser.
 *
 * [cloud] is null when no API key is configured. [modeProvider] is read on every
 * call so a settings change takes effect immediately.
 */
class ParserRouter(
    private val ruleBased: UtteranceParser,
    private val cloud: UtteranceParser?,
    private val modeProvider: () -> ParserMode = { ParserMode.AUTO },
    private val escalationThreshold: Double = DEFAULT_ESCALATION_THRESHOLD,
) : UtteranceParser {

    override suspend fun parse(text: String, context: ParseContext): ParseResult =
        when (modeProvider()) {
            ParserMode.OFFLINE_ONLY -> ruleBased.parse(text, context)
            ParserMode.CLOUD_ONLY -> tryCloud(text, context) ?: ruleBased.parse(text, context)
            ParserMode.AUTO -> parseAuto(text, context)
        }

    private suspend fun parseAuto(text: String, context: ParseContext): ParseResult {
        val local = ruleBased.parse(text, context)
        if (!shouldEscalate(local)) return local
        return tryCloud(text, context) ?: local
    }

    private fun shouldEscalate(result: ParseResult): Boolean =
        result.action is ParsedAction.Unsupported || result.confidence < escalationThreshold

    // Returns null when the cloud is unavailable or failed, so the caller can fall back
    private suspend fun tryCloud(text: String, context: ParseContext): ParseResult? {
        val parser = cloud ?: return null
        return try {
            parser.parse(text, context)
        } catch (e: CancellationException) {
            throw e // never swallow coroutine cancellation
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        const val DEFAULT_ESCALATION_THRESHOLD = 0.5
    }
}
