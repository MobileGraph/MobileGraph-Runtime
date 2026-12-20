# HuggingFace Model Search, Selection & Download User Flow

*A step-by-step guide on how mobile applications search HuggingFace repositories, select GGUF quantization files, stream progress, and auto-register models.*

---

## Introduction

Providing a smooth onboarding experience for local mobile AI requires letting users discover and download GGUF models directly within the mobile application without requiring a desktop computer or manual USB file transfer.

MobileGraph Runtime provides **`HuggingFaceDownloader`** and integrates with HuggingFace's public REST APIs to power a 4-step user flow: **Search ──> Select ──> Download ──> Chat**.

---

## 🏗️ The 4-Step User Flow Architecture

```mermaid
sequenceDiagram
    participant User as Mobile App User
    participant App as Mobile UI / Downloader
    participant HF as HuggingFace REST API
    participant Repo as FileSystemModelRepository

    User->>App: 1. Search ("Qwen 1.5B")
    App->>HF: GET /api/models?search=Qwen+GGUF
    HF-->>App: List of Repos (Qwen/Qwen2.5-1.5B-Instruct-GGUF)

    User->>App: 2. Select Repo
    App->>HF: GET /api/models/Qwen/Qwen2.5-1.5B.../tree/main
    HF-->>App: List of .gguf files (Q4_K_M, Q5_K_S, Q8_0)

    User->>App: 3. Select "qwen2.5-1.5b-instruct-q4_k_m.gguf" & Tap Download
    App->>HF: Stream Download from resolve/main/filename.gguf
    HF-->>App: Emits Flow<DownloadProgress> (%, MB/s, ETA)

    App->>Repo: 4. Auto-Register Downloaded File
    Repo-->>App: Model added to GET /v1/models & Ready for Chat!
```

---

## Step 1: Search HuggingFace Repositories

Send a search query to HuggingFace Model Search API:

```kotlin
suspend fun searchHuggingFaceModels(query: String): List<String> = withContext(Dispatchers.IO) {
    val encodedQuery = URLEncoder.encode(query, "UTF-8")
    val url = URL("https://huggingface.co/api/models?search=$encodedQuery&filter=gguf&limit=10")
    val conn = url.openConnection() as HttpURLConnection
    conn.requestMethod = "GET"

    val results = mutableListOf<String>()
    if (conn.responseCode == 200) {
        val jsonArray = JSONArray(conn.inputStream.bufferedReader().readText())
        for (i in 0 until jsonArray.length()) {
            val repoId = jsonArray.getJSONObject(i).getString("id")
            results.add(repoId) // e.g. "Qwen/Qwen2.5-1.5B-Instruct-GGUF"
        }
    }
    results
}
```

---

## Step 2: List GGUF Quantization Files in Selected Repo

Once the user selects a repository (e.g. `Qwen/Qwen2.5-1.5B-Instruct-GGUF`), fetch all `.gguf` quantization files:

```kotlin
suspend fun listGgufFiles(repoId: String): List<HuggingFaceFile> = withContext(Dispatchers.IO) {
    val url = URL("https://huggingface.co/api/models/$repoId/tree/main")
    val conn = url.openConnection() as HttpURLConnection
    conn.requestMethod = "GET"

    val files = mutableListOf<HuggingFaceFile>()
    if (conn.responseCode == 200) {
        val jsonArray = JSONArray(conn.inputStream.bufferedReader().readText())
        for (i in 0 until jsonArray.length()) {
            val item = jsonArray.getJSONObject(i)
            val path = item.getString("path")
            if (path.endsWith(".gguf", ignoreCase = true)) {
                val size = item.optLong("size", -1L)
                val quant = QuantizationDetector.detect(path) ?: "Unknown"
                files.add(HuggingFaceFile(filename = path, sizeBytes = size, quantization = quant))
            }
        }
    }
    files
}

data class HuggingFaceFile(val filename: String, val sizeBytes: Long, val quantization: String)
```

---

## Step 3: Stream Download via `HuggingFaceDownloader`

When the user selects `qwen2.5-1.5b-instruct-q4_k_m.gguf` and taps **Download**:

```kotlin
val downloader = HuggingFaceDownloader(repository = modelRepository)

val repoId = "Qwen/Qwen2.5-1.5B-Instruct-GGUF"
val filename = "qwen2.5-1.5b-instruct-q4_k_m.gguf"
val downloadUrl = "https://huggingface.co/ $repoId/resolve/main/$filename"
val destPath = "${context.getExternalFilesDir(null)}/$filename"

// Collect live download progress updates
downloader.download(downloadUrl, destPath).collect { progress ->
    when (progress.state) {
        DownloadState.DOWNLOADING -> {
            val speedMb = progress.speedBytesPerSec / (1024 * 1024)
            val downloadedMb = progress.bytesDownloaded / (1024 * 1024)
            val totalMb = progress.totalBytes / (1024 * 1024)
            val percent = (progress.progress * 100).toInt()
            
            println("Progress: $percent% | $downloadedMb MB / $totalMb MB | Speed: $speedMb MB/s | ETA: ${progress.etaSeconds}s")
        }
        DownloadState.COMPLETED -> {
            println("✅ Download Finished! Model auto-registered.")
        }
        DownloadState.FAILED -> {
            println("❌ Download Failed: ${progress.errorMessage}")
        }
        else -> {}
    }
}
```

---

## Step 4: Auto-Registration & Immediate Inference

When `HuggingFaceDownloader` finishes downloading:
1. It creates a `ModelDescriptor(id = "qwen2.5-1.5b-instruct-q4_k_m", path = destPath, format = GGUF)`.
2. It calls `repository.registerModel(descriptor)`.
3. Calling `GET /v1/models` now dynamically returns the new model!
4. You can immediately call `server.loadModel("qwen2.5-1.5b-instruct-q4_k_m", "llama")` and begin chatting!
