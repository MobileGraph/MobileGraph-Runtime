package io.mobilegraph.runtime.backends.llama

import io.mobilegraph.runtime.backends.BackendFactory
import io.mobilegraph.runtime.backends.InferenceBackend

public class LlamaBackendFactory : BackendFactory {
    override fun create(): InferenceBackend = LlamaBackend()
}
