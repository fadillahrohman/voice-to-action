package com.apps.voicetoaction.llm

import com.apps.voicetoaction.domain.ActionValidator
import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseResult
import com.apps.voicetoaction.domain.ParseSource
import com.apps.voicetoaction.domain.ParsedAction
import com.apps.voicetoaction.domain.UtteranceParser
import com.apps.voicetoaction.domain.ValidationError
import com.apps.voicetoaction.domain.ValidationResult
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.coroutines.cancellation.CancellationException

/** Thrown when the cloud parser cannot produce a usable result. Never contains the API key. */
class CloudParseException(
    message: String,
    val retryable: Boolean = false,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Parses an utterance with the Claude Messages API. Build the [client] with
 * [createCloudHttpClient] in production; tests pass a client backed by MockEngine.
 */
class CloudLlmParser(
    private val client: HttpClient,
    private val apiKey: String,
    private val model: String = DEFAULT_MODEL,
    private val baseUrl: String = DEFAULT_BASE_URL,
) : UtteranceParser {

    override suspend fun parse(text: String, context: ParseContext): ParseResult {
        var lastError: Exception? = null
        repeat(MAX_ATTEMPTS) {
            try {
                return attempt(text, context)
            } catch (e: CancellationException) {
                throw e // never swallow coroutine cancellation
            } catch (e: CloudParseException) {
                if (!e.retryable) throw e
                lastError = e
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw CloudParseException(
            "Cloud parsing failed after $MAX_ATTEMPTS attempts",
            retryable = false,
            cause = lastError,
        )
    }

    private suspend fun attempt(text: String, context: ParseContext): ParseResult {
        val request = MessagesRequest(
            model = model,
            maxTokens = MAX_TOKENS,
            system = PromptBuilder.system(context),
            messages = listOf(ChatMessage(role = "user", content = text)),
        )

        val response = client.post("$baseUrl/v1/messages") {
            header("x-api-key", apiKey)
            header("anthropic-version", API_VERSION)
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(MessagesRequest.serializer(), request))
        }
        val body = response.bodyAsText()

        if (!response.status.isSuccess()) {
            val code = response.status.value
            throw CloudParseException(
                "Cloud request failed with HTTP $code",
                retryable = code == 429 || code >= 500,
            )
        }

        val envelope = json.decodeFromString(MessagesResponse.serializer(), body)
        val modelText = envelope.content
            .filter { it.type == "text" }
            .joinToString("") { it.text.orEmpty() }
        val jsonText = extractJson(modelText)
            ?: throw CloudParseException("No JSON object in model output", retryable = true)

        val action = json.decodeFromString(LlmAction.serializer(), jsonText)
        return toResult(action, context)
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

    @Serializable
    private data class MessagesRequest(
        val model: String,
        @SerialName("max_tokens") val maxTokens: Int,
        val system: String,
        val messages: List<ChatMessage>,
    )

    @Serializable
    private data class ChatMessage(val role: String, val content: String)

    @Serializable
    private data class MessagesResponse(val content: List<ContentBlock> = emptyList())

    @Serializable
    private data class ContentBlock(val type: String = "", val text: String? = null)

    @Serializable
    private data class LlmAction(
        val intent: String? = null,
        val title: String? = null,
        val datetime: String? = null,
        @SerialName("time_is_ambiguous") val timeIsAmbiguous: Boolean = false,
        @SerialName("clarification_question") val clarificationQuestion: String? = null,
        val confidence: Double? = null,
    )

    companion object {
        // Check the current model ids in the Claude docs and adjust if needed
        const val DEFAULT_MODEL = "claude-haiku-5-5"
        const val DEFAULT_BASE_URL = "https://api.anthropic.com"
        private const val API_VERSION = "2023-06-01"
        private const val MAX_ATTEMPTS = 2
        private const val MAX_TOKENS = 300
        private const val INTENT_REMINDER = "create_reminder"
        private const val DEFAULT_CONFIDENCE = 0.5

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
