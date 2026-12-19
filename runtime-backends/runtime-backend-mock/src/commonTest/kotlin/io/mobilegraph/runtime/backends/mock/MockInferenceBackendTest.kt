package io.mobilegraph.runtime.backends.mock

import io.mobilegraph.runtime.backends.BackendCapability
import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MockInferenceBackendTest {

    @Test
    fun testMockBackendLifecycleAndGeneration() = runTest {
        val backend = MockInferenceBackend(tokenDelayMs = 0L)

        assertFalse(backend.isModelLoaded())
        assertEquals("mock", backend.info.name)
        assertTrue(backend.info.capabilities.contains(BackendCapability.CHAT_COMPLETION))
        assertTrue(backend.info.capabilities.contains(BackendCapability.STREAMING))
        assertTrue(backend.info.capabilities.contains(BackendCapability.EMBEDDING))

        backend.loadModel("/path/to/mock.model", BackendConfig())
        assertTrue(backend.isModelLoaded())
        assertTrue(backend.health().isHealthy)

        // Non-streaming generation
        val messages = listOf(ChatMessage(role = ChatMessage.Role.USER, content = "Ping"))
        val result = backend.generate(messages, GenerationParams())
        assertTrue(result.text.contains("Ping"))
        assertTrue(result.promptTokens > 0)
        assertTrue(result.completionTokens > 0)

        // Streaming generation
        val tokens = backend.generateStream(messages, GenerationParams()).toList()
        assertTrue(tokens.isNotEmpty())
        assertTrue(tokens.last().isLast)
        assertEquals("stop", tokens.last().finishReason)

        // Embeddings
        val embeddings = backend.embeddings(listOf("Hello", "World"))
        assertEquals(2, embeddings.size)
        assertEquals(384, embeddings[0].size)

        // Unload
        backend.unloadModel()
        assertFalse(backend.isModelLoaded())
    }
}
