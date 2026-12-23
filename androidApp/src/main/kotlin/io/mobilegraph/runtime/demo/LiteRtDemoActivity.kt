package io.mobilegraph.runtime.demo

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import io.mobilegraph.runtime.backends.litert.LiteRtBackendFactory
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
 * Demo Activity for Google LitertLm LLM Inference Backend.
 *
 * Loads Google Gemma / TFLite models (.task / .bin / .tflite) and runs GPU-accelerated inference.
 */
class LiteRtDemoActivity : Activity() {

    private var server: RuntimeServer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private lateinit var statusText: TextView
    private lateinit var metricsText: TextView
    private lateinit var modelSpinner: Spinner
    private lateinit var pathInput: EditText
    private lateinit var loadButton: Button
    private lateinit var chatContainer: LinearLayout
    private lateinit var chatScrollView: ScrollView
    private lateinit var messageInput: EditText
    private lateinit var sendButton: Button

    private val discoveredModelIds = mutableListOf<String>()
    private var activeModelId = "gemma-2b-it-gpu"
    private var isGenerating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setupUI()
        scanLitertLmModels()
        startRuntimeServer()
    }

    private fun scanLitertLmModels() {
        discoveredModelIds.clear()
        val dropdownNames = mutableListOf<String>()

        val searchDirs = listOfNotNull(
            getExternalFilesDir(null),
            File("/sdcard/Download"),
            File("/sdcard/Documents"),
        )

        val foundFiles = mutableListOf<File>()
        for (dir in searchDirs) {
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles { _, name ->
                    name.endsWith(".litertlm", ignoreCase = true)
                }?.forEach { file ->
                    if (!foundFiles.any { it.absolutePath == file.absolutePath }) {
                        foundFiles.add(file)
                        discoveredModelIds.add(file.nameWithoutExtension)
                        val sizeMb = file.length() / (1024 * 1024)
                        dropdownNames.add("🔴 ${file.name} ($sizeMb MB)")
                    }
                }
            }
        }

        if (foundFiles.isEmpty()) {
            discoveredModelIds.add("gemma-2b-it-gpu")
            dropdownNames.add("⚠️ No .litertlm/.bin/.task files found (Default Gemma 2B)")
        }

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, dropdownNames).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        modelSpinner.adapter = adapter

        if (foundFiles.isNotEmpty()) {
            pathInput.setText(foundFiles.first().absolutePath)
        }
    }

    private fun startRuntimeServer() {
        scope.launch {
            try {
                val config = RuntimeConfig(host = "0.0.0.0", port = 8081)
                server = RuntimeServer(config) {
                    registerBackend("litert", LiteRtBackendFactory())
                }

                withContext(Dispatchers.IO) {
                    server?.start(wait = false)
                }

                updateStatus("✅ LiteRT-LM Runtime Server Running on http://localhost:8081")
            } catch (e: Exception) {
                updateStatus("❌ Server Error: ${e.message}")
            }
        }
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
            text = "🔴 Google AI Edge LiteRT-LM Engine"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1C1C1E"))
        }

        statusText = TextView(this).apply {
            text = "Initializing LiteRT-LM engine..."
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

        // Spinner Row
        val spinnerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
        }

        modelSpinner = Spinner(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (position in discoveredModelIds.indices) {
                        val selectedId = discoveredModelIds[position]
                        val appDir = getExternalFilesDir(null)?.absolutePath ?: "/sdcard/Download"
                        val candidates = listOf(
                            File(appDir, "$selectedId.litertlm"),
                            File("/sdcard/Download", "$selectedId.litertlm"),
                            File(appDir, "$selectedId.bin"),
                            File("/sdcard/Download", "$selectedId.bin"),
                            File("/sdcard/Download", "$selectedId.task"),
                        )
                        val file = candidates.firstOrNull { it.exists() } ?: File("/sdcard/Download/$selectedId.litertlm")
                        pathInput.setText(file.absolutePath)
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
        spinnerRow.addView(modelSpinner)

        // Action Toolbar Row
        val toolbarRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
        }

        val scanButton = Button(this).apply {
            text = "🔄 Auto-Scan"
            textSize = 11f
            setTextColor(Color.parseColor("#007AFF"))
            background = createCardBackground(Color.parseColor("#E5F1FF"), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                setMargins(0, 0, dp(4), 0)
            }
            setOnClickListener { scanLitertLmModels() }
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

        toolbarRow.addView(scanButton)
        toolbarRow.addView(benchmarkButton)

        // Path Input Row
        val pathInputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
        }

        val appDir = getExternalFilesDir(null)?.absolutePath ?: "/sdcard/Download"
        val appFile = File(appDir, "gemma-2b-it-cpu-int4.bin")
        val initialPath = if (appFile.exists()) appFile.absolutePath else "/sdcard/Download/gemma-2b-it-cpu-int4.bin"

        pathInput = EditText(this).apply {
            setText(initialPath)
            hint = "Path to .bin / .task / .tflite model"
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
            text = "🔴 Load LitertLm Model"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = createCardBackground(Color.parseColor("#FF3B30"), dp(8))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38))
            setOnClickListener { onLoadModelClicked() }
        }
        loaderActionRow.addView(loadButton)

        headerCard.addView(titleText)
        headerCard.addView(statusText)
        headerCard.addView(metricsText)
        headerCard.addView(spinnerRow)
        headerCard.addView(toolbarRow)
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
            hint = "Ask LiteRT-LM model..."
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

        inputBar.addView(messageInput)
        inputBar.addView(sendButton)

        rootLayout.addView(headerCard)
        rootLayout.addView(chatScrollView)
        rootLayout.addView(inputBar)

        setContentView(rootLayout)

        addMessageBubble(
            "System",
            "Welcome to LiteRt-LM Demo Activity!\n\nThis activity loads LiteRT models (.litert) and runs GPU-accelerated inference via OpenGL / Vulkan GPU Delegates.",
            false,
        )
    }

    private fun onBenchmarkClicked() {
        if (isGenerating) return
        isGenerating = true

        val statusBubble = addMessageBubble("System", "⚡ Running automated 128-token LitertLm benchmark on $activeModelId...", false)

        scope.launch {
            val report = withContext(Dispatchers.IO) {
                fetchBenchmarkReport(8081)
            }

            if (report != null) {
                val ttft = report.optLong("ttft_ms", 0L)
                val tps = report.optDouble("tps", 0.0)
                val totalTokens = report.optInt("total_tokens", 0)
                val durationMs = report.optLong("duration_ms", 0L)
                val ramMb = String.format(Locale.US, "%.1f", report.optDouble("peak_memory_mb", 0.0))

                updateMetrics(ttftMs = ttft, tps = tps, tokens = totalTokens)
                statusBubble.text = "📊 LitertLm Benchmark Report Complete!\nModel: $activeModelId\nBackend: mediapipe (Vulkan/OpenGL GPU Delegate)\nTTFT Latency: $ttft ms\nSpeed: ${String.format(Locale.US, "%.1f", tps)} tokens/sec\nPeak RAM: $ramMb MB\nTotal Time: $durationMs ms ($totalTokens tokens)"
            } else {
                statusBubble.text = "❌ Benchmark failed or LitertLm server not ready."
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

    private fun onLoadModelClicked() {
        val path = pathInput.text.toString().trim()
        if (path.isEmpty()) return

        val modelFile = File(path)
        val modelId = if (modelFile.exists()) modelFile.nameWithoutExtension else "gemma-2b-it-gpu"

        updateStatus("⏳ Loading LitertLm model into GPU VRAM: $modelId...")
        loadButton.isEnabled = false

        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val descriptor = ModelDescriptor(
                        id = modelId,
                        path = path,
                        format = ModelFormat.MEDIAPIPE,
                        sizeBytes = if (modelFile.exists()) modelFile.length() else 0L,
                        displayName = modelId,
                    )
                    server?.registerModel(descriptor)
                    server?.loadModel(modelId, "litert")
                }

                activeModelId = modelId
                updateStatus("✅ LiteRT-LM Model Loaded: $modelId (GPU Delegate Active)")
                addMessageBubble("System", "LiteRT-LM model loaded successfully into GPU VRAM: $modelId", false)
            } catch (e: Exception) {
                updateStatus("❌ Failed to load LiteRT-LM model: ${e.message}")
                addMessageBubble("System", "Error loading LiteRT-LM model: ${e.message}", false)
            } finally {
                loadButton.isEnabled = true
            }
        }
    }

    private fun onSendClicked() {
        val prompt = messageInput.text.toString().trim()
        if (prompt.isEmpty() || isGenerating) return

        messageInput.setText("")
        isGenerating = true
        sendButton.isEnabled = false

        addMessageBubble("You", prompt, true)
        val assistantBubble = addMessageBubble("LitertLm Assistant", "thinking...", false)

        val startTime = System.currentTimeMillis()
        var firstTokenTime = 0L
        var tokenCount = 0

        scope.launch {
            var fullResponse = ""

            sendChatCompletionStream(
                prompt = prompt,
                modelId = activeModelId,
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

    private suspend fun sendChatCompletionStream(
        prompt: String,
        modelId: String,
        onToken: (String) -> Unit,
    ) = withContext(Dispatchers.IO) {
        try {
            val url = URL("http://127.0.0.1:8081/v1/chat/completions")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.connectTimeout = 10000
            conn.readTimeout = 120000
            conn.doOutput = true

            val jsonPayload = """
                {
                  "model": "${JSONObject.quote(modelId).removeSurrounding("\"")}",
                  "messages": [{"role": "user", "content": ${JSONObject.quote(prompt)}}],
                  "stream": true
                }
            """.trimIndent()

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
                                // Ignore malformed tokens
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
                if (isUser) Color.parseColor("#FF3B30") else Color.WHITE,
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
