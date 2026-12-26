package com.apps.voicetoaction.llm

import com.apps.voicetoaction.domain.ActionValidator
import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseResult
import com.apps.voicetoaction.domain.ParseSource
import com.apps.voicetoaction.domain.ParsedAction
import com.apps.voicetoaction.domain.ValidationError
import com.apps.voicetoaction.domain.ValidationResult
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class LlmAction(
    val intent: String? = null,
    val title: String? = null,
    val datetime: String? = null,
    @SerialName("time_is_ambiguous") val timeIsAmbiguous: Boolean = false,
    @SerialName("clarification_question") val clarificationQuestion: String? = null,
    val confidence: Double? = null,
)

/** Turns the text a model produced into a validated [ParseResult], whatever the provider. */
internal object LlmOutput {
    private const val INTENT_REMINDER = "create_reminder"
    private const val DEFAULT_CONFIDENCE = 0.5

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(modelText: String, context: ParseContext): ParseResult {
        val jsonText = extractJson(modelText)
            ?: throw CloudParseException("No JSON object in model output", retryable = true)
        val dto = try {
            json.decodeFromString(LlmAction.serializer(), jsonText)
        } catch (e: IllegalArgumentException) {
            throw CloudParseException("Model output does not match the schema", retryable = true, cause = e)
        }
        return toResult(dto, context)
    }

    // Tolerates code fences or a sentence before/after the JSON object
    private fun extractJson(raw: String): String? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start in 0 until end) raw.substring(start, end + 1) else null
    }

    private fun toResult(dto: LlmAction, context: ParseContext): ParseResult {
        val confidence = (dto.confidence ?: DEFAULT_CONFIDENCE).coerceIn(0.0, 1.0)
        val action: ParsedAction = when {
            dto.intent != INTENT_REMINDER -> ParsedAction.Unsupported
            dto.timeIsAmbiguous -> ParsedAction.NeedsClarification(
                dto.clarificationQuestion?.takeIf { it.isNotBlank() } ?: "Bisa diperjelas waktunya?",
            )
            else -> reminderOrClarification(dto, context)
        }
        return ParseResult(action, confidence, ParseSource.CLOUD_LLM)
    }

    // Model output is never trusted: it always goes through ActionValidator
    private fun reminderOrClarification(dto: LlmAction, context: ParseContext): ParsedAction {
        val at = dto.datetime
            ?.let { runCatching { LocalDateTime.parse(it.trim()) }.getOrNull() }
            ?: return ParsedAction.NeedsClarification(
                dto.clarificationQuestion?.takeIf { it.isNotBlank() } ?: "Kapan perlu diingatkan?",
            )

        val reminder = ParsedAction.Reminder(dto.title.orEmpty(), at)
        return when (val validation = ActionValidator.validate(reminder, context.now)) {
            is ValidationResult.Valid -> validation.action
            is ValidationResult.Invalid -> ParsedAction.NeedsClarification(questionFor(validation.errors))
        }
    }

    private fun questionFor(errors: List<ValidationError>): String = when {
        ValidationError.EMPTY_TITLE in errors -> "Mau diingatkan tentang apa?"
        ValidationError.TIME_IN_PAST in errors -> "Waktu tersebut sudah lewat. Mau diingatkan kapan?"
        else -> "Judulnya terlalu panjang. Bisa diringkas?"
    }
}
