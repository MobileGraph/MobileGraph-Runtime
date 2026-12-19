package io.mobilegraph.runtime.models

/**
 * Supported model file formats.
 */
public enum class ModelFormat(
    /** File extension for this format. */
    public val extension: String,
    /** Human-readable display name. */
    public val displayName: String,
) {
    /** GGUF format used by llama.cpp. */
    GGUF("gguf", "GGUF (llama.cpp)"),

    /** MediaPipe TFLite format. */
    MEDIAPIPE("tflite", "MediaPipe"),

    /** ONNX Runtime format. */
    ONNX("onnx", "ONNX"),

    /** ExecuTorch format. */
    EXECUTORCH("pte", "ExecuTorch"),

    /** MLX format (Apple Silicon). */
    MLX("mlx", "MLX"),

    /** Unknown/unrecognized format. */
    UNKNOWN("", "Unknown"),
    ;

    public companion object {
        /**
         * Detects the format from a file path extension.
         */
        public fun fromPath(path: String): ModelFormat {
            val ext = path.substringAfterLast('.', "").lowercase()
            return entries.find { it.extension == ext } ?: UNKNOWN
        }
    }
}
