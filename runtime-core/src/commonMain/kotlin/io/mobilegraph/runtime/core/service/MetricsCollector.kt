package io.mobilegraph.runtime.core.service

/**
 * Collects and reports runtime metrics.
 *
 * Tracks request counts, latencies, token throughput, and other
 * operational metrics for monitoring and debugging.
 */
public interface MetricsCollector {
    /**
     * Records a completed request with its duration.
     */
    public fun recordRequest(
        durationMs: Long,
        tokenCount: Int,
    )

    /**
     * Records a failed request.
     */
    public fun recordError(error: String)

    /**
     * Returns a snapshot of current metrics.
     */
    public fun snapshot(): MetricsSnapshot
}

/**
 * Point-in-time snapshot of runtime metrics.
 */
public data class MetricsSnapshot(
    /** Total number of requests processed. */
    val totalRequests: Long = 0,
    /** Total number of failed requests. */
    val totalErrors: Long = 0,
    /** Total number of tokens generated. */
    val totalTokens: Long = 0,
    /** Average request latency in milliseconds. */
    val averageLatencyMs: Double = 0.0,
    /** Tokens per second throughput. */
    val tokensPerSecond: Double = 0.0,
    /** Timestamp of the snapshot (epoch millis). */
    val timestamp: Long = 0,
)
