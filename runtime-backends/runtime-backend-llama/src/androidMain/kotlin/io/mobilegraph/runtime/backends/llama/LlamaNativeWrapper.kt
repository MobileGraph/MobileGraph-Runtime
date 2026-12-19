package io.mobilegraph.runtime.backends.llama

import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal actual class LlamaNativeWrapper {
    private val native = LlamaNative()
    private var modelPointer: Long = 0

    @Volatile
    private var isCancelled = false

    actual fun loadModel(
        modelPath: String,
        contextSize: Int,
        threads: Int,
        useGpu: Boolean,
        gpuLayers: Int,
    ): Boolean {
        // Attempt 1: Direct native C++ path-based load
        modelPointer = native.nativeLoadModel(modelPath, contextSize, threads, useGpu, gpuLayers)
        if (modelPointer != 0L) return true

        // Attempt 2: ParcelFileDescriptor fallback (bypasses SELinux path restriction on Android)
        try {
            val file = java.io.File(modelPath)
            if (file.exists()) {
                val pfd = android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                if (pfd != null) {
                    val fd = pfd.detachFd()
                    modelPointer = native.nativeLoadModelFd(fd, contextSize, threads, useGpu, gpuLayers)
                    if (modelPointer != 0L) return true
                }
            }
        } catch (e: Throwable) {
            // Log fallback exception if any
        }

        return false
    }

    actual fun unloadModel() {
        if (modelPointer != 0L) {
            native.nativeUnloadModel(modelPointer)
            modelPointer = 0
        }
    }

    actual fun generate(
        prompt: String,
        params: GenerationParams,
    ): String {
        if (modelPointer == 0L) return ""
        return native.nativeGenerate(
            modelPointer = modelPointer,
            prompt = prompt,
            maxTokens = params.maxTokens,
            temp = params.temperature.toFloat(),
            topK = params.topK,
            topP = params.topP.toFloat(),
            penalty = params.frequencyPenalty.toFloat(),
            callback = {},
        )
    }

    actual fun cancel() {
        isCancelled = true
    }

    actual fun embeddings(text: String): FloatArray {
        if (modelPointer == 0L) return FloatArray(0)
        return native.nativeEmbedding(modelPointer, text) ?: FloatArray(0)
    }

    actual fun generateStream(
        prompt: String,
        params: GenerationParams,
    ): Flow<String> = callbackFlow {
        if (modelPointer == 0L) {
            close()
            return@callbackFlow
        }

        isCancelled = false
        native.nativeGenerate(
            modelPointer = modelPointer,
            prompt = prompt,
            maxTokens = params.maxTokens,
            temp = params.temperature.toFloat(),
            topK = params.topK,
            topP = params.topP.toFloat(),
            penalty = params.frequencyPenalty.toFloat(),
        ) { token ->
            if (!isCancelled) {
                trySend(token)
            }
        }
        close()
        awaitClose { /* No-op for now */ }
    }
}
