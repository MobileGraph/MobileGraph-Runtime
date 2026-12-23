package io.mobilegraph.runtime.backends

import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.models.ModelDescriptor
import io.mobilegraph.runtime.models.ModelFormat

/**
 * Engine for negotiating and selecting the best available backend
 * based on model format, requested capabilities, and registered backends.
 */
public class BackendNegotiator(
    private val registry: BackendRegistry,
) {
    /**
     * Negotiates and selects the best matching backend for a given model and required capabilities.
     *
     * @param modelDescriptor descriptor of the model to load
     * @param requiredCapabilities set of capabilities needed (e.g., STREAMING, EMBEDDING, GPU_ACCELERATION)
     * @return [NegotiationResult] with the optimal backend name and match confidence
     * @throws RuntimeException.BackendNotAvailable if no suitable backend is registered
     */
    public fun negotiate(
        modelDescriptor: ModelDescriptor,
        requiredCapabilities: Set<BackendCapability> = emptySet(),
    ): NegotiationResult {
        val availableNames = registry.availableBackends()
        if (availableNames.isEmpty()) {
            throw RuntimeException.BackendNotAvailable("None (No backends registered in BackendRegistry)")
        }

        var bestMatch: NegotiationResult? = null
        var highestScore = -1f

        for (name in availableNames) {
            val backend = try {
                registry.create(name)
            } catch (e: Exception) {
                continue
            }

            val info = backend.info
            var score = 0f
            val reasons = mutableListOf<String>()

            // 1. Model Format Score (Weight: 50%)
            when (modelDescriptor.format) {
                ModelFormat.GGUF -> {
                    if (name.contains("llama", ignoreCase = true)) {
                        score += 0.5f
                        reasons.add("Matches GGUF model format for llama.cpp engine")
                    } else if (name == "mock") {
                        score += 0.1f
                    }
                }
                ModelFormat.MEDIAPIPE -> {
                    if (name.contains("litert", ignoreCase = true) || name.contains("mediapipe", ignoreCase = true) || name.contains("tflite", ignoreCase = true)) {
                        score += 0.5f
                        reasons.add("Matches TFLite/Task format for Google LiteRT-LM engine")
                    }
                }
                ModelFormat.ONNX -> {
                    if (name.contains("onnx", ignoreCase = true)) {
                        score += 0.5f
                        reasons.add("Matches ONNX format")
                    }
                }
                else -> {
                    score += 0.2f
                }
            }

            // 2. Capabilities Match Score (Weight: 30%)
            val supported = info.capabilities
            var matchedCaps = 0
            for (cap in requiredCapabilities) {
                if (supported.contains(cap)) {
                    matchedCaps++
                    score += 0.1f
                }
            }

            if (requiredCapabilities.isNotEmpty()) {
                reasons.add("Matched $matchedCaps of ${requiredCapabilities.size} required capabilities")
            }

            // 3. Health Score (Weight: 20%)
            if (backend.health().isHealthy) {
                score += 0.2f
            }

            if (score > highestScore) {
                highestScore = score
                bestMatch = NegotiationResult(
                    backendName = name,
                    confidence = score.coerceIn(0.0f, 1.0f),
                    reason = if (reasons.isNotEmpty()) reasons.joinToString("; ") else "Fallback backend selection",
                )
            }
        }

        return bestMatch ?: NegotiationResult(
            backendName = availableNames.first(),
            confidence = 0.1f,
            reason = "Default fallback to first available backend: ${availableNames.first()}",
        )
    }
}
