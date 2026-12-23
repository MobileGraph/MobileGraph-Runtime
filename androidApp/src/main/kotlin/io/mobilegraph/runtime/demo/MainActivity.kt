package io.mobilegraph.runtime.demo

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import io.mobilegraph.runtime.backends.llama.LlamaBackendFactory
import io.mobilegraph.runtime.backends.mock.MockBackendFactory
import io.mobilegraph.runtime.core.domain.RuntimeConfig
import io.mobilegraph.runtime.models.ModelDescriptor
import io.mobilegraph.runtime.models.ModelFormat
import io.mobilegraph.runtime.server.RuntimeServer
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Demo Launcher & Benchmarking Interface for MobileGraph Runtime.
 *
 * Scans phone storage (appFilesDir and Downloads) for .gguf models,
 * allows model selection via Spinner, and measures TTFT (Time To First Token)
 * and TPS (Tokens Per Second) during streaming inference.
 */
class MainActivity : Activity() {

    private var server: RuntimeServer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private lateinit var statusText: TextView
    private lateinit var metricsText: TextView
    private lateinit var modelSpinner: Spinner
    private lateinit var pathInput: EditText
    private lateinit var loadButton: Button
    private lateinit var refreshButton: Button
    private lateinit var chatContainer: LinearLayout
    private lateinit var chatScrollView: ScrollView
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button

