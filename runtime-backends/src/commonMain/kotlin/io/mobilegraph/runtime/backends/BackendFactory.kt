package io.mobilegraph.runtime.backends

/**
 * Factory for creating [InferenceBackend] instances.
 *
 * Each backend implementation provides its own factory.
 * Factories are registered with [BackendRegistry].
 */
public interface BackendFactory {

    /**
     * Creates a new backend instance.
     */
    public fun create(): InferenceBackend
}
