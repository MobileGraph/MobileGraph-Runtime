package io.mobilegraph.runtime.backends

import io.mobilegraph.runtime.backends.mock.MockBackendFactory
import io.mobilegraph.runtime.models.ModelDescriptor
import io.mobilegraph.runtime.models.ModelFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackendNegotiatorTest {

    @Test
    fun testNegotiatesGgufFormatToMockOrLlama() {
        val registry = BackendRegistry()
        registry.register("mock", MockBackendFactory())

        val negotiator = BackendNegotiator(registry)
        val descriptor = ModelDescriptor(
            id = "test-gguf",
            path = "/path/to/test.gguf",
            format = ModelFormat.GGUF,
            sizeBytes = 1000L,
        )

        val result = negotiator.negotiate(descriptor)
        assertEquals("mock", result.backendName)
        assertTrue(result.confidence > 0.0f)
    }

    @Test
    fun testNegotiatesCapabilities() {
        val registry = BackendRegistry()
        registry.register("mock", MockBackendFactory())

        val negotiator = BackendNegotiator(registry)
        val descriptor = ModelDescriptor(
            id = "test-model",
            path = "/path/to/model",
            format = ModelFormat.GGUF,
            sizeBytes = 1000L,
        )

        val result = negotiator.negotiate(
            descriptor,
            setOf(BackendCapability.CHAT_COMPLETION, BackendCapability.STREAMING),
        )
        assertEquals("mock", result.backendName)
        assertTrue(result.reason.contains("Matched 2 of 2"))
    }
}
