package io.mobilegraph.runtime.models

import io.mobilegraph.runtime.common.RuntimeLogger
import io.mobilegraph.runtime.common.RuntimeResult
import io.mobilegraph.runtime.common.platformLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Default implementation of [ModelManager] with state tracking, logging, and concurrency control.
 *
 * Ensures only a single model is loaded at any given time.
 */
public open class DefaultModelManager(
    private val logger: RuntimeLogger = platformLogger(),
    private val onLoadModel: (suspend (ModelDescriptor) -> RuntimeResult<Unit>)? = null,
    private val onUnloadModel: (suspend (ModelDescriptor) -> RuntimeResult<Unit>)? = null,
) : ModelManager {

    private val mutex = Mutex()
    private var _activeModel: ModelDescriptor? = null
    private val _modelState = MutableStateFlow<ModelState>(ModelState.Idle)

    override val modelState: StateFlow<ModelState> = _modelState.asStateFlow()

    override suspend fun loadModel(descriptor: ModelDescriptor): RuntimeResult<Unit> = mutex.withLock {
        // If already loaded the same model, return success
        if (_activeModel?.id == descriptor.id && _modelState.value is ModelState.Ready) {
            logger.i(TAG) { "Model ${descriptor.id} is already loaded and ready" }
            return RuntimeResult.success(Unit)
        }

        // Unload previous model if exists
        val current = _activeModel
        if (current != null) {
            logger.i(TAG) { "Unloading previous active model: ${current.id}" }
            _modelState.value = ModelState.Unloading(current.id)
            onUnloadModel?.invoke(current)
            _activeModel = null
            _modelState.value = ModelState.Idle
        }

        logger.i(TAG) { "Loading model: ${descriptor.id} (Path: ${descriptor.path}, Size: ${descriptor.displaySize})" }
        _modelState.value = ModelState.Loading(descriptor.id)

        val result = onLoadModel?.invoke(descriptor) ?: RuntimeResult.success(Unit)

        return result.fold(
            onSuccess = {
                _activeModel = descriptor
                _modelState.value = ModelState.Ready(descriptor.id)
                logger.i(TAG) { "Model loaded successfully and ready for inference: ${descriptor.id}" }
                RuntimeResult.success(Unit)
            },
            onFailure = { error ->
                logger.e(TAG, error) { "Failed to load model: ${descriptor.id}" }
                _modelState.value = ModelState.Error(descriptor.id, error)
                RuntimeResult.failure(error)
            },
        )
    }

    override suspend fun unloadModel(): RuntimeResult<Unit> = mutex.withLock {
        val current = _activeModel ?: return RuntimeResult.success(Unit)

        logger.i(TAG) { "Unloading active model: ${current.id}" }
        _modelState.value = ModelState.Unloading(current.id)
        val result = onUnloadModel?.invoke(current) ?: RuntimeResult.success(Unit)
        _activeModel = null
        _modelState.value = ModelState.Idle
        logger.i(TAG) { "Model unloaded successfully: ${current.id}. C++ RAM reclaimed." }
        return result
    }

    override fun activeModel(): ModelDescriptor? = _activeModel

    override fun isModelReady(): Boolean = _modelState.value is ModelState.Ready

    /**
     * Directly marks a model as active and ready (useful for builder initialization).
     */
    public fun setActiveModel(descriptor: ModelDescriptor) {
        _activeModel = descriptor
        _modelState.value = ModelState.Ready(descriptor.id)
        logger.i(TAG) { "Marked model active: ${descriptor.id}" }
    }

    private companion object {
        const val TAG = "DefaultModelManager"
    }
}
