package io.mobilegraph.runtime.core

import io.mobilegraph.runtime.core.domain.ChatCompletionRequest
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.ErrorResponse
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoreDomainTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    @Test
    fun testChatMessageSerialization() {
        val msg = ChatMessage(role = ChatMessage.Role.USER, content = "Hello world")
        val serialized = json.encodeToString(ChatMessage.serializer(), msg)
        assertTrue(serialized.contains("\"role\":\"user\""))
        assertTrue(serialized.contains("\"content\":\"Hello world\""))

        val deserialized = json.decodeFromString(ChatMessage.serializer(), serialized)
        assertEquals(ChatMessage.Role.USER, deserialized.role)
        assertEquals("Hello world", deserialized.content)
    }

    @Test
    fun testGenerationParamsFromRequest() {
        val request =
            ChatCompletionRequest(
                model = "gpt-model",
                messages = listOf(ChatMessage(role = ChatMessage.Role.USER, content = "Hi")),
                temperature = 0.9,
                topP = 0.95,
                maxTokens = 512,
                stop = listOf("STOP"),
                presencePenalty = 0.5,
                frequencyPenalty = -0.5,
                seed = 42,
            )

        val params = GenerationParams.fromRequest(request)
        assertEquals(0.9, params.temperature)
        assertEquals(0.95, params.topP)
        assertEquals(512, params.maxTokens)
        assertEquals(listOf("STOP"), params.stopSequences)
        assertEquals(0.5, params.presencePenalty)
        assertEquals(-0.5, params.frequencyPenalty)
        assertEquals(42, params.seed)
    }

    @Test
    fun testErrorResponseFactories() {
        val invalidReq = ErrorResponse.invalidRequest("Missing field", "model")
        assertEquals("invalid_request_error", invalidReq.error.type)
        assertEquals("Missing field", invalidReq.error.message)
        assertEquals("model", invalidReq.error.param)

        val serverErr = ErrorResponse.serverError("Internal failure")
        assertEquals("server_error", serverErr.error.type)
        assertEquals("Internal failure", serverErr.error.message)

        val notFound = ErrorResponse.modelNotFound("llama-3")
        assertEquals("model_not_found", notFound.error.code)
    }
}
