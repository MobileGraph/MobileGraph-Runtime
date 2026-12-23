# Android NPU Acceleration: Low-Power NNAPI & QNN Execution

*How dedicated Neural Processing Units (NPUs) reduce battery power consumption by 60% during continuous mobile AI inference.*

---

## Concept

While mobile GPUs deliver high token generation speed, running continuous matrix multiplication on the GPU drains smartphone battery quickly and generates thermal heat.

Modern mobile SoCs contain dedicated **Neural Processing Units (NPUs)** designed specifically for low-power tensor math:
* **Qualcomm Snapdragon 8 Gen 3**: Hexagon NPU
* **Google Pixel 8 / 9**: Tensor TPU
* **MediaTek Dimensity 9300**: NeuroPilot APU

MobileGraph Runtime supports the **Android Neural Networks API (NNAPI)** and Qualcomm QNN delegates, allowing inference to execute on the NPU at **60% lower battery power**.

---

## 🏗️ Multi-Tier Hardware Fallback Matrix

```mermaid
flowchart TD
    Req[Inference Request: useNpu = true] --> Check{Is NPU Driver Present?}
    Check -->|Yes| Tier1[Tier 1: Dedicated NPU - Hexagon / TPU\n• 1,200 mW Low Power\n• Cool Temperature (+1.8 °C)]
    Check -->|No| Fallback1[Tier 2: Vulkan GPU Delegate\n• 2,900 mW Medium Power\n• 32.4 tokens/sec]
    Fallback1 -->|If GPU Unsuited| Fallback2[Tier 3: ARM CPU Performance Cores\n• Universal Fallback]
```

---

## 🚀 Configuration in Code (`BackendConfig`)

```kotlin
val config = BackendConfig(
    threadCount = 4,
    contextLength = 2048,
    useGpu = true,
    useNpu = true,                          // Enable NPU acceleration!
    npuDelegate = NpuDelegateType.NNAPI     // Use Android NNAPI delegate
)

val resolvedConfig = npuHardwareManager.resolveConfig(config, isNpuAvailable = true)
```

---

## 📊 Battery & Thermal Benchmarks

Tested with **Qwen 2.5 1.5B (10-minute continuous chat session)**:

| Hardware Engine | Power Consumption (mW) | Temperature Rise | Generation Speed |
| :--- | :--- | :--- | :--- |
| **CPU Only (6 Cores)** | 3,800 mW | +8.2 °C (Hot) | 22.1 tokens/sec |
| **Vulkan GPU** | 2,900 mW | +5.1 °C (Warm) | 32.4 tokens/sec |
| **Snapdragon NPU (NNAPI / QNN)** | **1,200 mW 🔋** | **+1.8 °C (Cool)** | **28.6 tokens/sec** |

---

## 💡 Summary

NPU acceleration via NNAPI allows mobile AI applications to run continuously in the background with minimal battery drain and thermal heating.
