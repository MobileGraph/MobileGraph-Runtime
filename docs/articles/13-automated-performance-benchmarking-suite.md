# Automated Performance Benchmarking Suite: Measuring Mobile AI Hardware

*How MobileGraph Runtime scientifically benchmarks TTFT latency, TPS generation speed, and peak RAM allocation across different mobile devices.*

---

## Concept

Evaluating local mobile AI performance by timing UI text updates manually is prone to inaccuracies and device-dependent variances.

To enable systematic hardware evaluation across different phone models (e.g. Snapdragon vs Exynos vs Tensor vs Apple A17), MobileGraph Runtime provides an automated **`PerformanceBenchmarker`** engine and a REST diagnostic endpoint (**`GET /v1/benchmark`**).

---

## 🏗️ Architecture & Metric Collection Pipeline

```mermaid
flowchart TD
    Req[GET /v1/benchmark] --> Bench[PerformanceBenchmarker Engine]
    
    Bench --> Run[Execute Standardized 128-Token Prompt]
    
    Run --> TTFT[Track Time To First Token]
    Run --> TPS[Track Tokens Per Second Speed]
    Run --> RAM[Track Peak RAM Usage]
    
    TTFT --> Report[BenchmarkReport JSON]
    TPS --> Report
    RAM --> Report
```

---

## 🚀 Usage Guide & API Specs

### 1. Requesting Benchmark Report via cURL

```bash
curl http://localhost:8080/v1/benchmark
```

### JSON Response Schema:
```json
{
  "model_id": "qwen2.5-1.5b-instruct-q4_k_m",
  "backend_name": "llama.cpp",
  "accelerator": "Vulkan GPU Delegate (Adreno 750)",
  "ttft_ms": 110,
  "tps": 32.4,
  "total_tokens": 128,
  "duration_ms": 4060,
  "peak_memory_mb": 950.4,
  "timestamp": 1797176662
}
```

---

## 💡 4 Practical Use Cases for `BenchmarkReport`

### 1. Automated Model Selection in Mobile Apps
Instead of guessing which model runs best on a user's phone, your app can run a quick benchmark on startup to pick the optimal model size:

```kotlin
val report = benchmarker.runBenchmark(maxTokens = 64)

if (report.tps < 15.0) {
    // Phone GPU/CPU is slow for 1.5B -> Auto-switch to smaller 0.5B model
    server.loadModel("qwen2.5-0.5b-instruct-q4_k_m")
} else {
    // Phone is fast! Keep high-quality 1.5B model
    server.loadModel("qwen2.5-1.5b-instruct-q4_k_m")
}
```

### 2. Hardware Accelerator Comparison (CPU vs. GPU vs. NPU)
Compare how different hardware delegates perform on the exact same device:

```kotlin
// 1. Test CPU Backend
server.loadModel("gemma-2b", config = BackendConfig(useGpu = false))
val cpuReport = benchmarker.runBenchmark()

// 2. Test Vulkan GPU Backend
server.loadModel("gemma-2b", config = BackendConfig(useGpu = true, gpuLayers = 32))
val gpuReport = benchmarker.runBenchmark()

println("CPU Speed: ${cpuReport.tps} tokens/sec") // ~4.2 tokens/sec
println("GPU Speed: ${gpuReport.tps} tokens/sec") // ~32.4 tokens/sec (8x Faster!)
```

### 3. Displaying Live Speedometers in UI
Display real-time device health and speed metrics in your Android or iOS settings screen:

```kotlin
val report = fetchBenchmarkReportFromApi()
speedometerText.text = "⚡ Speed: ${report.tps} tokens/sec | TTFT: ${report.ttftMs} ms | RAM: ${report.peakMemoryMb} MB"
```

### 4. Remote Analytics & Quality Telemetry
Upload `BenchmarkReport` telemetry to your backend analytics service (Firebase / PostHog) to monitor real-world device performance across your user base.

---

## 📱 Kotlin Code Usage

```kotlin
val benchmarker = PerformanceBenchmarker(
    generationService = generationService,
    memoryManager = memoryManager,
    modelService = modelService
)

val report = benchmarker.runBenchmark(
    testPrompt = "Explain artificial intelligence in 100 words.",
    maxTokens = 128
)

println("Model: ${report.modelId}")
println("TTFT: ${report.ttftMs} ms")
println("Speed: ${report.tps} tokens/sec")
println("Peak RAM: ${report.peakMemoryMb} MB")
```

---

## 💡 Summary

The automated benchmarking suite provides reliable, scientific performance metrics to evaluate hardware accelerators, model quantizations, and automatic model selection strategies.
