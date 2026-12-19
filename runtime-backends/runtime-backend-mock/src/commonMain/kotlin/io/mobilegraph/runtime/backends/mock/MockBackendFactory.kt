package io.mobilegraph.runtime.backends.mock

import io.mobilegraph.runtime.backends.BackendFactory
import io.mobilegraph.runtime.backends.InferenceBackend

/**
 * Factory for creating [MockInferenceBackend] instances.
 *
 * Register with [BackendRegistry] to make the mock backend
 * available for testing:
 *
 * ```kotlin
 * registry.register("mock", MockBackendFactory())
 * ```
 */
public class MockBackendFactory(
    private val tokenDelayMs: Long = 50L,
    private val defaultResponse: String? = null,
) : BackendFactory {

    override fun create(): InferenceBackend {
        return if (defaultResponse != null) {
            MockInferenceBackend(
                tokenDelayMs = tokenDelayMs,
                defaultResponse = defaultResponse,
            )
        } else {
            MockInferenceBackend(tokenDelayMs = tokenDelayMs)
        }
    }
}
