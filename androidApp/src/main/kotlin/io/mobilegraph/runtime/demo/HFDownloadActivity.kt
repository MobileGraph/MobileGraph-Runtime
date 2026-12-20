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
import io.mobilegraph.runtime.models.DownloadProgress
import io.mobilegraph.runtime.models.DownloadState
import io.mobilegraph.runtime.models.HuggingFaceDownloader
import io.mobilegraph.runtime.models.QuantizationDetector
import kotlinx.coroutines.*
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * HuggingFace Model Search & Downloader Activity.
 *
 * Flow: Search Repositories ──> Select Repo ──> Select GGUF Quantization ──> Stream Download
 */
class HFDownloadActivity : Activity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val downloader = HuggingFaceDownloader()

    private lateinit var searchInput: EditText
    private lateinit var searchButton: Button
    private lateinit var resultsContainer: LinearLayout
    private lateinit var progressCard: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var progressText: TextView
    private lateinit var speedText: TextView
    private var activeDownloadJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupUI()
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
            text = "🤗 HuggingFace Model Store"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1C1C1E"))
        }

        val subtitleText = TextView(this).apply {
            text = "Search public GGUF repositories and stream download to device"
            textSize = 12f
            setTextColor(Color.parseColor("#666666"))
            setPadding(0, dp(2), 0, dp(8))
        }

        // Search Row
        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        searchInput = EditText(this).apply {
            setText("Qwen 1.5B GGUF")
            hint = "Search HuggingFace models..."
            textSize = 13f
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = createCardBackground(Color.parseColor("#F0F0F2"), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        searchButton = Button(this).apply {
            text = "Search"
            textSize = 12f
            setTextColor(Color.WHITE)
            background = createCardBackground(Color.parseColor("#007AFF"), dp(8))
            val params = LinearLayout.LayoutParams(dp(85), dp(38)).apply {
                setMargins(dp(6), 0, 0, 0)
            }
            layoutParams = params
            setOnClickListener { onSearchClicked() }
        }

        searchRow.addView(searchInput)
        searchRow.addView(searchButton)

        headerCard.addView(titleText)
        headerCard.addView(subtitleText)
        headerCard.addView(searchRow)

        // Download Progress Card (Hidden by default)
        progressCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = createCardBackground(Color.WHITE, dp(12))
            elevation = dp(4).toFloat()
            visibility = View.GONE
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                setMargins(dp(12), dp(8), dp(12), 0)
            }
            layoutParams = params
        }

        progressText = TextView(this).apply {
            text = "Preparing download..."
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1C1C1E"))
        }

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            setPadding(0, dp(6), 0, dp(6))
        }

        speedText = TextView(this).apply {
            text = "Speed: -- MB/s | ETA: -- s"
            textSize = 12f
            setTextColor(Color.parseColor("#007AFF"))
        }

        progressCard.addView(progressText)
        progressCard.addView(progressBar)
        progressCard.addView(speedText)

        // Results ScrollView
        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            ).apply {
                setMargins(dp(12), dp(8), dp(12), dp(8))
            }
            isFillViewport = true
        }

        resultsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scrollView.addView(resultsContainer)

        rootLayout.addView(headerCard)
        rootLayout.addView(progressCard)
        rootLayout.addView(scrollView)

        setContentView(rootLayout)

        // Initial Search
        onSearchClicked()
    }

    private fun onSearchClicked() {
        val query = searchInput.text.toString().trim()
        if (query.isEmpty()) return

        searchButton.isEnabled = false
        resultsContainer.removeAllViews()

        val loadingText = TextView(this).apply {
            text = "🔍 Searching HuggingFace for '$query'..."
            textSize = 14f
            setTextColor(Color.parseColor("#666666"))
            setPadding(dp(8), dp(16), dp(8), dp(16))
        }
        resultsContainer.addView(loadingText)

        scope.launch {
            val repos = withContext(Dispatchers.IO) { searchHuggingFace(query) }
            resultsContainer.removeAllViews()
            searchButton.isEnabled = true

            if (repos.isEmpty()) {
                val emptyText = TextView(this@HFDownloadActivity).apply {
                    text = "⚠️ No matching GGUF repositories found."
                    textSize = 14f
                    setTextColor(Color.parseColor("#8E8E93"))
                    setPadding(dp(8), dp(16), dp(8), dp(16))
                }
                resultsContainer.addView(emptyText)
                return@launch
            }

            for (repoId in repos) {
                addRepoCard(repoId)
            }
        }
    }

    private fun addRepoCard(repoId: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = createCardBackground(Color.WHITE, dp(10))
            elevation = dp(2).toFloat()
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                setMargins(0, 0, 0, dp(8))
            }
            layoutParams = params
        }

        val title = TextView(this).apply {
            text = "📦 $repoId"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1C1C1E"))
        }

        val filesContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, dp(6), 0, 0)
        }

        val expandButton = Button(this).apply {
            text = "View GGUF Quantization Files 🔽"
            textSize = 11f
            setTextColor(Color.parseColor("#007AFF"))
            background = createCardBackground(Color.parseColor("#F0F8FF"), dp(6))
            setOnClickListener {
                if (filesContainer.visibility == View.VISIBLE) {
                    filesContainer.visibility = View.GONE
                    text = "View GGUF Quantization Files 🔽"
                } else {
                    filesContainer.visibility = View.VISIBLE
                    text = "Hide Files 🔼"
                    if (filesContainer.childCount == 0) {
                        loadRepoFiles(repoId, filesContainer)
                    }
                }
            }
        }

        card.addView(title)
        card.addView(expandButton)
        card.addView(filesContainer)
        resultsContainer.addView(card)
    }

    private fun loadRepoFiles(repoId: String, container: LinearLayout) {
        val loadingText = TextView(this).apply {
            text = "⏳ Fetching quantization files..."
            textSize = 12f
            setTextColor(Color.parseColor("#8E8E93"))
            setPadding(0, dp(4), 0, dp(4))
        }
        container.addView(loadingText)

        scope.launch {
            val files = withContext(Dispatchers.IO) { fetchRepoGgufFiles(repoId) }
            container.removeAllViews()

            if (files.isEmpty()) {
                val emptyText = TextView(this@HFDownloadActivity).apply {
                    text = "No .gguf files found in this repository."
                    textSize = 12f
                    setTextColor(Color.parseColor("#8E8E93"))
                }
                container.addView(emptyText)
                return@launch
            }

            for (fileInfo in files) {
                addFileRow(repoId, fileInfo, container)
            }
        }
    }

    private fun addFileRow(repoId: String, fileInfo: HFFile, container: LinearLayout) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }

        val quant = QuantizationDetector.detect(fileInfo.filename) ?: "Q4_K_M"
        val sizeMb = if (fileInfo.sizeBytes > 0) fileInfo.sizeBytes / (1024 * 1024) else 0L

        val textInfo = TextView(this).apply {
            text = "${fileInfo.filename}\n📊 $quant | $sizeMb MB"
            textSize = 12f
            setTextColor(Color.parseColor("#1C1C1E"))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val downloadBtn = Button(this).apply {
            text = "📥 Download"
            textSize = 11f
            setTextColor(Color.WHITE)
            background = createCardBackground(Color.parseColor("#34C759"), dp(6))
            val params = LinearLayout.LayoutParams(dp(95), dp(34)).apply {
                setMargins(dp(4), 0, 0, 0)
            }
            layoutParams = params
            setOnClickListener {
                startDownload(repoId, fileInfo.filename)
            }
        }

        row.addView(textInfo)
        row.addView(downloadBtn)
        container.addView(row)
    }

    private fun startDownload(repoId: String, filename: String) {
        val downloadUrl = "https://huggingface.co/$repoId/resolve/main/$filename"
        val destDir = getExternalFilesDir(null) ?: File("/sdcard/Download")
        val destFile = File(destDir, filename)

        progressCard.visibility = View.VISIBLE
        progressText.text = "Starting download: $filename"
        progressBar.progress = 0

        activeDownloadJob?.cancel()
        activeDownloadJob = scope.launch {
            downloader.download(downloadUrl, destFile.absolutePath).collect { progress ->
                updateProgressUI(filename, progress)
            }
        }
    }

    private fun updateProgressUI(filename: String, progress: DownloadProgress) {
        when (progress.state) {
            DownloadState.DOWNLOADING -> {
                val percent = (progress.progress * 100).toInt()
                val downloadedMb = progress.bytesDownloaded / (1024 * 1024)
                val totalMb = if (progress.totalBytes > 0) progress.totalBytes / (1024 * 1024) else 0L
                val speedMb = String.format(Locale.US, "%.1f", progress.speedBytesPerSec.toDouble() / (1024 * 1024))

                progressBar.progress = percent
                progressText.text = "📥 Downloading $filename ($percent%)"
                speedText.text = "Speed: $speedMb MB/s | $downloadedMb MB / $totalMb MB | ETA: ${progress.etaSeconds}s"
            }
            DownloadState.COMPLETED -> {
                progressBar.progress = 100
                progressText.text = "✅ Download Finished: $filename"
                speedText.text = "Model auto-registered! Ready for on-device inference."
                Toast.makeText(this, "Download complete: $filename", Toast.LENGTH_LONG).show()
            }
            DownloadState.FAILED -> {
                progressText.text = "❌ Download Failed"
                speedText.text = progress.errorMessage ?: "Unknown error"
            }
            else -> {}
        }
    }

    private fun searchHuggingFace(query: String): List<String> {
        val results = mutableListOf<String>()
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://huggingface.co/api/models?search=$encoded&filter=gguf&limit=10")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 5000
            conn.readTimeout = 5000

            if (conn.responseCode == 200) {
                val jsonStr = conn.inputStream.bufferedReader().readText()
                val jsonArray = JSONArray(jsonStr)
                for (i in 0 until jsonArray.length()) {
                    val id = jsonArray.getJSONObject(i).optString("id")
                    if (id.isNotEmpty()) {
                        results.add(id)
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore search network exceptions
        }
        return results
    }

    private fun fetchRepoGgufFiles(repoId: String): List<HFFile> {
        val files = mutableListOf<HFFile>()
        try {
            val url = URL("https://huggingface.co/api/models/$repoId/tree/main")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 5000
            conn.readTimeout = 5000

            if (conn.responseCode == 200) {
                val jsonStr = conn.inputStream.bufferedReader().readText()
                val jsonArray = JSONArray(jsonStr)
                for (i in 0 until jsonArray.length()) {
                    val item = jsonArray.getJSONObject(i)
                    val path = item.optString("path")
                    if (path.endsWith(".gguf", ignoreCase = true)) {
                        val size = item.optLong("size", -1L)
                        files.add(HFFile(path, size))
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore tree network exceptions
        }
        return files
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
        activeDownloadJob?.cancel()
        scope.cancel()
    }

    private data class HFFile(val filename: String, val sizeBytes: Long)
}
