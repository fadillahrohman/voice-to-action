package com.apps.voice_to_action.domain

enum class ParseSource { RULE_BASED, CLOUD_LLM }

data class ParseResult(
    val action: ParsedAction,
    val confidence: Double,
    val source: ParseSource,
)

interface UtteranceParser {
    suspend fun parse(
        text: String,
        context: ParseContext,
    ): ParseResult
}
