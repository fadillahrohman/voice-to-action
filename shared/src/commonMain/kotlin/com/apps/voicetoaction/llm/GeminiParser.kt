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
 * Parses an utterance with the Gemini generateContent API.
 *
 * [model] has no default on purpose: model ids and free-tier limits change often, so the
 * caller must pick a current one. The key is sent in a header, never in the URL.
 */
class GeminiParser(
    private val client: HttpClient,
    private val apiKey: String,
    private val model: String,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val retryDelayMillis: Long = 1_000L,
) : UtteranceParser {

    override suspend fun parse(text: String, context: ParseContext): ParseResult =
        withRetry(MAX_ATTEMPTS, retryDelayMillis) { attempt(text, context) }

    private suspend fun attempt(text: String, context: ParseContext): ParseResult {
        val request = GenerateRequest(
            systemInstruction = Content(parts = listOf(Part(PromptBuilder.system(context)))),
            contents = listOf(Content(role = "user", parts = listOf(Part(text)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.0,
                maxOutputTokens = MAX_OUTPUT_TOKENS,
            ),
        )

        val response = client.post("$baseUrl/v1beta/models/$model:generateContent") {
            header("x-goog-api-key", apiKey)
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(GenerateRequest.serializer(), request))
        }
        val body = response.bodyAsText()

        if (!response.status.isSuccess()) {
            val code = response.status.value
            throw CloudParseException(
                "Gemini request failed with HTTP $code",
                retryable = code == 429 || code >= 500,
            )
        }

        val envelope = json.decodeFromString(GenerateResponse.serializer(), body)
        val modelText = envelope.candidates
            .firstOrNull()?.content?.parts
            .orEmpty()
            .joinToString("") { it.text.orEmpty() }
        return LlmOutput.parse(modelText, context)
    }

    @Serializable
    private data class GenerateRequest(
        @SerialName("system_instruction") val systemInstruction: Content,
        val contents: List<Content>,
        val generationConfig: GenerationConfig,
    )

    @Serializable
    private data class GenerationConfig(
        val responseMimeType: String,
        val temperature: Double,
        val maxOutputTokens: Int,
    )

    @Serializable
    private data class Content(val role: String? = null, val parts: List<Part> = emptyList())

    @Serializable
    private data class Part(val text: String? = null)

    @Serializable
    private data class GenerateResponse(val candidates: List<Candidate> = emptyList())

    @Serializable
    private data class Candidate(val content: Content? = null)

    companion object {
        const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com"
        private const val MAX_ATTEMPTS = 2

        // Generous on purpose: some Gemini models spend output tokens on internal reasoning
        private const val MAX_OUTPUT_TOKENS = 1024

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }
    }
}
