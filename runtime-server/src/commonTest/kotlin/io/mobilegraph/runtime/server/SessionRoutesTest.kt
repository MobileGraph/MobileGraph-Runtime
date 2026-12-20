package io.mobilegraph.runtime.server

import io.mobilegraph.runtime.server.impl.DefaultSessionManager
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SessionRoutesTest {

    @Test
    fun testSessionLifecycle() = runTest {
        val sessionManager = DefaultSessionManager()
        assertEquals(0, sessionManager.sessionCount())

        val id = sessionManager.createSession()
        assertTrue(sessionManager.hasSession(id))
        assertEquals(1, sessionManager.sessionCount())

        sessionManager.destroySession(id)
        assertFalse(sessionManager.hasSession(id))
        assertEquals(0, sessionManager.sessionCount())
    }
}
