package io.mobilegraph.runtime.core.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Performance report produced by automated benchmark runs.
 */
@Serializable
public data class BenchmarkReport(
    /** Unique ID of the benchmarked model. */
    @SerialName("model_id")
    val modelId: String,
    /** Active backend name (e.g., "llama", "mediapipe"). */
    @SerialName("backend_name")
    val backendName: String,
    /** Hardware accelerator used (e.g., "Vulkan GPU", "Metal GPU", "NPU", "CPU"). */
    val accelerator: String,
    /** Time To First Token in milliseconds. */
    @SerialName("ttft_ms")
    val ttftMs: Long,
    /** Tokens Per Second generation speed. */
    val tps: Double,
    /** Total tokens generated during benchmark run. */
    @SerialName("total_tokens")
    val totalTokens: Int,
    /** Total benchmark runtime in milliseconds. */
    @SerialName("duration_ms")
    val durationMs: Long,
    /** Peak memory allocation in megabytes. */
    @SerialName("peak_memory_mb")
    val peakMemoryMb: Double,
    /** Epoch timestamp of the benchmark run. */
    val timestamp: Long,
)
