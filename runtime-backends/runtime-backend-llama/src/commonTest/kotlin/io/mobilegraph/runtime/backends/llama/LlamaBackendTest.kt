package io.mobilegraph.runtime.backends.llama

import io.mobilegraph.runtime.backends.BackendFactory
import io.mobilegraph.runtime.common.RuntimeException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LlamaBackendTest {
    @Test
    fun testBackendInfo() {
        val backend = LlamaBackend()
        assertEquals("llama.cpp", backend.info.name)
        assertEquals("Llama.cpp Backend", backend.info.displayName)
        assertTrue(backend.info.capabilities.isNotEmpty())
    }

    @Test
    fun testFactoryCreatesInstance() {
        val factory: BackendFactory = LlamaBackendFactory()
        val backend = factory.create()
        assertNotNull(backend)
        assertTrue(backend is LlamaBackend)
    }

    @Test
    fun testHealthStatus() {
        val backend = LlamaBackend()
        val health = backend.health()
        assertTrue(health.isHealthy)
        assertFalse(health.modelLoaded)
    }

    @Test
    fun testEmbeddingsUnsupported() = runTest {
        val backend = LlamaBackend()
        kotlin.test.assertFailsWith<RuntimeException.UnsupportedCapability> {
            backend.embeddings(listOf("hello"))
        }
    }
}
