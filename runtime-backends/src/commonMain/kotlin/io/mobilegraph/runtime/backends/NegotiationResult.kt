package io.mobilegraph.runtime.backends

/**
 * Result of a backend capability negotiation.
 */
public data class NegotiationResult(
    /** Name of the selected backend (e.g., "llama", "mediapipe", "mock"). */
    val backendName: String,
    /** Match confidence score from 0.0f (fallback) to 1.0f (perfect match). */
    val confidence: Float,
    /** Human-readable explanation of why this backend was selected. */
    val reason: String,
)
