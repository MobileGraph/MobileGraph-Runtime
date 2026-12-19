package io.mobilegraph.runtime.models

/**
 * Repository for discovering models available on device.
 *
 * Scans configured directories for model files and returns
 * their descriptors.
 */
public interface ModelRepository {

    /**
     * Discovers all available models on device.
     *
     * @return list of model descriptors found
     */
    public suspend fun discoverModels(): List<ModelDescriptor>

    /**
     * Finds a specific model by ID.
     *
     * @param modelId the model identifier
     * @return the model descriptor, or null if not found
     */
    public suspend fun findModel(modelId: String): ModelDescriptor?

    /**
     * Adds a directory to scan for models.
     *
     * @param directoryPath absolute path to the directory
     */
    public fun addSearchDirectory(directoryPath: String)

    /**
     * Returns the list of directories being scanned.
     */
    public fun searchDirectories(): List<String>
}
