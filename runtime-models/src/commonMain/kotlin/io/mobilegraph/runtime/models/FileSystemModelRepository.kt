package io.mobilegraph.runtime.models

import io.mobilegraph.runtime.common.RuntimeLogger
import io.mobilegraph.runtime.common.platformLogger
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * File system implementation of [ModelRepository] that scans configured directories
 * for available model files (.gguf, .tflite, .onnx, etc.).
 */
public open class FileSystemModelRepository(
    initialDirectories: List<String> = emptyList(),
    private val logger: RuntimeLogger = platformLogger(),
) : ModelRepository {

    private val mutex = Mutex()
    private val directories = mutableListOf<String>()
    private val manualModels = mutableMapOf<String, ModelDescriptor>()

    init {
        directories.addAll(initialDirectories)
    }

    override suspend fun discoverModels(): List<ModelDescriptor> = mutex.withLock {
        val discovered = mutableMapOf<String, ModelDescriptor>()

        for (dir in directories) {
            logger.d(TAG) { "Scanning directory for model files: $dir" }
            val files = scanDirectoryFiles(dir)
            for (file in files) {
                val format = ModelFormat.fromPath(file.name)
                if (format != ModelFormat.UNKNOWN) {
                    val id = file.name.substringBeforeLast('.')
                    if (id.isNotEmpty() && !discovered.containsKey(id)) {
                        val quant = QuantizationDetector.detect(file.name)
                        logger.i(TAG) { "Discovered model: $id (Format: ${format.displayName}, Quant: ${quant ?: "Unknown"})" }
                        discovered[id] = ModelDescriptor(
                            id = id,
                            path = file.absolutePath,
                            format = format,
                            sizeBytes = file.sizeBytes,
                            quantization = quant,
                            displayName = id,
                        )
                    }
                }
            }
        }

        for ((id, model) in manualModels) {
            discovered[id] = model
        }

        logger.i(TAG) { "Model discovery complete. Total models available: ${discovered.size}" }
        discovered.values.toList()
    }

    override suspend fun findModel(modelId: String): ModelDescriptor? {
        val models = discoverModels()
        return models.find { it.id == modelId }
    }

    override fun addSearchDirectory(directoryPath: String) {
        if (directoryPath.isNotBlank() && !directories.contains(directoryPath)) {
            directories.add(directoryPath)
            logger.i(TAG) { "Added model search directory: $directoryPath" }
        }
    }

    override fun searchDirectories(): List<String> = directories.toList()

    /**
     * Manually registers a model descriptor in the repository.
     */
    public fun registerModel(descriptor: ModelDescriptor) {
        manualModels[descriptor.id] = descriptor
        logger.i(TAG) { "Registered model descriptor: ${descriptor.id} at ${descriptor.path}" }
    }

    /**
     * Unregisters a model descriptor by ID.
     */
    public fun unregisterModel(modelId: String) {
        manualModels.remove(modelId)
    }

    /**
     * Clears all manually registered models and search directories.
     */
    public fun clear() {
        directories.clear()
        manualModels.clear()
    }

    private companion object {
        const val TAG = "FileSystemModelRepo"
    }
}
