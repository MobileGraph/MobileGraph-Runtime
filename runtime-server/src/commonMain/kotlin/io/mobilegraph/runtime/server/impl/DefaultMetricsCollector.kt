package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.common.RuntimeClock
import io.mobilegraph.runtime.core.service.MetricsCollector
import io.mobilegraph.runtime.core.service.MetricsSnapshot

/**
 * Default in-memory [MetricsCollector] with thread-safe counters.
 */
internal class DefaultMetricsCollector(
    private val clock: RuntimeClock,
) : MetricsCollector {
    private var totalRequests: Long = 0
    private var totalErrors: Long = 0
    private var totalTokens: Long = 0
    private var totalLatencyMs: Long = 0

    override fun recordRequest(
        durationMs: Long,
        tokenCount: Int,
    ) {
        totalRequests++
        totalTokens += tokenCount
        totalLatencyMs += durationMs
    }

    override fun recordError(error: String) {
        totalErrors++
    }

    override fun snapshot(): MetricsSnapshot {
        val requests = totalRequests
        val latency = totalLatencyMs
        val tokens = totalTokens
        val errors = totalErrors

        return MetricsSnapshot(
            totalRequests = requests,
            totalErrors = errors,
            totalTokens = tokens,
            averageLatencyMs = if (requests > 0) latency.toDouble() / requests else 0.0,
            tokensPerSecond = if (latency > 0) tokens.toDouble() / (latency / 1000.0) else 0.0,
            timestamp = clock.now().toEpochMilliseconds(),
        )
    }
}
