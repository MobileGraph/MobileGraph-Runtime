package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.common.generateUUID
import io.mobilegraph.runtime.core.service.SessionManager
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Default in-memory [SessionManager] using coroutine [Mutex] for thread-safe state.
 */
internal class DefaultSessionManager : SessionManager {
    private val mutex = Mutex()
    private val sessions = mutableSetOf<String>()

    override suspend fun createSession(): String {
        val id = generateUUID()
        mutex.withLock { sessions.add(id) }
        return id
    }

    override suspend fun hasSession(sessionId: String): Boolean =
        mutex.withLock { sessions.contains(sessionId) }

    override suspend fun destroySession(sessionId: String) {
        mutex.withLock { sessions.remove(sessionId) }
    }

    override suspend fun destroyAllSessions() {
        mutex.withLock { sessions.clear() }
    }

    override suspend fun sessionCount(): Int =
        mutex.withLock { sessions.size }
}
