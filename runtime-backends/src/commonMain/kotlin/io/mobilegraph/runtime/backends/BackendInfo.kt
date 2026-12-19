package io.mobilegraph.runtime.backends

/**
 * Metadata describing an inference backend.
 */
public data class BackendInfo(
    /** Unique name for this backend (e.g., "llama.cpp", "mediapipe"). */
    val name: String,
    /** Human-readable display name. */
    val displayName: String,
    /** Backend version string. */
    val version: String,
    /** Capabilities supported by this backend. */
    val capabilities: Set<BackendCapability>,
    /** Model formats supported by this backend. */
    val supportedFormats: Set<String> = emptySet(),
)
