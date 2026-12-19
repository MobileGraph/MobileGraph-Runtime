package io.mobilegraph.runtime.server.impl

import io.mobilegraph.runtime.common.RuntimeClock
import io.mobilegraph.runtime.common.RuntimeLogger
import io.mobilegraph.runtime.core.domain.RuntimeConfig
import io.mobilegraph.runtime.core.service.RuntimeManager
import io.mobilegraph.runtime.core.service.RuntimeState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Default [RuntimeManager].
 */
internal class DefaultRuntimeManager(
    private val logger: RuntimeLogger,
) : RuntimeManager {
    private val _state = MutableStateFlow(RuntimeState.CREATED)
    override val state: StateFlow<RuntimeState> = _state.asStateFlow()

    override suspend fun start(config: RuntimeConfig) {
        if (_state.value == RuntimeState.RUNNING) return
        _state.value = RuntimeState.STARTING
        _state.value = RuntimeState.RUNNING
    }

    override suspend fun stop() {
        if (_state.value != RuntimeState.RUNNING) return
        _state.value = RuntimeState.STOPPING
        _state.value = RuntimeState.STOPPED
    }

    override fun isRunning(): Boolean = _state.value == RuntimeState.RUNNING
}
