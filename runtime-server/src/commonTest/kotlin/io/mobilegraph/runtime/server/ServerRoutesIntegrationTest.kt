package io.mobilegraph.runtime.server

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import io.mobilegraph.runtime.backends.mock.MockBackendFactory
import io.mobilegraph.runtime.core.domain.ChatCompletionRequest
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.EmbeddingRequest
import io.mobilegraph.runtime.core.domain.RuntimeConfig
import io.mobilegraph.runtime.models.ModelDescriptor
import io.mobilegraph.runtime.models.ModelFormat
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ServerRoutesIntegrationTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun testServerRoutesEndToEnd() = testApplication {
        val config = RuntimeConfig(port = 8080)
        val server = RuntimeServer(config) {
            registerBackend("mock", MockBackendFactory(tokenDelayMs = 0L))
        }

        // Add a mock model to repository and load it
        val repo = (server as? Any) // server internal wiring test
        server.start(wait = false)
        server.loadModel("mock-model", "mock")

        // 1. Health check
        val healthResponse = client.get("/health")
        assertEquals(HttpStatusCode.OK, healthResponse.status)
        assertTrue(healthResponse.bodyAsText().contains("\"status\":\"UP\""))

        // 2. Readiness check
        val readyResponse = client.get("/ready")
        assertEquals(HttpStatusCode.OK, readyResponse.status)
        assertEquals("OK", readyResponse.bodyAsText())

        // 3. Chat completion
        val chatReq = ChatCompletionRequest(
            model = "mock-model",
            messages = listOf(ChatMessage(role = ChatMessage.Role.USER, content = "Hello")),
        )
        val chatResponse = client.post("/v1/chat/completions") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(ChatCompletionRequest.serializer(), chatReq))
        }
        assertEquals(HttpStatusCode.OK, chatResponse.status)
        val chatBody = chatResponse.bodyAsText()
        assertTrue(chatBody.contains("chatcmpl-"))
        assertTrue(chatBody.contains("\"role\":\"assistant\""))

        // 4. Embeddings
        val embedReq = EmbeddingRequest(
            model = "mock-model",
            input = listOf("Embedding test text"),
        )
        val embedResponse = client.post("/v1/embeddings") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(EmbeddingRequest.serializer(), embedReq))
        }
        assertEquals(HttpStatusCode.OK, embedResponse.status)
        assertTrue(embedResponse.bodyAsText().contains("\"object\":\"list\""))

        // Stop server
        server.stop()
    }
}
