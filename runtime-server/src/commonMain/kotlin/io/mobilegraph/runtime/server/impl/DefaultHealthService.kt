package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.common.RuntimeClock
import io.mobilegraph.runtime.core.service.HealthService
import io.mobilegraph.runtime.core.service.HealthStatus
import io.mobilegraph.runtime.core.service.RuntimeManager
import io.mobilegraph.runtime.core.service.RuntimeState
import io.mobilegraph.runtime.core.service.SessionManager

/**
 * Default [HealthService].
 */
internal class DefaultHealthService(
    private val runtimeManager: RuntimeManager,
    private val sessionManager: SessionManager,
    private val clock: RuntimeClock,
    private val activeModelProvider: () -> String?,
    private val queueDepthProvider: () -> Int,
) : HealthService {
    private var startTimeMs: Long = 0L

    fun recordStart() {
        startTimeMs = clock.now().toEpochMilliseconds()
    }

    override suspend fun health(): HealthStatus {
        val state = runtimeManager.state.value
        val uptime = if (startTimeMs > 0) clock.now().toEpochMilliseconds() - startTimeMs else 0L

        return HealthStatus(
            status =
            when (state) {
                RuntimeState.RUNNING -> HealthStatus.Status.UP
                RuntimeState.STARTING, RuntimeState.STOPPING -> HealthStatus.Status.DEGRADED
                else -> HealthStatus.Status.DOWN
            },
            uptimeMs = uptime,
            activeModel = activeModelProvider(),
            activeSessions = sessionManager.sessionCount(),
            queuedRequests = queueDepthProvider(),
            components =
            mapOf(
                "runtime" to if (state == RuntimeState.RUNNING) HealthStatus.Status.UP else HealthStatus.Status.DOWN,
                "model" to if (activeModelProvider() != null) HealthStatus.Status.UP else HealthStatus.Status.DOWN,
            ),
        )
    }

    override suspend fun isReady(): Boolean = runtimeManager.state.value == RuntimeState.RUNNING
}
