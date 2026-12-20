#include <jni.h>
#include <string>
#include <vector>
#include <cmath>
#include <unistd.h>
#include <fcntl.h>
#include <cerrno>
#include <cstring>
#include <android/log.h>
#include "llama.h"
#include "ggml-backend.h"

#define TAG "LlamaJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

static void llama_log_callback_android(ggml_log_level level, const char * text, void * user_data) {
    if (!text || strlen(text) == 0) return;
    switch (level) {
        case GGML_LOG_LEVEL_ERROR:
            __android_log_print(ANDROID_LOG_ERROR, "llama.cpp", "%s", text);
            break;
        case GGML_LOG_LEVEL_WARN:
            __android_log_print(ANDROID_LOG_WARN, "llama.cpp", "%s", text);
            break;
        case GGML_LOG_LEVEL_INFO:
            __android_log_print(ANDROID_LOG_INFO, "llama.cpp", "%s", text);
            break;
        default:
            __android_log_print(ANDROID_LOG_DEBUG, "llama.cpp", "%s", text);
            break;
    }
}

struct LlamaSession {
    llama_model * model = nullptr;
    llama_context * ctx = nullptr;
    const llama_vocab * vocab = nullptr;

    ~LlamaSession() {
        if (ctx) llama_free(ctx);
        if (model) llama_model_free(model);
    }
};

extern "C"
JNIEXPORT jlong JNICALL
Java_io_mobilegraph_runtime_backends_llama_LlamaNative_nativeLoadModel(
        JNIEnv *env, jobject thiz, jstring model_path, jint context_size, jint threads, jboolean use_gpu, jint gpu_layers) {

    const char *path = env->GetStringUTFChars(model_path, nullptr);
    LOGI("Loading model from path: %s (GPU: %s, layers: %d)", path, use_gpu ? "ON" : "OFF", gpu_layers);

    llama_log_set(llama_log_callback_android, nullptr);

    // File existence & readability check
    bool exists = (access(path, F_OK) == 0);
    bool readable = (access(path, R_OK) == 0);
    LOGI("File check: exists=%s, readable=%s (errno=%d: %s)",
         exists ? "YES" : "NO", readable ? "YES" : "NO", errno, strerror(errno));

    llama_backend_init();
    ggml_backend_load_all();

    llama_model_params model_params = llama_model_default_params();
    if (use_gpu) {
        model_params.n_gpu_layers = gpu_layers;
    } else {
        model_params.n_gpu_layers = 0;
    }

    llama_model * model = llama_model_load_from_file(path, model_params);

    if (!model) {
        LOGE("Failed to load model from path %s", path);
        env->ReleaseStringUTFChars(model_path, path);
        return 0;
    }

    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = context_size;
    ctx_params.n_threads = threads;
    ctx_params.n_threads_batch = threads;
    ctx_params.embeddings = true; // Enable embedding outputs on context

    llama_context * ctx = llama_init_from_model(model, ctx_params);
    if (!ctx) {
        LOGE("Failed to create context");
        llama_model_free(model);
        env->ReleaseStringUTFChars(model_path, path);
        return 0;
    }

    LlamaSession* session = new LlamaSession();
    session->model = model;
    session->ctx = ctx;
    session->vocab = llama_model_get_vocab(model);

    env->ReleaseStringUTFChars(model_path, path);
    LOGI("Model loaded successfully from path");

    return reinterpret_cast<jlong>(session);
}

extern "C"
JNIEXPORT jlong JNICALL
Java_io_mobilegraph_runtime_backends_llama_LlamaNative_nativeLoadModelFd(
        JNIEnv *env, jobject thiz, jint fd, jint context_size, jint threads, jboolean use_gpu, jint gpu_layers) {

    LOGI("Loading model from FileDescriptor %d (GPU: %s, layers: %d)", fd, use_gpu ? "ON" : "OFF", gpu_layers);

    llama_log_set(llama_log_callback_android, nullptr);

    llama_backend_init();
    ggml_backend_load_all();

    int dup_fd = dup(fd);
    if (dup_fd < 0) {
        LOGE("Failed to dup fd %d: errno=%d (%s)", fd, errno, strerror(errno));
        return 0;
    }

    FILE* file = fdopen(dup_fd, "rb");
    if (!file) {
        LOGE("Failed to fdopen fd %d: errno=%d (%s)", dup_fd, errno, strerror(errno));
        close(dup_fd);
        return 0;
    }

    llama_model_params model_params = llama_model_default_params();
    if (use_gpu) {
        model_params.n_gpu_layers = gpu_layers;
    } else {
        model_params.n_gpu_layers = 0;
    }

    llama_model * model = llama_model_load_from_file_ptr(file, model_params);

    if (!model) {
        LOGE("Failed to load model from FileDescriptor %d", fd);
        fclose(file);
        return 0;
    }

    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = context_size;
    ctx_params.n_threads = threads;
    ctx_params.n_threads_batch = threads;
    ctx_params.embeddings = true; // Enable embedding outputs on context

    llama_context * ctx = llama_init_from_model(model, ctx_params);
    if (!ctx) {
        LOGE("Failed to create context from FileDescriptor");
        llama_model_free(model);
        fclose(file);
        return 0;
    }

    LlamaSession* session = new LlamaSession();
    session->model = model;
    session->ctx = ctx;
    session->vocab = llama_model_get_vocab(model);

    LOGI("Model loaded successfully from FileDescriptor %d", fd);

    return reinterpret_cast<jlong>(session);
}

