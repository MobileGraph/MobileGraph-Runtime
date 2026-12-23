package io.mobilegraph.runtime.server

import io.ktor.server.cio.*
import io.ktor.server.engine.*
import io.mobilegraph.runtime.backends.BackendConfig
import io.mobilegraph.runtime.backends.BackendNegotiator
import io.mobilegraph.runtime.backends.BackendRegistry
import io.mobilegraph.runtime.backends.InferenceBackend
import io.mobilegraph.runtime.common.ByteSize
import io.mobilegraph.runtime.common.RuntimeException
import io.mobilegraph.runtime.common.RuntimeLogger
import io.mobilegraph.runtime.common.RuntimeResult
import io.mobilegraph.runtime.common.SystemClock
import io.mobilegraph.runtime.common.platformLogger
import io.mobilegraph.runtime.core.domain.RuntimeConfig
import io.mobilegraph.runtime.core.service.ContextManager
import io.mobilegraph.runtime.core.service.EmbeddingService
import io.mobilegraph.runtime.core.service.GenerationService
import io.mobilegraph.runtime.core.service.MemoryManager
import io.mobilegraph.runtime.core.service.MetricsCollector
import io.mobilegraph.runtime.core.service.ModelService
import io.mobilegraph.runtime.core.service.PerformanceBenchmarker
import io.mobilegraph.runtime.core.service.RequestQueue
import io.mobilegraph.runtime.core.service.RuntimeManager
import io.mobilegraph.runtime.core.service.SessionManager
import io.mobilegraph.runtime.models.DefaultModelManager
import io.mobilegraph.runtime.models.FileSystemModelRepository
import io.mobilegraph.runtime.models.InMemoryModelRepository
import io.mobilegraph.runtime.models.ModelDescriptor
import io.mobilegraph.runtime.models.ModelManager
import io.mobilegraph.runtime.models.ModelRepository
import io.mobilegraph.runtime.server.impl.DefaultContextManager
import io.mobilegraph.runtime.server.impl.DefaultEmbeddingService
import io.mobilegraph.runtime.server.impl.DefaultGenerationService
import io.mobilegraph.runtime.server.impl.DefaultHealthService
import io.mobilegraph.runtime.server.impl.DefaultMemoryManager
import io.mobilegraph.runtime.server.impl.DefaultMetricsCollector
import io.mobilegraph.runtime.server.impl.DefaultModelService
import io.mobilegraph.runtime.server.impl.DefaultRequestQueue
import io.mobilegraph.runtime.server.impl.DefaultRuntimeManager
import io.mobilegraph.runtime.server.impl.DefaultSessionManager
import io.mobilegraph.runtime.server.routes.configureBenchmarkRoutes
import io.mobilegraph.runtime.server.routes.configureChatCompletionRoutes
import io.mobilegraph.runtime.server.routes.configureEmbeddingRoutes
import io.mobilegraph.runtime.server.routes.configureHealthRoutes
import io.mobilegraph.runtime.server.routes.configureModelRoutes
import io.mobilegraph.runtime.server.routes.configureServerPlugins
import io.mobilegraph.runtime.server.routes.configureSessionRoutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Embedded HTTP Server running MobileGraph Runtime.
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
    private var currentRequestedBackendName: String? = null
    private val modelRepository: ModelRepository = FileSystemModelRepository()
    private val memoryManager: MemoryManager = DefaultMemoryManager(ByteSize(config.maxMemoryBytes))

    private val modelManager: ModelManager = DefaultModelManager(
        logger = logger,
        onLoadModel = { descriptor ->
            try {
                val modelSize = ByteSize(descriptor.sizeBytes)
                if (descriptor.sizeBytes > 0 && memoryManager.wouldExceedBudget(modelSize)) {
                    logger.e("RuntimeServer") { "Cannot load model ${descriptor.id}: size (${descriptor.displaySize}) exceeds memory budget (${memoryManager.memoryBudget()})" }
                    return@DefaultModelManager RuntimeResult.failure(
                        RuntimeException.InsufficientMemory(
                            requiredBytes = descriptor.sizeBytes,
                            availableBytes = memoryManager.availableMemory().bytes,
                        ),
                    )
                }

                val targetBackendName = currentRequestedBackendName
                    ?: if (backendRegistry.hasBackend("llama")) "llama" else (backendRegistry.availableBackends().firstOrNull() ?: "llama")

                logger.i("RuntimeServer") { "Instantiating backend '$targetBackendName' for model ${descriptor.id}" }
                val backend = backendRegistry.create(targetBackendName)
                backend.loadModel(
                    modelPath = descriptor.path,
                    config = BackendConfig(
                        threadCount = config.threadCount,
                        contextLength = config.contextLength,
                    ),
                )
                activeBackend = backend
                if (descriptor.sizeBytes > 0) {
                    memoryManager.recordAllocation(modelSize)
                }
                RuntimeResult.success(Unit)
            } catch (e: RuntimeException) {
                RuntimeResult.failure(e)
            } catch (e: Exception) {
                RuntimeResult.failure(RuntimeException.InternalError(e))
            } finally {
                currentRequestedBackendName = null
            }
        },
        onUnloadModel = { descriptor ->
            activeBackend?.unloadModel()
            activeBackend = null
            if (descriptor.sizeBytes > 0) {
                memoryManager.recordDeallocation(ByteSize(descriptor.sizeBytes))
            }
            RuntimeResult.success(Unit)
        },
    )

    private val sessionManager: SessionManager = DefaultSessionManager()
    private val contextManager: ContextManager = DefaultContextManager()
    private val requestQueue: RequestQueue = DefaultRequestQueue(config.maxQueueSize)
    private val clock = SystemClock
    private val metricsCollector: MetricsCollector = DefaultMetricsCollector(clock)

    private val modelService: ModelService = DefaultModelService(
        modelManager = modelManager,
        modelRepository = modelRepository,
        clock = clock,
    )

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

    private val backendNegotiator = BackendNegotiator(backendRegistry)

    private val healthService = DefaultHealthService(
        runtimeManager = runtimeManager,
        sessionManager = sessionManager,
        clock = clock,
        activeModelProvider = { modelManager.activeModel()?.id },
        queueDepthProvider = { requestQueue.queueDepth() },
    )

    private val benchmarker = PerformanceBenchmarker(
        generationService = generationService,
        memoryManager = memoryManager,
        modelService = modelService,
    )

    /**
     * Starts the runtime server.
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
     * Loads a model by ID, automatically negotiating the backend if not specified.
     */
    public suspend fun loadModel(modelId: String, backendName: String? = null) {
        val descriptor = modelRepository.findModel(modelId)
            ?: throw RuntimeException.ModelNotFound(modelId)

        val selectedBackend = if (!backendName.isNullOrBlank()) {
            backendName
        } else {
            val negotiation = backendNegotiator.negotiate(descriptor)
            logger.i(TAG) { "Negotiated backend '${negotiation.backendName}' for model $modelId (Confidence: ${(negotiation.confidence * 100).toInt()}%, Reason: ${negotiation.reason})" }
            negotiation.backendName
        }

        currentRequestedBackendName = selectedBackend
        modelManager.loadModel(descriptor).getOrThrow()

        logger.i(TAG) { "Model loaded: $modelId (backend: $selectedBackend)" }
    }

    private fun configureServer(application: io.ktor.server.application.Application) {
        application.apply {
            configureServerPlugins(config, logger)
            configureChatCompletionRoutes(generationService, requestQueue, metricsCollector)
            configureEmbeddingRoutes(embeddingService)
            configureModelRoutes(modelService)
            configureSessionRoutes(sessionManager)
            configureBenchmarkRoutes(benchmarker)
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
    public fun addModelDirectory(directoryPath: String) {
        repository.addSearchDirectory(directoryPath)
    }
}
