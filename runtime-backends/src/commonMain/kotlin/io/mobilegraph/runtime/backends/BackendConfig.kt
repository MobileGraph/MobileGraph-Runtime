package io.mobilegraph.runtime.backends

import kotlinx.serialization.Serializable

/**
 * Configuration passed to a backend when loading a model.
 *
 * Contains backend-agnostic settings that all backends should respect.
 * Backend-specific configuration can be passed via [extras].
 */
@Serializable
public data class BackendConfig(
    /**
     * The number of CPU "workers" (cores) the AI engine is allowed to use simultaneously.
     * Increasing this speeds up inference but consumes more battery.
     * A value of 4 is generally recommended for mobile devices.
     */
    val threadCount: Int = 4,
    /**
     * The AI's "short-term memory" size in tokens.
     * Defines the maximum length of the conversation (prompt + response) the model can process.
     * Higher values allow for longer chats but significantly increase RAM usage.
     */
    val contextLength: Int = 4096,
    /**
     * The "Sport Mode" switch.
     * When true, attempts to move heavy mathematical computations from the general CPU
     * to the specialized high-speed Graphics Chip (GPU).
     */
    val useGpu: Boolean = false,
    /**
     * Defines how many "floors" of the AI's mathematical skyscraper are moved to the GPU.
     * Offloading more layers increases speed but requires more specialized Video RAM (VRAM).
     * Set to 0 for CPU-only, or a higher value (e.g., 32) for full GPU acceleration on capable phones.
     */
    val gpuLayers: Int = 0,
    /**
     * The AI's "reading speed" for long prompts.
     * Determines how many tokens are processed in a single batch during the initial prompt scan.
     * Higher values speed up the time-to-first-token for long texts but cause temporary memory spikes.
     */
    val batchSize: Int = 512,
    /**
     * A memory management trick that lets the phone "read from disk" instead of loading
     * the entire multi-gigabyte model into RAM.
     * This is critical for mobile stability; disabling it will likely cause the app to crash.
     */
    val useMmap: Boolean = true,
    /** Whether to enable dedicated NPU (Neural Processing Unit) acceleration. */
    val useNpu: Boolean = false,
    /** NPU delegate type (NNAPI, QUALCOMM_QNN, MTK_NEURO). */
    val npuDelegate: NpuDelegateType = NpuDelegateType.NNAPI,
    /**
     * A "special requests" box for settings unique to specific AI engines (like llama.cpp).
     * These key-value pairs are passed directly to the backend and ignored if not supported.
     */
    val extras: Map<String, String> = emptyMap(),
)

/**
 * Types of mobile NPU acceleration delegates.
 */
@Serializable
public enum class NpuDelegateType {
    /** Standard Android Neural Networks API delegate. */
    NNAPI,

    /** Qualcomm Neural Processing SDK delegate for Snapdragon Hexagon. */
    QUALCOMM_QNN,

    /** MediaTek NeuroPilot delegate. */
    MTK_NEURO,
}
