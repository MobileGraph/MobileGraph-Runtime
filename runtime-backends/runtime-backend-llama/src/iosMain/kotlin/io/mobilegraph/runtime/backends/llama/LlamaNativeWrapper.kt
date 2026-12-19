package io.mobilegraph.runtime.backends.llama

import io.mobilegraph.runtime.backends.llama.native.*
import io.mobilegraph.runtime.core.domain.GenerationParams
import kotlinx.cinterop.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal actual class LlamaNativeWrapper {
    @OptIn(ExperimentalForeignApi::class)
    private var model: CPointer<llama_model>? = null
    @OptIn(ExperimentalForeignApi::class)
    private var ctx: CPointer<llama_context>? = null
    @OptIn(ExperimentalForeignApi::class)
    private var vocab: CPointer<llama_vocab>? = null

    @OptIn(ExperimentalForeignApi::class)
    actual fun loadModel(modelPath: String, contextSize: Int, threads: Int, useGpu: Boolean, gpuLayers: Int): Boolean {
        llama_backend_init()
        
        val modelParams = llama_model_default_params()
        if (useGpu) {
            modelParams.useContents {
                this.n_gpu_layers = gpu_layers
            }
        }
        
        model = llama_model_load_from_file(modelPath, modelParams.readValue())
        
        if (model == null) return false
        
        val ctxParams = nativeHeap.alloc<llama_context_params>().apply {
            llama_context_default_params().useContents {
                this@apply.n_ctx = contextSize.toUInt()
                this@apply.n_threads = threads.toUInt()
                this@apply.n_threads_batch = threads.toUInt()
            }
        }
        
        ctx = llama_init_from_model(model, ctxParams.readValue())
        vocab = llama_model_get_vocab(model)
        
        nativeHeap.free(ctxParams)
        
        return ctx != null
    }

    @OptIn(ExperimentalForeignApi::class)
    actual fun unloadModel() {
        ctx?.let { llama_free(it) }
        model?.let { llama_model_free(it) }
        ctx = null
        model = null
        vocab = null
        llama_backend_free()
    }

    actual fun cancel() {
        // iOS native cancellation handle
    }

    @OptIn(ExperimentalForeignApi::class)
    actual fun generate(prompt: String, params: GenerationParams): String {
        val result = StringBuilder()
        memScoped {
            val tokens = allocArray<llama_token>(prompt.length + 1)
            val nTokens = llama_tokenize(vocab, prompt, prompt.length, tokens, prompt.length + 1, true, true)
            if (nTokens < 0) return "Error: Tokenization failed"

            val sparams = llama_sampler_chain_default_params()
            val smpl = llama_sampler_chain_init(sparams.readValue())
            llama_sampler_chain_add(smpl, llama_sampler_init_top_k(params.topK))
            llama_sampler_chain_add(smpl, llama_sampler_init_top_p(params.topP.toFloat(), 1u))
            llama_sampler_chain_add(smpl, llama_sampler_init_temp(params.temperature.toFloat()))
            llama_sampler_chain_add(smpl, llama_sampler_init_dist(0u)) // LLAMA_DEFAULT_SEED fallback

            var batch = llama_batch_get_one(tokens, nTokens)
            if (llama_decode(ctx, batch.readValue()) != 0) {
                llama_sampler_free(smpl)
                return "Error: Decode failed"
            }

            var currToken = llama_sampler_sample(smpl, ctx, -1)
            for (i in 0 until params.maxTokens) {
                if (llama_vocab_is_eog(vocab, currToken)) break

                val buf = allocArray<ByteVar>(256)
                val nPiece = llama_token_to_piece(vocab, currToken, buf, 256, 0, true)
                if (nPiece > 0) {
                    val piece = buf.toKStringFromUtf8().substring(0, nPiece)
                    result.append(piece)
                }

                val singleToken = alloc<llama_token_variable>().apply { value = currToken }
                batch = llama_batch_get_one(singleToken.ptr, 1)
                if (llama_decode(ctx, batch.readValue()) != 0) break
                
                currToken = llama_sampler_sample(smpl, ctx, -1)
            }
            llama_sampler_free(smpl)
        }
        return result.toString()
    }

    @OptIn(ExperimentalForeignApi::class)
    actual fun generateStream(prompt: String, params: GenerationParams): Flow<String> = flow {
        memScoped {
            val tokens = allocArray<llama_token>(prompt.length + 1)
            val nTokens = llama_tokenize(vocab, prompt, prompt.length, tokens, prompt.length + 1, true, true)
            if (nTokens < 0) {
                emit("Error: Tokenization failed")
                return@flow
            }

            val sparams = llama_sampler_chain_default_params()
            val smpl = llama_sampler_chain_init(sparams.readValue())
            llama_sampler_chain_add(smpl, llama_sampler_init_top_k(params.topK))
            llama_sampler_chain_add(smpl, llama_sampler_init_top_p(params.topP.toFloat(), 1u))
            llama_sampler_chain_add(smpl, llama_sampler_init_temp(params.temperature.toFloat()))
            llama_sampler_chain_add(smpl, llama_sampler_init_dist(0u))

            var batch = llama_batch_get_one(tokens, nTokens)
            if (llama_decode(ctx, batch.readValue()) != 0) {
                llama_sampler_free(smpl)
                emit("Error: Decode failed")
                return@flow
            }

            var currToken = llama_sampler_sample(smpl, ctx, -1)
            for (i in 0 until params.maxTokens) {
                if (llama_vocab_is_eog(vocab, currToken)) break

                val buf = allocArray<ByteVar>(256)
                val nPiece = llama_token_to_piece(vocab, currToken, buf, 256, 0, true)
                if (nPiece > 0) {
                    val piece = buf.toKStringFromUtf8().substring(0, nPiece)
                    emit(piece)
                }

                val singleToken = alloc<llama_token_variable>().apply { value = currToken }
                batch = llama_batch_get_one(singleToken.ptr, 1)
                if (llama_decode(ctx, batch.readValue()) != 0) break
                
                currToken = llama_sampler_sample(smpl, ctx, -1)
            }
            llama_sampler_free(smpl)
        }
    }
}
