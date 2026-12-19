package io.mobilegraph.runtime.backends.llama

import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.flow.Flow

internal expect class LlamaNativeWrapper() {
    fun loadModel(
        modelPath: String,
        contextSize: Int,
        threads: Int,
        useGpu: Boolean,
        gpuLayers: Int,
    ): Boolean

    fun unloadModel()

    fun generate(
        prompt: String,
        params: GenerationParams,
    ): String

    fun generateStream(
        prompt: String,
        params: GenerationParams,
    ): Flow<String>

    fun embeddings(text: String): FloatArray

    fun cancel()
}
