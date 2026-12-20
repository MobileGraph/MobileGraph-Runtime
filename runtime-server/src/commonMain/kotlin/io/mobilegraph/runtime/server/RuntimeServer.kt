package io.mobilegraph.runtime.server

import io.ktor.server.cio.*
import io.ktor.server.engine.*
import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.backends.BackendRegistry
import io.mobilegraph.runtime.backends.InferenceBackend
import io.mobilegraph.runtime.common.*
import io.mobilegraph.runtime.core.domain.RuntimeConfig
import io.mobilegraph.runtime.core.service.*
import io.mobilegraph.runtime.models.*
import io.mobilegraph.runtime.server.impl.*
import io.mobilegraph.runtime.server.routes.*
import kotlinx.coroutines.*

/**
 * The main entry point for MobileGraph Runtime.
 *
 * [RuntimeServer] is the composition root that wires together all
 * runtime subsystems and exposes them through a Ktor HTTP server.
 *
 * Usage:
 * ```kotlin
 * val server = RuntimeServer(config) {
 *     registerBackend("mock", MockBackendFactory())
 * }
 * server.start()
 * // ... later ...
 * server.stop()
 * ```
 */
public class RuntimeServer(
    private val config: RuntimeConfig = RuntimeConfig(),
    private val logger: RuntimeLogger = platformLogger(),
    private val setup: RuntimeServerBuilder.() -> Unit = {},
) {
    private var engine: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // --- Subsystems ---
    private val backendRegistry = BackendRegistry()
    private var activeBackend: InferenceBackend? = null
    private val modelRepository: ModelRepository = FileSystemModelRepository()
    private val modelManager: ModelManager = DefaultModelManager(
        onLoadModel = { descriptor ->
            try {
                // Create and configure backend
                val backend = backendRegistry.create("llama") // Default to llama for now or use descriptor info
                backend.loadModel(
                    modelPath = descriptor.path,
                    config = BackendConfig(
                        threadCount = config.threadCount,
                        contextLength = config.contextLength,
                    ),
                )
                activeBackend = backend
                RuntimeResult.success(Unit)
            } catch (e: Exception) {
                RuntimeResult.failure(RuntimeException.InternalError(e))
            }
        },
        onUnloadModel = {
            activeBackend?.unloadModel()
            activeBackend = null
            RuntimeResult.success(Unit)
        },
    )
    private val sessionManager: SessionManager = DefaultSessionManager()
    private val contextManager: ContextManager = DefaultContextManager()
    private val memoryManager: MemoryManager = DefaultMemoryManager(ByteSize(config.maxMemoryBytes))
    private val requestQueue: RequestQueue = DefaultRequestQueue(config.maxQueueSize)
    private val clock: RuntimeClock = SystemClock
    private val metricsCollector: MetricsCollector = DefaultMetricsCollector(clock)

    private val generationService: GenerationService = DefaultGenerationService(
        backendProvider = { activeBackend },
        modelServiceProvider = { modelService },
        clock = clock,
    )
    private val embeddingService: EmbeddingService = DefaultEmbeddingService(
        backendProvider = { activeBackend },
        modelServiceProvider = { modelService },
    )
    private val runtimeManager: RuntimeManager = DefaultRuntimeManager(
        logger = logger,
    )
    private val modelService: ModelService = DefaultModelService(
        modelManager = modelManager,
        modelRepository = modelRepository,
        clock = clock,
    )
    private val healthService: DefaultHealthService = DefaultHealthService(
        runtimeManager = runtimeManager,
        sessionManager = sessionManager,
        clock = clock,
        activeModelProvider = { modelManager.activeModel()?.id },
        queueDepthProvider = { requestQueue.queueDepth() },
    )

    /**
     * Starts the runtime server.
     *
     * This will:
     * 1. Apply the builder configuration (register backends, add models, etc.)
     * 2. Start the Ktor HTTP server
     * 3. Transition to RUNNING state
     */
    public fun start(wait: Boolean = false) {
        val builder = RuntimeServerBuilder(backendRegistry, modelRepository)
        builder.setup()

        logger.i(TAG) { "Starting MobileGraph Runtime on ${config.host}:${config.port}" }

        engine = embeddedServer(CIO, port = config.port, host = config.host) {
            configureServer(this)
        }

        engine?.start(wait = wait)
        healthService.recordStart()
        logger.i(TAG) { "MobileGraph Runtime is running at http://${config.host}:${config.port}" }
    }

    /**
     * Stops the runtime server.
     */
    public fun stop(gracePeriodMs: Long = 1000, timeoutMs: Long = 5000) {
        logger.i(TAG) { "Stopping MobileGraph Runtime..." }
        scope.launch {
            activeBackend?.unloadModel()
        }
        engine?.stop(gracePeriodMs, timeoutMs)
        scope.cancel()
        logger.i(TAG) { "MobileGraph Runtime stopped" }
    }

    /**
     * Registers a model descriptor into the model repository.
     */
    public fun registerModel(descriptor: ModelDescriptor) {
        (modelRepository as? FileSystemModelRepository)?.registerModel(descriptor)
        (modelRepository as? InMemoryModelRepository)?.registerModel(descriptor)
    }

    /**
     * Loads a model by ID and makes it available for inference.
     */
    public suspend fun loadModel(modelId: String, backendName: String) {
        val descriptor = modelRepository.findModel(modelId)
            ?: throw RuntimeException.ModelNotFound(modelId)

        modelManager.loadModel(descriptor).getOrThrow()

        logger.i(TAG) { "Model loaded: $modelId (backend: $backendName)" }
    }

    private fun configureServer(application: io.ktor.server.application.Application) {
        application.apply {
            configureServerPlugins(config, logger)
            configureChatCompletionRoutes(generationService, requestQueue, metricsCollector)
            configureEmbeddingRoutes(embeddingService)
            configureModelRoutes(modelService)
            configureSessionRoutes(sessionManager)
            configureHealthRoutes(healthService)
        }
    }

    private companion object {
        const val TAG = "RuntimeServer"
    }
}

/**
 * Builder for configuring the runtime server before startup.
 */
public class RuntimeServerBuilder(
    private val registry: BackendRegistry,
    private val repository: ModelRepository,
) {
    /**
     * Registers an inference backend.
     */
    public fun registerBackend(name: String, factory: io.mobilegraph.runtime.backends.BackendFactory) {
        registry.register(name, factory)
    }

    /**
     * Adds a directory to scan for models.
     */
    public fun addModelDirectory(path: String) {
        repository.addSearchDirectory(path)
    }

    /**
     * Registers a model manually.
     */
    public fun registerModel(descriptor: ModelDescriptor) {
        (repository as? InMemoryModelRepository)?.registerModel(descriptor)
    }
}
