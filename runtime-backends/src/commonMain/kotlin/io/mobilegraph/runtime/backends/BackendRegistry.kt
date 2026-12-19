package io.mobilegraph.runtime.backends

import io.mobilegraph.runtime.common.RuntimeException

/**
 * Registry for discovering and managing available inference backends.
 *
 * Backends register themselves via [register] and are looked up
 * by name when needed. This enables the plugin architecture
 * where new backends can be added without modifying existing code.
 */
public class BackendRegistry {
    private val backends = mutableMapOf<String, BackendFactory>()

    /**
     * Registers a backend factory under the given name.
     *
     * @param name unique backend name (e.g., "llama.cpp")
     * @param factory the factory that creates backend instances
     * @throws IllegalStateException if a backend with this name is already registered
     */
    public fun register(
        name: String,
        factory: BackendFactory,
    ) {
        require(!backends.containsKey(name)) {
            "Backend already registered: $name"
        }
        backends[name] = factory
    }

    /**
     * Creates a backend instance by name.
     *
     * @param name the backend name
     * @return a new [InferenceBackend] instance
     * @throws RuntimeException.BackendNotAvailable if no backend is registered with this name
     */
    public fun create(name: String): InferenceBackend {
        val factory =
            backends[name]
                ?: throw RuntimeException.BackendNotAvailable(name)
        return factory.create()
    }

    /**
     * Returns the names of all registered backends.
     */
    public fun availableBackends(): Set<String> = backends.keys.toSet()

    /**
     * Returns true if a backend with the given name is registered.
     */
    public fun hasBackend(name: String): Boolean = backends.containsKey(name)

    /**
     * Unregisters a backend by name.
     */
    public fun unregister(name: String) {
        backends.remove(name)
    }

    /**
     * Unregisters all backends.
     */
    public fun clear() {
        backends.clear()
    }
}
