package io.mobilegraph.runtime.backends

import io.mobilegraph.runtime.common.RuntimeException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackendRegistryTest {

    private class TestBackendFactory : BackendFactory {
        override fun create(): InferenceBackend {
            throw NotImplementedError("Test factory")
        }
    }

    @Test
    fun testRegisterAndDiscovery() {
        val registry = BackendRegistry()
        val factory = TestBackendFactory()

        assertFalse(registry.hasBackend("test-backend"))
        registry.register("test-backend", factory)
        assertTrue(registry.hasBackend("test-backend"))
        assertEquals(setOf("test-backend"), registry.availableBackends())

        // Duplicate registration should fail
        assertFailsWith<IllegalArgumentException> {
            registry.register("test-backend", factory)
        }

        registry.unregister("test-backend")
        assertFalse(registry.hasBackend("test-backend"))
    }

    @Test
    fun testCreateUnregisteredBackendThrows() {
        val registry = BackendRegistry()
        assertFailsWith<RuntimeException.BackendNotAvailable> {
            registry.create("non-existent")
        }
    }
}
