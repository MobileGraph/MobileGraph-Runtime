package io.mobilegraph.runtime.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RuntimeResultTest {
    @Test
    fun testSuccessOperations() {
        val success = RuntimeResult.success("test-value")

        assertTrue(success.isSuccess)
        assertFalse(success.isFailure)
        assertEquals("test-value", success.getOrNull())
        assertEquals("test-value", success.getOrThrow())
        assertEquals("test-value", success.getOrDefault("default"))
        assertNull(success.errorOrNull())

        val mapped = success.map { it.length }
        assertEquals(10, mapped.getOrNull())

        val flatMapped = success.flatMap { RuntimeResult.success(it.uppercase()) }
        assertEquals("TEST-VALUE", flatMapped.getOrNull())

        val folded =
            success.fold(
                onSuccess = { "OK: $it" },
                onFailure = { "FAIL: ${it.message}" },
            )
        assertEquals("OK: test-value", folded)

        var actionCalled = false
        success.onSuccess { actionCalled = true }
        assertTrue(actionCalled)
    }

    @Test
    fun testFailureOperations() {
        val error = RuntimeException.InvalidRequest("missing model")
        val failure: RuntimeResult<String> = RuntimeResult.failure(error)

        assertFalse(failure.isSuccess)
        assertTrue(failure.isFailure)
        assertNull(failure.getOrNull())
        assertEquals(error, failure.errorOrNull())
        assertEquals("default", failure.getOrDefault("default"))

        assertFailsWith<RuntimeException.InvalidRequest> {
            failure.getOrThrow()
        }

        val mapped = failure.map { it.length }
        assertTrue(mapped.isFailure)

        val folded =
            failure.fold(
                onSuccess = { "OK: $it" },
                onFailure = { "FAIL: ${it.message}" },
            )
        assertTrue(folded.startsWith("FAIL: Invalid request: missing model"))

        var failureCalled = false
        failure.onFailure { failureCalled = true }
        assertTrue(failureCalled)
    }
}
