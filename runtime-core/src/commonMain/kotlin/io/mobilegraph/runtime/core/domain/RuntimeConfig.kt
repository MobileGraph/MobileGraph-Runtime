package io.mobilegraph.runtime.core.domain

import io.mobilegraph.runtime.common.ByteSize
import kotlinx.serialization.Serializable

/**
 * Runtime configuration that controls server and inference behavior.
 */
@Serializable
public data class RuntimeConfig(
    /** Host address for the HTTP server. */
    val host: String = "127.0.0.1",
    /** Port for the HTTP server. */
    val port: Int = 8080,
    /** Maximum number of threads for inference. */
    val threadCount: Int = 4,
    /** Default context length (number of tokens). */
    val contextLength: Int = 4096,
    /** Maximum memory budget for model loading (bytes). */
    val maxMemoryBytes: Long = ByteSize.ofGigabytes(4).bytes,
    /** Maximum number of queued requests. */
    val maxQueueSize: Int = 32,
    /** Idle timeout before auto-unloading a model (milliseconds). 0 = disabled. */
    val idleTimeoutMs: Long = 0,
    /** Whether to enable CORS. */
    val corsEnabled: Boolean = true,
    /** CORS allowed origins. Empty list = allow all. */
    val corsAllowedOrigins: List<String> = emptyList(),
    /** Whether to enable request logging. */
    val requestLogging: Boolean = true,
    /** Default model directory path on device. */
    val modelDirectory: String = "",
)
