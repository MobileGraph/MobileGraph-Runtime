package io.mobilegraph.runtime.server

import io.mobilegraph.runtime.common.SystemClock
import io.mobilegraph.runtime.core.domain.ChatMessage
import io.mobilegraph.runtime.core.domain.RuntimeConfig
import io.mobilegraph.runtime.core.service.RuntimeState
import io.mobilegraph.runtime.server.impl.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServerServicesTest {

    @Test
    fun testRequestQueueBackpressure() = runTest {
        val queue = DefaultRequestQueue(maxQueueSize = 2)

        assertEquals(0, queue.queueDepth())
        assertFalse(queue.isFull())

        assertTrue(queue.enqueue("req-1"))
        assertEquals(1, queue.queueDepth())

        assertTrue(queue.enqueue("req-2"))
        assertEquals(2, queue.queueDepth())
        assertTrue(queue.isFull())

        assertFalse(queue.enqueue("req-3"))

        queue.complete("req-1")
        assertEquals(1, queue.queueDepth())
        assertFalse(queue.isFull())

        assertTrue(queue.enqueue("req-3"))
        queue.complete("req-2")
        queue.complete("req-3")
        assertEquals(0, queue.queueDepth())
    }

    @Test
    fun testContextManagerSlidingWindow() {
        val manager = DefaultContextManager()

        val systemMsg = ChatMessage(role = ChatMessage.Role.SYSTEM, content = "System prompt")
        val user1 = ChatMessage(role = ChatMessage.Role.USER, content = "Very long message 1 that uses tokens")
        val user2 = ChatMessage(role = ChatMessage.Role.USER, content = "Recent message 2")

        val messages = listOf(systemMsg, user1, user2)
        val fitted = manager.fitToContext(messages, maxTokens = 15)

        assertTrue(fitted.isNotEmpty())
        assertEquals(ChatMessage.Role.SYSTEM, fitted.first().role)
    }

    @Test
    fun testSessionManager() = runTest {
        val manager = DefaultSessionManager()

        val id = manager.createSession()
        assertTrue(manager.hasSession(id))
        assertEquals(1, manager.sessionCount())

        manager.destroySession(id)
        assertFalse(manager.hasSession(id))
        assertEquals(0, manager.sessionCount())
    }

    @Test
    fun testMetricsCollector() {
        val collector = DefaultMetricsCollector(SystemClock)

        collector.recordRequest(durationMs = 100L, tokenCount = 50)
        collector.recordRequest(durationMs = 200L, tokenCount = 150)
        collector.recordError("Inference failed")

        val snapshot = collector.snapshot()
        assertEquals(2, snapshot.totalRequests)
        assertEquals(1, snapshot.totalErrors)
        assertEquals(200, snapshot.totalTokens)
        assertEquals(150.0, snapshot.averageLatencyMs)
    }

    @Test
    fun testHealthService() = runTest {
        val runtimeManager = DefaultRuntimeManager(io.mobilegraph.runtime.common.ConsoleLogger())
        val sessionManager = DefaultSessionManager()
        val healthService = DefaultHealthService(
            runtimeManager = runtimeManager,
            sessionManager = sessionManager,
            clock = SystemClock,
            activeModelProvider = { "mock-model" },
            queueDepthProvider = { 0 },
        )

        assertFalse(healthService.isReady())
        runtimeManager.start(RuntimeConfig())
        assertTrue(healthService.isReady())

        val report = healthService.health()
        assertEquals("mock-model", report.activeModel)
    }
}