    private val discoveredModels = mutableListOf<File>()
    private val conversationHistory = mutableListOf<io.mobilegraph.runtime.core.domain.ChatMessage>()
    private var activeModelId: String = "mock-model"
    private var isGenerating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        checkStoragePermissions()
        setupUI()
        scanAvailableModels()
        startRuntimeServer()
    }

    private fun checkStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    startActivity(intent)
                }
            }
        }
    }

    private fun scanAvailableModels() {
        discoveredModels.clear()
        val modelNames = mutableListOf<String>()

        val searchDirs = listOfNotNull(
            getExternalFilesDir(null),
            File("/sdcard/Download"),
            File("/sdcard/Documents"),
        )

        for (dir in searchDirs) {
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles { _, name -> name.endsWith(".gguf", ignoreCase = true) }?.forEach { file ->
                    if (!discoveredModels.any { it.absolutePath == file.absolutePath }) {
                        discoveredModels.add(file)
                        val sizeMb = file.length() / (1024 * 1024)
                        modelNames.add("📦 ${file.nameWithoutExtension} ($sizeMb MB)")
                    }
                }
            }
        }

        if (discoveredModels.isEmpty()) {
            modelNames.add("⚠️ No .gguf files found (Mock Backend active)")
        }

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, modelNames).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        modelSpinner.adapter = adapter

        if (discoveredModels.isNotEmpty()) {
            pathInput.setText(discoveredModels.first().absolutePath)
        }
    }

    private fun startRuntimeServer() {
        scope.launch {
            try {
                // Optimized for high-performance mobile chips (e.g. Snapdragon 8 Gen 3 / S21 FE)
                val config = RuntimeConfig(
                    host = "0.0.0.0",
                    port = 8080,
                    threadCount = 6, // 6 Performance Cores
                    contextLength = 1024,
                )

                server = RuntimeServer(config) {
                    registerBackend("mock", MockBackendFactory())
                    registerBackend("llama", LlamaBackendFactory())

                    addModelDirectory(getExternalFilesDir(null)?.absolutePath ?: "")
                    addModelDirectory("/sdcard/Download")
                    addModelDirectory("/sdcard/Documents")
                }

                withContext(Dispatchers.IO) {
                    server?.start(wait = false)

                    // Register default mock model
                    val mockDescriptor = ModelDescriptor(
                        id = "mock-model",
                        path = "mock://model",
                        format = ModelFormat.GGUF,
                        sizeBytes = 0L,
                    )
                    server?.registerModel(mockDescriptor)
                    server?.loadModel("mock-model", "mock")
                }

                updateStatus("✅ Server Running on http://localhost:8080\nActive Model: mock-model (Mock Backend)")

                // Fetch auto-discovered models from GET /v1/models REST endpoint
                fetchDiscoveredModelsFromApi()
            } catch (e: Exception) {
                updateStatus("❌ Server Error: ${e.message}")
            }
        }
    }

    /**
     * Demonstrates Model Auto-Discovery by querying the OpenAI-compatible GET /v1/models REST endpoint!
     */
    private fun fetchDiscoveredModelsFromApi() {
        scope.launch {
            val models = withContext(Dispatchers.IO) {
                queryModelsEndpoint()
            }

            discoveredModels.clear()
            val dropdownNames = mutableListOf<String>()

            for (modelId in models) {
                val appDir = getExternalFilesDir(null)?.absolutePath ?: "/sdcard/Download"
                val appFile = File(appDir, "$modelId.gguf")
                val downloadFile = File("/sdcard/Download", "$modelId.gguf")
                val file = if (appFile.exists()) appFile else downloadFile
                discoveredModels.add(file)

                val sizeMb = if (file.exists()) file.length() / (1024 * 1024) else 0L
                dropdownNames.add("📦 $modelId ($sizeMb MB)")
            }

            if (discoveredModels.isEmpty()) {
                dropdownNames.add("⚠️ No .gguf files found (Mock Backend active)")
            }

            val adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_item, dropdownNames).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            modelSpinner.adapter = adapter

            if (discoveredModels.isNotEmpty()) {
                pathInput.setText(discoveredModels.first().absolutePath)
            }
        }
    }

    private fun queryModelsEndpoint(): List<String> {
        val modelIds = mutableListOf<String>()
        try {
            val url = URL("http://127.0.0.1:8080/v1/models")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 3000
            conn.readTimeout = 3000

            if (conn.responseCode == 200) {
                val jsonStr = conn.inputStream.bufferedReader().readText()
                val jsonObj = JSONObject(jsonStr)
                val dataArray = jsonObj.optJSONArray("data")
                if (dataArray != null) {
                    for (i in 0 until dataArray.length()) {
                        val item = dataArray.getJSONObject(i)
                        val id = item.optString("id")
                        if (id.isNotEmpty() && id != "mock-model") {
                            modelIds.add(id)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore if server isn't ready
        }
        return modelIds
    }

    private fun setupUI() {
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F5F5F7"))
            fitsSystemWindows = true
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            rootLayout.setOnApplyWindowInsetsListener { view, insets ->
                val sysInsets = insets.getInsets(
                    android.view.WindowInsets.Type.statusBars() or
                        android.view.WindowInsets.Type.navigationBars() or
                        android.view.WindowInsets.Type.ime(),
                )
                view.setPadding(sysInsets.left, sysInsets.top, sysInsets.right, sysInsets.bottom)
                insets
            }
        }

        // Header View
        val headerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = createCardBackground(Color.WHITE, dp(12))
            elevation = dp(4).toFloat()
        }

        val titleText = TextView(this).apply {
            text = "⚡ MobileGraph LLM Runtime"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1C1C1E"))
        }

        statusText = TextView(this).apply {
            text = "Initializing server..."
            textSize = 12f
            setTextColor(Color.parseColor("#666666"))
            setPadding(0, dp(2), 0, dp(4))
        }

        metricsText = TextView(this).apply {
            text = "📊 Benchmarks: TTFT: -- ms | Speed: -- tokens/sec"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#007AFF"))
            setPadding(0, 0, 0, dp(8))
        }

        // Dropdown Row
        val spinnerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
        }

        modelSpinner = Spinner(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (position in discoveredModels.indices) {
                        pathInput.setText(discoveredModels[position].absolutePath)
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
        spinnerRow.addView(modelSpinner)

        // Toolbar Buttons Row
        val toolbarButtonsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(8))
        }

        refreshButton = Button(this).apply {
            text = "🔄 Scan"
            textSize = 11f
            setTextColor(Color.parseColor("#007AFF"))
            background = createCardBackground(Color.parseColor("#E5F1FF"), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                setMargins(0, 0, dp(4), 0)
            }
            setOnClickListener { fetchDiscoveredModelsFromApi() }
        }

        val hfStoreButton = Button(this).apply {
            text = "🤗 Store"
            textSize = 11f
            setTextColor(Color.parseColor("#FF9500"))
            background = createCardBackground(Color.parseColor("#FFF4E5"), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            setOnClickListener {
                startActivity(Intent(this@MainActivity, HFDownloadActivity::class.java))
            }
        }

        val mediaPipeDemoButton = Button(this).apply {
            text = "🔴 LiteRT-LM"
            textSize = 11f
            setTextColor(Color.parseColor("#FF3B30"))
            background = createCardBackground(Color.parseColor("#FFE5E5"), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }
            setOnClickListener {
                startActivity(Intent(this@MainActivity, LiteRtDemoActivity::class.java))
            }
        }

        val benchmarkButton = Button(this).apply {
            text = "⚡ Bench"
            textSize = 11f
            setTextColor(Color.parseColor("#34C759"))
            background = createCardBackground(Color.parseColor("#EAF9EC"), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                setMargins(dp(4), 0, 0, 0)
            }
            setOnClickListener { onBenchmarkClicked() }
        }

        toolbarButtonsRow.addView(refreshButton)
        toolbarButtonsRow.addView(hfStoreButton)
        toolbarButtonsRow.addView(mediaPipeDemoButton)
        toolbarButtonsRow.addView(benchmarkButton)

        // Path Input Row
        val pathInputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
        }

        pathInput = EditText(this).apply {
            hint = "Path to .gguf file..."
            textSize = 12f
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = createCardBackground(Color.parseColor("#F0F0F2"), dp(8))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        pathInputRow.addView(pathInput)

        // Loader Action Row
        val loaderActionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        loadButton = Button(this).apply {
            text = "🚀 Load Model"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = createCardBackground(Color.parseColor("#007AFF"), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 2f).apply {
                setMargins(0, 0, dp(6), 0)
            }
            setOnClickListener { onLoadModelClicked() }
        }

        val clearSessionButton = Button(this).apply {
            text = "🧹 Reset"
            textSize = 12f
            setTextColor(Color.parseColor("#FF3B30"))
            background = createCardBackground(Color.parseColor("#FFE5E5"), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f)
            setOnClickListener { onResetSessionClicked() }
        }

        loaderActionRow.addView(loadButton)
        loaderActionRow.addView(clearSessionButton)

        headerCard.addView(titleText)
        headerCard.addView(statusText)
        headerCard.addView(metricsText)
        headerCard.addView(spinnerRow)
        headerCard.addView(toolbarButtonsRow)
        headerCard.addView(pathInputRow)
        headerCard.addView(loaderActionRow)

        // Chat History ScrollView
        chatScrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            ).apply {
                setMargins(dp(12), dp(6), dp(12), dp(6))
            }
            isFillViewport = true
        }

        chatContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        chatScrollView.addView(chatContainer)

        // Bottom Input Bar
        val inputBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(12))
            setBackgroundColor(Color.WHITE)
        }

        messageInput = EditText(this).apply {
            hint = "Ask model something..."
            textSize = 14f
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = createCardBackground(Color.parseColor("#F0F0F2"), dp(20))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        sendButton = Button(this).apply {
            text = "Send"
            textSize = 13f
            setTextColor(Color.WHITE)
            background = createCardBackground(Color.parseColor("#34C759"), dp(20))
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                setMargins(dp(8), 0, 0, 0)
            }
            layoutParams = params
            setOnClickListener { onSendClicked() }
        }

        val embedButton = Button(this).apply {
            text = "📐 Vector"
            textSize = 12f
            setTextColor(Color.parseColor("#5856D6"))
            background = createCardBackground(Color.parseColor("#EFEFF4"), dp(20))
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                setMargins(dp(6), 0, 0, 0)
            }
            layoutParams = params
            setOnClickListener { onEmbedClicked() }
        }

        inputBar.addView(messageInput)
        inputBar.addView(sendButton)
        inputBar.addView(embedButton)

        rootLayout.addView(headerCard)
        rootLayout.addView(chatScrollView)
        rootLayout.addView(inputBar)

        setContentView(rootLayout)

        val appDir = getExternalFilesDir(null)?.absolutePath ?: ""
        addMessageBubble(
            "System",
            "Welcome to MobileGraph Runtime!\n\n💡 Drop your .gguf models into:\n$appDir/\nor /sdcard/Download/\nthen select from the dropdown above and click 'Load Model'.",
            false,
        )
    }

    private fun onResetSessionClicked() {
        scope.launch {
            val success = withContext(Dispatchers.IO) {
                clearSessionAndKvCache()
            }

            conversationHistory.clear()
            chatContainer.removeAllViews()
            if (success) {
                addMessageBubble(
                    "System",
                    "🧹 Session Reset & C++ KV Cache Cleared!\nNative attention memory freed. You can start a fresh conversation.",
                    false,
                )
            } else {
                addMessageBubble(
                    "System",
                    "🧹 Session cleared locally.",
                    false,
                )
            }
        }
    }

    private fun clearSessionAndKvCache(): Boolean = try {
        val url = URL("http://127.0.0.1:8080/v1/sessions/active-demo-session")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "DELETE"
        conn.connectTimeout = 3000
        conn.readTimeout = 3000
        conn.responseCode == 200
    } catch (e: Exception) {
        false
    }

    private fun onLoadModelClicked() {
        val path = pathInput.text.toString().trim()
        if (path.isEmpty()) {
            Toast.makeText(this, "Please select or enter a valid model path", Toast.LENGTH_SHORT).show()
            return
        }

        val modelFile = File(path)
        if (!modelFile.exists() && !path.startsWith("mock://")) {
            updateStatus("⚠️ File not found at: $path\nCheck the path or grant storage permissions.")
            Toast.makeText(this, "File does not exist: $path", Toast.LENGTH_LONG).show()
            return
        }

        val modelId = modelFile.nameWithoutExtension.ifEmpty { "gemma-2-local" }
        updateStatus("⏳ Loading model into memory: $modelId...\n(This may take a few seconds)")
        loadButton.isEnabled = false

        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val descriptor = ModelDescriptor(
                        id = modelId,
                        path = path,
                        format = ModelFormat.GGUF,
                        sizeBytes = if (modelFile.exists()) modelFile.length() else 0L,
                        displayName = modelId,
                    )

                    server?.registerModel(descriptor)
                    server?.loadModel(modelId, "llama")
                }

                activeModelId = modelId
                updateStatus("✅ Model Loaded: $modelId (Backend: llama.cpp GGUF)")
                addMessageBubble("System", "Successfully loaded model: $modelId. You can now chat and measure TTFT & TPS performance!", false)
            } catch (e: Exception) {
                updateStatus("❌ Failed to load model: ${e.message}")
                addMessageBubble("System", "Error loading model: ${e.message}", false)
            } finally {
                loadButton.isEnabled = true
            }
        }
    }

    private fun onBenchmarkClicked() {
        if (isGenerating) return
        isGenerating = true

        val statusBubble = addMessageBubble("System", "⚡ Running automated 128-token benchmark on $activeModelId...", false)

        scope.launch {
            val report = withContext(Dispatchers.IO) {
                fetchBenchmarkReport(8080)
            }

            if (report != null) {
                val ttft = report.optLong("ttft_ms", 0L)
                val tps = report.optDouble("tps", 0.0)
                val totalTokens = report.optInt("total_tokens", 0)
                val durationMs = report.optLong("duration_ms", 0L)
                val ramMb = String.format(Locale.US, "%.1f", report.optDouble("peak_memory_mb", 0.0))
                val backend = report.optString("backend_name", "llama.cpp")
                val accel = report.optString("accelerator", "Vulkan GPU")

                updateMetrics(ttftMs = ttft, tps = tps, tokens = totalTokens)
                statusBubble.text = "📊 Benchmark Report Complete!\nModel: $activeModelId\nBackend: $backend ($accel)\nTTFT Latency: $ttft ms\nSpeed: ${String.format(Locale.US, "%.1f", tps)} tokens/sec\nPeak RAM: $ramMb MB\nTotal Time: $durationMs ms ($totalTokens tokens)"
            } else {
                statusBubble.text = "❌ Benchmark failed or server not ready."
            }

            isGenerating = false
        }
    }

    private fun fetchBenchmarkReport(port: Int): JSONObject? = try {
        val url = URL("http://127.0.0.1:$port/v1/benchmark")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 5000
        conn.readTimeout = 60000

        if (conn.responseCode == 200) {
            val jsonStr = conn.inputStream.bufferedReader().readText()
            JSONObject(jsonStr)
        } else {
            null
        }
    } catch (e: Exception) {
        null
    }

    private fun onSendClicked() {
        val prompt = messageInput.text.toString().trim()
        if (prompt.isEmpty() || isGenerating) return

        messageInput.setText("")
        isGenerating = true
        sendButton.isEnabled = false

        // Add User Bubble & update conversation history
        addMessageBubble("You", prompt, true)
        conversationHistory.add(
            io.mobilegraph.runtime.core.domain.ChatMessage(
                role = io.mobilegraph.runtime.core.domain.ChatMessage.Role.USER,
                content = prompt,
            ),
        )

        // Add Assistant Streaming Bubble
        val assistantBubble = addMessageBubble("Assistant", "thinking...", false)

        val startTime = System.currentTimeMillis()
        var firstTokenTime = 0L
        var tokenCount = 0

        scope.launch {
            var fullResponse = ""

            sendChatCompletionStream(
                modelId = activeModelId,
                messages = conversationHistory.toList(),
                onToken = { token ->
                    val now = System.currentTimeMillis()
                    if (tokenCount == 0) {
                        firstTokenTime = now
                        fullResponse = ""
                        val ttftMs = firstTokenTime - startTime
                        updateMetrics(ttftMs = ttftMs, tps = 0.0, tokens = 1)
                    }
                    tokenCount++
                    fullResponse += token
                    assistantBubble.text = fullResponse
                    scrollToBottom()
                },
            )

            if (fullResponse.isNotEmpty()) {
                conversationHistory.add(
                    io.mobilegraph.runtime.core.domain.ChatMessage(
                        role = io.mobilegraph.runtime.core.domain.ChatMessage.Role.ASSISTANT,
                        content = fullResponse,
                    ),
                )
            }

            val endTime = System.currentTimeMillis()
            val totalGenTimeMs = endTime - (if (firstTokenTime > 0) firstTokenTime else startTime)
            val tps = if (totalGenTimeMs > 0 && tokenCount > 1) {
                ((tokenCount - 1) * 1000.0) / totalGenTimeMs
            } else {
                0.0
            }
            val ttftMs = if (firstTokenTime > 0) firstTokenTime - startTime else 0L

            updateMetrics(ttftMs = ttftMs, tps = tps, tokens = tokenCount)
            isGenerating = false
            sendButton.isEnabled = true
        }
    }

    private fun onEmbedClicked() {
        val text = messageInput.text.toString().trim()
        if (text.isEmpty() || isGenerating) return

        messageInput.setText("")
        isGenerating = true

        addMessageBubble("You (Embedding Request)", text, true)
        val statusBubble = addMessageBubble("System", "📐 Generating vector embeddings for input text...", false)

        val startTime = System.currentTimeMillis()

        scope.launch {
            val vector = withContext(Dispatchers.IO) {
                generateLocalEmbedding(text, activeModelId)
            }

            val durationMs = System.currentTimeMillis() - startTime
            if (vector != null) {
                val preview = vector.take(5).joinToString(", ") { String.format(Locale.US, "%.4f", it) }
                statusBubble.text = "📐 Embedding Generated Successfully!\nModel: $activeModelId\nDimensions: ${vector.size} floats\nFirst 5 values: [$preview...]\nTime: ${durationMs}ms"
            } else {
                statusBubble.text = "❌ Failed to generate vector embeddings via POST /v1/embeddings."
            }

            isGenerating = false
        }
    }

    private fun generateLocalEmbedding(text: String, modelId: String): List<Float>? = try {
        val url = URL("http://127.0.0.1:8080/v1/embeddings")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.connectTimeout = 10000
        conn.readTimeout = 30000
        conn.doOutput = true

        val jsonPayload = """
                {
                  "model": "${JSONObject.quote(modelId).removeSurrounding("\"")}",
                  "input": [${JSONObject.quote(text)}]
                }
        """.trimIndent()

        conn.outputStream.use { os ->
            os.write(jsonPayload.toByteArray(Charsets.UTF_8))
        }

        if (conn.responseCode == 200) {
            val responseStr = conn.inputStream.bufferedReader().readText()
            val jsonObj = JSONObject(responseStr)
            val dataArray = jsonObj.optJSONArray("data")
            if (dataArray != null && dataArray.length() > 0) {
                val embeddingArray = dataArray.getJSONObject(0).optJSONArray("embedding")
                if (embeddingArray != null) {
                    val result = mutableListOf<Float>()
                    for (i in 0 until embeddingArray.length()) {
                        result.add(embeddingArray.getDouble(i).toFloat())
                    }
                    result
                } else {
                    null
                }
            } else {
                null
            }
        } else {
            null
        }
    } catch (e: Exception) {
        null
    }

    private suspend fun sendChatCompletionStream(
        modelId: String,
        messages: List<io.mobilegraph.runtime.core.domain.ChatMessage>,
        onToken: (String) -> Unit,
    ) = withContext(Dispatchers.IO) {
        try {
            val url = URL("http://127.0.0.1:8080/v1/chat/completions")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.connectTimeout = 10000
            conn.readTimeout = 120000
            conn.doOutput = true

            val messagesJson = org.json.JSONArray().apply {
                messages.forEach { msg ->
                    put(
                        org.json.JSONObject().apply {
                            put("role", msg.role.name.lowercase())
                            put("content", msg.content ?: "")
                        },
                    )
                }
            }

            val jsonPayload = org.json.JSONObject().apply {
                put("model", modelId)
                put("messages", messagesJson)
                put("user", "active-demo-session")
                put("stream", true)
                put("temperature", 0.7)
                put("top_p", 0.95)
            }.toString()

            conn.outputStream.use { os ->
                os.write(jsonPayload.toByteArray(Charsets.UTF_8))
            }

            if (conn.responseCode == 200) {
                conn.inputStream.bufferedReader().use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val currentLine = line ?: break
                        if (currentLine.startsWith("data: ") && !currentLine.contains("[DONE]")) {
                            val dataJson = currentLine.removePrefix("data: ").trim()
                            try {
                                val obj = JSONObject(dataJson)
                                val choices = obj.optJSONArray("choices")
                                if (choices != null && choices.length() > 0) {
                                    val delta = choices.getJSONObject(0).optJSONObject("delta")
                                    val content = delta?.optString("content") ?: ""
                                    if (content.isNotEmpty()) {
                                        withContext(Dispatchers.Main) {
                                            onToken(content)
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                // Ignore malformed streaming tokens
                            }
                        }
                    }
                }
            } else {
                val errorText = conn.errorStream?.bufferedReader()?.readText() ?: "HTTP ${conn.responseCode}"
                withContext(Dispatchers.Main) {
                    onToken("❌ Error: $errorText")
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                onToken("❌ Connection failed: ${e.message}")
            }
        }
    }

    private fun addMessageBubble(sender: String, text: String, isUser: Boolean): TextView {
        val bubbleLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (isUser) Gravity.END else Gravity.START
            setPadding(0, dp(4), 0, dp(4))
        }

        val senderLabel = TextView(this).apply {
            this.text = sender
            textSize = 10f
            setTextColor(Color.parseColor("#8E8E93"))
            setPadding(dp(4), 0, dp(4), dp(2))
        }

        val bubbleText = TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(if (isUser) Color.WHITE else Color.parseColor("#1C1C1E"))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = createCardBackground(
                if (isUser) Color.parseColor("#007AFF") else Color.WHITE,
                dp(16),
            )
            elevation = if (isUser) 0f else dp(2).toFloat()
            maxWidth = (resources.displayMetrics.widthPixels * 0.75).toInt()
        }

        bubbleLayout.addView(senderLabel)
        bubbleLayout.addView(bubbleText)
        chatContainer.addView(bubbleLayout)
        scrollToBottom()

        return bubbleText
    }

    private fun scrollToBottom() {
        chatScrollView.post {
            chatScrollView.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun updateStatus(msg: String) {
        runOnUiThread {
            statusText.text = msg
        }
    }

    private fun updateMetrics(ttftMs: Long, tps: Double, tokens: Int) {
        runOnUiThread {
            metricsText.text = String.format(
                Locale.US,
                "📊 Metrics: TTFT: %d ms | Speed: %.1f tokens/sec (%d tokens)",
                ttftMs,
                tps,
                tokens,
            )
        }
    }

    private fun createCardBackground(color: Int, radiusDp: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun dp(valDp: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        valDp.toFloat(),
        resources.displayMetrics,
    ).toInt()

    override fun onDestroy() {
        super.onDestroy()
        server?.stop()
        scope.cancel()
    }
}
