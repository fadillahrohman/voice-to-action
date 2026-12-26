package com.apps.voicetoaction.llm

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseResult
import com.apps.voicetoaction.domain.UtteranceParser
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Parses an utterance with the Claude Messages API. Build the [client] with
 * [createCloudHttpClient] in production; tests pass a client backed by MockEngine.
 */
class CloudLlmParser(
    private val client: HttpClient,
    private val apiKey: String,
    private val model: String = DEFAULT_MODEL,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val retryDelayMillis: Long = 1_000L,
) : UtteranceParser {

    override suspend fun parse(text: String, context: ParseContext): ParseResult =
        withRetry(MAX_ATTEMPTS, retryDelayMillis) { attempt(text, context) }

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
        return LlmOutput.parse(modelText, context)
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

    companion object {
        // Check the current model ids in the Claude docs and adjust if needed
        const val DEFAULT_MODEL = "claude-haiku-5-5"
        const val DEFAULT_BASE_URL = "https://api.anthropic.com"
        private const val API_VERSION = "2023-06-01"
        private const val MAX_ATTEMPTS = 2
        private const val MAX_TOKENS = 300

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
