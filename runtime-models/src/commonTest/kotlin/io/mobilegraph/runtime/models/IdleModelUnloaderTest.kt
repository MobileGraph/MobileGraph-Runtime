package io.mobilegraph.runtime.models

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class IdleModelUnloaderTest {

    @Test
    fun testRequestReferenceCountingAndAutoUnload() = runTest {
        var unloaded = false
        val unloader = IdleModelUnloader(
            scope = this,
            idleTimeoutMs = 1000L,
            onUnloadTimeout = { unloaded = true },
        )

        assertEquals(0, unloader.activeRequests())
        assertFalse(unloaded)

        // Start 2 requests
        unloader.onRequestStarted()
        unloader.onRequestStarted()
        assertEquals(2, unloader.activeRequests())

        // Finish 1 request -> active count is 1 -> timer should not unload
        unloader.onRequestFinished()
        assertEquals(1, unloader.activeRequests())
        advanceTimeBy(1500L)
        assertFalse(unloaded)

        // Finish remaining request -> active count is 0 -> countdown starts
        unloader.onRequestFinished()
        assertEquals(0, unloader.activeRequests())
        assertFalse(unloaded)

        // Advance time past 1000ms idle timeout
        advanceTimeBy(1001L)
        assertTrue(unloaded)
    }

    @Test
    fun testNewRequestCancelsIdleCountdown() = runTest {
        var unloaded = false
        val unloader = IdleModelUnloader(
            scope = this,
            idleTimeoutMs = 1000L,
            onUnloadTimeout = { unloaded = true },
        )

        unloader.onRequestStarted()
        unloader.onRequestFinished()

        // Advance partial time (500ms)
        advanceTimeBy(500L)
        assertFalse(unloaded)

        // New request arrives -> cancels countdown
        unloader.onRequestStarted()
        advanceTimeBy(1000L)
        assertFalse(unloaded)
    }
}
