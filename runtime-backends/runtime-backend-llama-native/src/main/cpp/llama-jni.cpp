#include <jni.h>
#include <string>
#include <vector>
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
