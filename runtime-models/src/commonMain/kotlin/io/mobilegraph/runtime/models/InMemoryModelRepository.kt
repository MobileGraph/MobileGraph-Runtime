package io.mobilegraph.runtime.models

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory implementation of [ModelRepository] for registering and discovering models.
 */
public open class InMemoryModelRepository : ModelRepository {

    private val mutex = Mutex()
    private val directories = mutableListOf<String>()
    private val models = mutableMapOf<String, ModelDescriptor>()

    override suspend fun discoverModels(): List<ModelDescriptor> = mutex.withLock {
        models.values.toList()
    }

    override suspend fun findModel(modelId: String): ModelDescriptor? = mutex.withLock {
        models[modelId]
    }

    override fun addSearchDirectory(directoryPath: String) {
        if (!directories.contains(directoryPath)) {
            directories.add(directoryPath)
        }
    }

    override fun searchDirectories(): List<String> = directories.toList()

    /**
     * Registers a model descriptor in the repository.
     */
    public fun registerModel(descriptor: ModelDescriptor) {
        models[descriptor.id] = descriptor
    }

    /**
     * Removes a model descriptor from the repository.
     */
    public fun unregisterModel(modelId: String) {
        models.remove(modelId)
    }

    /**
     * Clears all registered models.
     */
    public fun clear() {
        models.clear()
    }
}
