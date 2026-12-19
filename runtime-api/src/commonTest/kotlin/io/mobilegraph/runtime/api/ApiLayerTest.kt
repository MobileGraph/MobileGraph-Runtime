package io.mobilegraph.runtime.api

import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.core.domain.ChatCompletionChunk
import io.mobilegraph.runtime.core.domain.ChatCompletionRequest
import io.mobilegraph.runtime.core.domain.ChatMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ApiLayerTest {
    @Test
    fun testRequestValidatorValidRequest() {
        val validReq =
            ChatCompletionRequest(
                model = "gpt-model",
                messages = listOf(ChatMessage(role = ChatMessage.Role.USER, content = "Hello")),
                temperature = 0.7,
                topP = 1.0,
                maxTokens = 100,
            )
        // Should not throw
        RequestValidator.validate(validReq)
    }

    @Test
    fun testRequestValidatorInvalidInputs() {
        // Blank model
        assertFailsWith<RuntimeException.InvalidRequest> {
            RequestValidator.validate(ChatCompletionRequest(model = "", messages = listOf(ChatMessage(ChatMessage.Role.USER, "hi"))))
        }

        // Empty messages
        assertFailsWith<RuntimeException.InvalidRequest> {
            RequestValidator.validate(ChatCompletionRequest(model = "m", messages = emptyList()))
        }

        // Out-of-range temperature
        assertFailsWith<RuntimeException.InvalidRequest> {
            RequestValidator.validate(
                ChatCompletionRequest(model = "m", messages = listOf(ChatMessage(ChatMessage.Role.USER, "hi")), temperature = 2.5),
            )
        }
    }

    @Test
    fun testErrorMapperStatusCodes() {
        val (code404, _) = ErrorMapper.map(RuntimeException.ModelNotFound("m"))
        assertEquals(404, code404)

        val (code503, _) = ErrorMapper.map(RuntimeException.NoModelLoaded())
        assertEquals(503, code503)

        val (code400, _) = ErrorMapper.map(RuntimeException.InvalidRequest("bad input"))
        assertEquals(400, code400)

        val (code429, _) = ErrorMapper.map(RuntimeException.QueueFull(10))
        assertEquals(429, code429)
    }

    @Test
    fun testSSEFormatter() {
        val chunk =
            ChatCompletionChunk(
                id = "chunk-1",
                created = 1234567890L,
                model = "test-model",
                choices =
                listOf(
                    ChatCompletionChunk.ChunkChoice(
                        index = 0,
                        delta = ChatCompletionChunk.Delta(content = "Hello"),
                    ),
                ),
            )

        val formatted = SSEFormatter.formatChunk(chunk)
        assertTrue(formatted.startsWith("data: "))
        assertTrue(formatted.endsWith("\n\n"))
        assertTrue(formatted.contains("\"content\":\"Hello\""))

        val done = SSEFormatter.formatDone()
        assertEquals("data: [DONE]\n\n", done)
    }
}
