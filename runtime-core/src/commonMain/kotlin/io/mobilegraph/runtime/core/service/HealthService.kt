package io.mobilegraph.runtime.core.service

import kotlinx.serialization.Serializable

/**
 * Service for health checks and readiness probes.
 */
public interface HealthService {
    /**
     * Returns the current health status of the runtime.
     */
    public suspend fun health(): HealthStatus

    /**
     * Returns true if the runtime is ready to accept requests.
     */
    public suspend fun isReady(): Boolean
}

/**
 * Health status report for the runtime.
 */
@Serializable
public data class HealthStatus(
    /** Overall health status. */
    val status: Status,
    /** Runtime version. */
    val version: String = "0.1.0-alpha01",
    /** Uptime in milliseconds. */
    val uptimeMs: Long = 0,
    /** Currently loaded model ID, if any. */
    val activeModel: String? = null,
    /** Number of active sessions. */
    val activeSessions: Int = 0,
    /** Number of queued requests. */
    val queuedRequests: Int = 0,
    /** Individual component health checks. */
    val components: Map<String, Status> = emptyMap(),
) {
    @Serializable
    public enum class Status {
        UP,
        DOWN,
        DEGRADED,
    }
}
