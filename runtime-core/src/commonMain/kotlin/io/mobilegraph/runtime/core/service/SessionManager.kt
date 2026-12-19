package io.mobilegraph.runtime.core.service

/**
 * Manages conversation sessions for context continuity.
 *
 * Sessions track conversation history so the runtime can maintain
 * context across multiple requests without the client resending
 * the full message history.
 */
public interface SessionManager {

    /**
     * Creates a new session and returns its ID.
     */
    public suspend fun createSession(): String

    /**
     * Returns true if a session with the given ID exists.
     */
    public suspend fun hasSession(sessionId: String): Boolean

    /**
     * Destroys a session and frees associated resources.
     */
    public suspend fun destroySession(sessionId: String)

    /**
     * Destroys all sessions.
     */
    public suspend fun destroyAllSessions()

    /**
     * Returns the number of active sessions.
     */
    public suspend fun sessionCount(): Int
}
