package io.mobilegraph.runtime.backends.litert

import io.mobilegraph.runtime.backends.BackendCapability
import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LiteRtBackendTest {

    @Test
    fun testBackendInfoAndCapabilities() {
        val backend = LiteRtBackend()
        assertEquals("litert", backend.info.name)
        assertEquals("Google AI Edge LiteRT-LM Engine", backend.info.displayName)
        assertTrue(backend.info.capabilities.contains(BackendCapability.CHAT_COMPLETION))
        assertTrue(backend.info.capabilities.contains(BackendCapability.STREAMING))
        assertTrue(backend.info.capabilities.contains(BackendCapability.GPU_ACCELERATION))
    }

    @Test
    fun testLoadMissingModelFails() = runTest {
        val backend = LiteRtBackend()
        assertFalse(backend.isModelLoaded())

        assertFailsWith<RuntimeException.ModelLoadFailed> {
            backend.loadModel("/nonexistent/path/to/model.litertlm", BackendConfig())
        }
        assertFalse(backend.isModelLoaded())
    }

    @Test
    fun testLoadBlankModelFails() = runTest {
        val backend = LiteRtBackend()
        assertFailsWith<RuntimeException.ModelLoadFailed> {
            backend.loadModel("", BackendConfig())
        }
        assertFalse(backend.isModelLoaded())
    }

    @Test
    fun testGenerateWithoutModelThrows() = runTest {
        val backend = LiteRtBackend()
        assertFailsWith<RuntimeException.NoModelLoaded> {
            backend.generate(
                messages = listOf(ChatMessage(role = ChatMessage.Role.USER, content = "Hello")),
                params = GenerationParams(),
            )
        }
    }

    @Test
    fun testEmbeddingsUnsupported() = runTest {
        val backend = LiteRtBackend()
        assertFailsWith<RuntimeException.UnsupportedCapability> {
            backend.embeddings(listOf("hello"))
        }
    }

    @Test
    fun testUnloadWhenNotLoadedIsSafe() = runTest {
        val backend = LiteRtBackend()
        backend.unloadModel()
        assertFalse(backend.isModelLoaded())
        assertTrue(backend.health().isHealthy)
        assertFalse(backend.health().modelLoaded)
    }

    @Test
    fun testFactoryCreation() {
        val factory = LiteRtBackendFactory()
        val backend = factory.create()
        assertEquals("litert", backend.info.name)
    }
}
