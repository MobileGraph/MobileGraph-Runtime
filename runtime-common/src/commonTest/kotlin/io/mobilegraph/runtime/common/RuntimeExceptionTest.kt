package io.mobilegraph.runtime.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RuntimeExceptionTest {

    @Test
    fun testModelNotFoundException() {
        val ex = RuntimeException.ModelNotFound("llama-3-8b")
        assertEquals("llama-3-8b", ex.modelId)
        assertTrue(ex.message.contains("llama-3-8b"))
    }

    @Test
    fun testModelLoadFailedException() {
        val cause = IllegalArgumentException("Corrupt GGUF header")
        val ex = RuntimeException.ModelLoadFailed("mistral-7b", cause)
        assertEquals("mistral-7b", ex.modelId)
        assertEquals(cause, ex.cause)
    }

    @Test
    fun testInsufficientMemoryException() {
        val ex = RuntimeException.InsufficientMemory(
            requiredBytes = 4L * 1024 * 1024 * 1024,
            availableBytes = 2L * 1024 * 1024 * 1024,
        )
        assertEquals(4L * 1024 * 1024 * 1024, ex.requiredBytes)
        assertEquals(2L * 1024 * 1024 * 1024, ex.availableBytes)
        assertTrue(ex.message.contains("4.00 GB"))
        assertTrue(ex.message.contains("2.00 GB"))
    }

    @Test
    fun testQueueFullException() {
        val ex = RuntimeException.QueueFull(32)
        assertEquals(32, ex.maxSize)
        assertTrue(ex.message.contains("32"))
    }

    @Test
    fun testTimeoutException() {
        val ex = RuntimeException.Timeout(5000L)
        assertEquals(5000L, ex.durationMs)
        assertTrue(ex.message.contains("5000"))
    }

    @Test
    fun testNoModelLoadedException() {
        val ex = RuntimeException.NoModelLoaded()
        assertEquals("No model is currently loaded", ex.message)
        assertNull(ex.cause)
    }

    @Test
    fun testInternalErrorException() {
        val cause = IllegalStateException("Native crash")
        val ex = RuntimeException.InternalError(cause, "Custom message")
        assertEquals("Custom message", ex.message)
        assertEquals(cause, ex.cause)
    }
}
