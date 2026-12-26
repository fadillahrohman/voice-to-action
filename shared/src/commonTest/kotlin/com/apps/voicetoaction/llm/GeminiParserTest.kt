package com.apps.voicetoaction.llm

import com.apps.voicetoaction.domain.ParseContext
import com.apps.voicetoaction.domain.ParseSource
import com.apps.voicetoaction.domain.ParsedAction
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GeminiParserTest {
    // Tuesday 22 Dec 2026, 10:00
    private val context = ParseContext(LocalDateTime(2026, 12, 22, 10, 0), "Asia/Jakarta")
    private val text = "ingetin beli galon besok jam 5 sore"

    private data class Reply(val status: HttpStatusCode, val body: String)

    private class Harness(replies: List<Reply>) {
        val requests = mutableListOf<HttpRequestData>()

        val parser = GeminiParser(
            client = HttpClient(
                MockEngine { request ->
                    requests += request
                    val reply = replies[minOf(requests.size - 1, replies.lastIndex)]
                    respond(
                        reply.body,
                        reply.status,
                        headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                },
            ),
            apiKey = "test-key",
            model = "test-model",
        )
    }

    // Builds the Gemini envelope so the model text never needs manual JSON escaping
    private fun envelope(modelText: String): String = buildJsonObject {
        putJsonArray("candidates") {
            addJsonObject {
                putJsonObject("content") {
                    putJsonArray("parts") {
                        addJsonObject { put("text", modelText) }
                    }
                }
            }
        }
    }.toString()

    private fun ok(modelText: String) = Reply(HttpStatusCode.OK, envelope(modelText))

    private val completeReminder =
        """{"intent":"create_reminder","title":"Beli galon","datetime":"2026-12-23T17:00:00","time_is_ambiguous":false,"clarification_question":null,"confidence":0.92}"""

    private fun harness(vararg replies: Reply) = Harness(replies.toList())

    @Test fun parsesCompleteReminder() = runTest {
        val h = harness(ok(completeReminder))

        val result = h.parser.parse(text, context)

        assertEquals(
            ParsedAction.Reminder("Beli galon", LocalDateTime(2026, 12, 23, 17, 0)),
            result.action,
        )
        assertEquals(0.92, result.confidence)
        assertEquals(ParseSource.CLOUD_LLM, result.source)
    }

    @Test fun sendsKeyInHeaderNotInUrl() = runTest {
        val h = harness(ok(completeReminder))

        h.parser.parse(text, context)

        val request = h.requests.single()
        val url = request.url.toString()
        assertEquals("test-key", request.headers["x-goog-api-key"])
        assertFalse("test-key" in url)
        assertTrue("test-model" in url && "generateContent" in url)
    }

    @Test fun sendsSystemPromptUserTextAndJsonMode() = runTest {
        val h = harness(ok(completeReminder))

        h.parser.parse(text, context)

        val body = (h.requests.single().body as TextContent).text
        assertTrue("system_instruction" in body)
        assertTrue("application/json" in body)
        assertTrue("TUESDAY" in body)
        assertTrue("Asia/Jakarta" in body)
        assertTrue("2026-12-22T10:00" in body)
        assertTrue(text in body)
    }

    @Test fun extractsJsonFromCodeFence() = runTest {
        val fence = "\u0060\u0060\u0060"
        val h = harness(ok("${fence}json\n$completeReminder\n$fence"))

        val result = h.parser.parse(text, context)

        assertIs<ParsedAction.Reminder>(result.action)
    }

    @Test fun unknownIntentIsUnsupported() = runTest {
        val h = harness(ok("""{"intent":"unknown","title":null,"datetime":null,"time_is_ambiguous":false,"clarification_question":null,"confidence":0.8}"""))

        val result = h.parser.parse("cuaca besok gimana?", context)

        assertEquals(ParsedAction.Unsupported, result.action)
    }

    @Test fun ambiguousTimeUsesQuestionFromModel() = runTest {
        val h = harness(ok("""{"intent":"create_reminder","title":"Telepon ibu","datetime":null,"time_is_ambiguous":true,"clarification_question":"Jam 5 pagi atau sore?","confidence":0.7}"""))

        val result = h.parser.parse("ingetin telepon ibu jam 5", context)

        assertEquals(ParsedAction.NeedsClarification("Jam 5 pagi atau sore?"), result.action)
    }

    @Test fun datetimeInThePastIsNotTrusted() = runTest {
        val h = harness(ok("""{"intent":"create_reminder","title":"Beli galon","datetime":"2026-12-21T09:00:00","time_is_ambiguous":false,"clarification_question":null,"confidence":0.9}"""))

        val result = h.parser.parse(text, context)

        val action = assertIs<ParsedAction.NeedsClarification>(result.action)
        assertTrue("lewat" in action.question)
    }

    @Test fun retriesOnServerError() = runTest {
        val h = harness(Reply(HttpStatusCode.ServiceUnavailable, "{}"), ok(completeReminder))

        val result = h.parser.parse(text, context)

        assertIs<ParsedAction.Reminder>(result.action)
        assertEquals(2, h.requests.size)
    }

    @Test fun retriesOnRateLimit() = runTest {
        val h = harness(Reply(HttpStatusCode.TooManyRequests, "{}"), ok(completeReminder))

        val result = h.parser.parse(text, context)

        assertIs<ParsedAction.Reminder>(result.action)
        assertEquals(2, h.requests.size)
    }

    @Test fun emptyCandidatesAreRetriedThenFail() = runTest {
        val h = harness(Reply(HttpStatusCode.OK, """{"candidates":[]}"""))

        assertFailsWith<CloudParseException> { h.parser.parse(text, context) }
        assertEquals(2, h.requests.size)
    }

    @Test fun badKeyIsNotRetried() = runTest {
        val h = harness(Reply(HttpStatusCode.Forbidden, "{}"))

        val error = assertFailsWith<CloudParseException> { h.parser.parse(text, context) }

        assertFalse(error.retryable)
        assertEquals(1, h.requests.size)
    }

    @Test fun errorMessageNeverContainsTheApiKey() = runTest {
        val h = harness(Reply(HttpStatusCode.Forbidden, "{}"))

        val error = assertFailsWith<CloudParseException> { h.parser.parse(text, context) }

        assertFalse("test-key" in (error.message ?: ""))
    }
}
