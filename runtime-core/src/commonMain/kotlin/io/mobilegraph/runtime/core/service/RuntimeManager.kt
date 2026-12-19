package io.mobilegraph.runtime.core.service

import io.mobilegraph.runtime.core.domain.RuntimeConfig
import kotlinx.coroutines.flow.StateFlow

/**
 * The top-level runtime lifecycle manager.
 *
 * Coordinates startup, shutdown, and health monitoring
 * of all runtime subsystems.
 */
public interface RuntimeManager {
    /**
     * The current runtime state as an observable flow.
     */
    public val state: StateFlow<RuntimeState>

    /**
     * Starts the runtime with the given configuration.
     *
     * Initializes all subsystems (model manager, backends, server, etc.)
     * and transitions to [RuntimeState.Running].
     */
    public suspend fun start(config: RuntimeConfig)

    /**
     * Gracefully shuts down the runtime.
     *
     * Unloads models, drains the request queue, stops the server,
     * and transitions to [RuntimeState.Stopped].
     */
    public suspend fun stop()

    /**
     * Returns true if the runtime is currently running.
     */
    public fun isRunning(): Boolean
}

/**
 * Represents the lifecycle state of the runtime.
 */
public enum class RuntimeState {
    /** The runtime has not been started. */
    CREATED,

    /** The runtime is initializing. */
    STARTING,

    /** The runtime is fully operational. */
    RUNNING,

    /** The runtime is shutting down. */
    STOPPING,

    /** The runtime has been stopped. */
    STOPPED,

    /** The runtime encountered a fatal error. */
    ERROR,
}
