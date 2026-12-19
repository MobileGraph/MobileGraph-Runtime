package io.mobilegraph.runtime.backends

/**
 * Health status of a backend.
 */
public data class BackendHealth(
    /** Whether the backend is operational. */
    val isHealthy: Boolean,
    /** Whether a model is currently loaded. */
    val modelLoaded: Boolean,
    /** ID/path of the loaded model (if any). */
    val loadedModelId: String? = null,
    /** Memory used by the backend (bytes). */
    val memoryUsageBytes: Long = 0,
    /** Additional health details. */
    val details: Map<String, String> = emptyMap(),
)
