package io.mobilegraph.runtime.backends.llama

internal class LlamaNative {
    companion object {
        init {
            System.loadLibrary("mobilegraph-llama")
        }
    }

    external fun nativeLoadModel(
        modelPath: String,
        contextSize: Int,
        threads: Int,
        useGpu: Boolean,
        gpuLayers: Int,
    ): Long

    external fun nativeLoadModelFd(
        fd: Int,
        contextSize: Int,
        threads: Int,
        useGpu: Boolean,
        gpuLayers: Int,
    ): Long

    external fun nativeUnloadModel(modelPointer: Long)
    external fun nativeClearKvCache(modelPointer: Long)

    external fun nativeGenerate(
        modelPointer: Long,
        prompt: String,
        maxTokens: Int,
        temp: Float,
        topK: Int,
        topP: Float,
        penalty: Float,
        callback: (String) -> Unit,
    ): String

    external fun nativeEmbedding(modelPointer: Long, text: String): FloatArray?
}