extern "C"
JNIEXPORT void JNICALL
Java_io_mobilegraph_runtime_backends_llama_LlamaNative_nativeClearKvCache(
        JNIEnv *env, jobject thiz, jlong model_pointer) {

    LlamaSession* session = reinterpret_cast<LlamaSession*>(model_pointer);
    if (session && session->ctx) {
        LOGI("Clearing KV cache memory");
        llama_memory_t mem = llama_get_memory(session->ctx);
        if (mem) {
            llama_memory_clear(mem, true);
        }
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_io_mobilegraph_runtime_backends_llama_LlamaNative_nativeUnloadModel(
        JNIEnv *env, jobject thiz, jlong model_pointer) {

    LlamaSession* session = reinterpret_cast<LlamaSession*>(model_pointer);
    if (session) {
        LOGI("Unloading model...");
        delete session;
        llama_backend_free();
    }
}

extern "C"
JNIEXPORT jstring JNICALL
Java_io_mobilegraph_runtime_backends_llama_LlamaNative_nativeGenerate(
        JNIEnv *env, jobject thiz, jlong model_pointer, jstring prompt, jint max_tokens,
        jfloat temp, jint top_k, jfloat top_p, jfloat penalty, jobject callback) {

    LlamaSession* session = reinterpret_cast<LlamaSession*>(model_pointer);
    if (!session || !session->ctx) return env->NewStringUTF("");

    const char *c_prompt = env->GetStringUTFChars(prompt, nullptr);

    // 1. Tokenize prompt
    std::vector<llama_token> tokens_list(strlen(c_prompt) + 1);
    int32_t n_tokens = llama_tokenize(session->vocab, c_prompt, strlen(c_prompt), tokens_list.data(), tokens_list.size(), true, true);
    if (n_tokens < 0) {
        tokens_list.resize(-n_tokens);
        n_tokens = llama_tokenize(session->vocab, c_prompt, strlen(c_prompt), tokens_list.data(), tokens_list.size(), true, true);
    }
    tokens_list.resize(n_tokens);

    // 2. Setup callback
    jclass callbackClass = env->GetObjectClass(callback);
    jmethodID invokeMethod = env->GetMethodID(callbackClass, "invoke", "(Ljava/lang/Object;)Ljava/lang/Object;");

    // 3. Initialize sampler
    llama_sampler * smpl = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(smpl, llama_sampler_init_top_k(top_k));
    llama_sampler_chain_add(smpl, llama_sampler_init_top_p(top_p, 1));
    llama_sampler_chain_add(smpl, llama_sampler_init_temp(temp));
    llama_sampler_chain_add(smpl, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    // 4. Decode prompt
    llama_batch batch = llama_batch_get_one(tokens_list.data(), tokens_list.size());
    if (llama_decode(session->ctx, batch)) {
        LOGE("Failed to decode prompt");
        llama_sampler_free(smpl);
        env->ReleaseStringUTFChars(prompt, c_prompt);
        return env->NewStringUTF("Error: Failed to decode prompt");
    }

    std::string result = "";
    llama_token curr_token = llama_sampler_sample(smpl, session->ctx, -1);

    // 5. Generation loop
    for (int i = 0; i < max_tokens; ++i) {
        if (llama_vocab_is_eog(session->vocab, curr_token)) break;

        char buf[256];
        int n_char = llama_token_to_piece(session->vocab, curr_token, buf, sizeof(buf), 0, true);
        if (n_char > 0) {
            std::string piece(buf, n_char);
            result += piece;

            if (callback) {
                jstring jpiece = env->NewStringUTF(piece.c_str());
                env->CallObjectMethod(callback, invokeMethod, jpiece);
                env->DeleteLocalRef(jpiece);
            }
        }

        batch = llama_batch_get_one(&curr_token, 1);
        if (llama_decode(session->ctx, batch)) {
            LOGE("Failed to decode token");
            break;
        }
        curr_token = llama_sampler_sample(smpl, session->ctx, -1);
    }

    llama_sampler_free(smpl);
    env->ReleaseStringUTFChars(prompt, c_prompt);
    return env->NewStringUTF(result.c_str());
}

extern "C"
JNIEXPORT jfloatArray JNICALL
Java_io_mobilegraph_runtime_backends_llama_LlamaNative_nativeEmbedding(
        JNIEnv *env, jobject thiz, jlong model_pointer, jstring text) {

    LlamaSession* session = reinterpret_cast<LlamaSession*>(model_pointer);
    if (!session || !session->ctx || !session->model) {
        LOGE("nativeEmbedding: session, context, or model is null");
        return nullptr;
    }

    const char *c_text = env->GetStringUTFChars(text, nullptr);
    int32_t text_len = strlen(c_text);

    // 1. Tokenize input text
    std::vector<llama_token> tokens_list(text_len + 1);
    int32_t n_tokens = llama_tokenize(session->vocab, c_text, text_len, tokens_list.data(), tokens_list.size(), true, true);
    if (n_tokens < 0) {
        tokens_list.resize(-n_tokens);
        n_tokens = llama_tokenize(session->vocab, c_text, text_len, tokens_list.data(), tokens_list.size(), true, true);
    }
    tokens_list.resize(n_tokens);

    env->ReleaseStringUTFChars(text, c_text);
    if (n_tokens == 0) {
        LOGE("nativeEmbedding: tokenization resulted in 0 tokens");
        return nullptr;
    }

    // 2. Enable embeddings mode on context
    llama_set_embeddings(session->ctx, true);

    // 3. Prepare batch with logits flag set on last token
    llama_batch batch = llama_batch_get_one(tokens_list.data(), tokens_list.size());
    std::vector<int8_t> logits(n_tokens, 0);
    logits[n_tokens - 1] = 1;
    batch.logits = logits.data();

    // 4. Decode text tokens
    int decode_res = llama_decode(session->ctx, batch);
    if (decode_res != 0) {
        LOGE("nativeEmbedding: llama_decode failed with code %d", decode_res);
        return nullptr;
    }

    // 5. Check pooling type and extract embedding vector
    enum llama_pooling_type pooling = llama_pooling_type(session->ctx);
    int32_t n_embd = llama_model_n_embd(session->model);
    LOGI("nativeEmbedding: n_tokens=%d, n_embd=%d, pooling_type=%d", n_tokens, n_embd, (int)pooling);

    const float * embd = nullptr;
    if (pooling != LLAMA_POOLING_TYPE_NONE && pooling != LLAMA_POOLING_TYPE_UNSPECIFIED) {
        embd = llama_get_embeddings_seq(session->ctx, 0);
    }

    if (!embd) {
        embd = llama_get_embeddings_ith(session->ctx, -1);
    }

    if (!embd) {
        embd = llama_get_embeddings(session->ctx);
    }

    if (!embd) {
        LOGE("nativeEmbedding: Failed to extract embedding vector (embd is null)");
        return nullptr;
    }

    // Debug check non-zero values
    int non_zero_count = 0;
    float sum_sq = 0.0f;
    for (int i = 0; i < n_embd; ++i) {
        if (embd[i] != 0.0f) non_zero_count++;
        sum_sq += embd[i] * embd[i];
    }

    LOGI("nativeEmbedding: Extracted %d float values (non-zero: %d/%d, L2 norm: %.4f). Sample: [%.4f, %.4f, %.4f]",
         n_embd, non_zero_count, n_embd, sqrtf(sum_sq),
         n_embd > 0 ? embd[0] : 0.0f,
         n_embd > 1 ? embd[1] : 0.0f,
         n_embd > 2 ? embd[2] : 0.0f);

    // 6. Copy to Java float array
    jfloatArray result = env->NewFloatArray(n_embd);
    env->SetFloatArrayRegion(result, 0, n_embd, reinterpret_cast<const jfloat*>(embd));

    return result;
}
