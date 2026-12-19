package io.mobilegraph.runtime.models

/**
 * Utility for detecting quantization type from model filenames.
 */
public object QuantizationDetector {
    private val quantRegex = Regex("(?i)Q[0-8]_[K0-9]_[A-Z0-9]+|IQ[1-4]_[A-Z0-9]+|Q[0-8]_[01]")

    /**
     * Detects quantization type (e.g., "Q4_K_M", "Q5_K_S", "Q8_0") from a filename or path.
     *
     * @param pathOrName filename or full file path
     * @return detected quantization string or null if unknown
     */
    public fun detect(pathOrName: String): String? {
        val match = quantRegex.find(pathOrName)
        return match?.value?.uppercase()
    }
}
