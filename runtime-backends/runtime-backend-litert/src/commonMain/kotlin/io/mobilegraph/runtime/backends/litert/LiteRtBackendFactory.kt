package io.mobilegraph.runtime.backends.litert

import io.mobilegraph.runtime.backends.BackendFactory
import io.mobilegraph.runtime.backends.InferenceBackend

public class LiteRtBackendFactory : BackendFactory {
    override fun create(): InferenceBackend = LiteRtBackend()
}
