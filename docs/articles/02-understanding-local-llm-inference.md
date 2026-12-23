# Demystifying Local LLM Inference: Tokens, Quantization, KV Caching, and Hardware Acceleration

*A comprehensive deep dive into the engineering principles behind executing Large Language Models locally on mobile hardware.*

---

## Introduction

Running a Large Language Model (LLM) on a desktop GPU with 24GB VRAM is straightforward. Running that same model on a smartphone with 4GB to 8GB of shared RAM and strict battery budgets requires deep engineering optimization.

To build fast, reliable mobile AI applications, developers must understand core concepts: **Tokenization**, **Quantization**, **The Autoregressive Loop**, **KV Caching**, and **Hardware Acceleration (Vulkan, Metal MPS, and NNAPI NPUs)**.

---

## 1. Tokenization: The Numerical Bridge

LLMs do not process human words directly. Instead, text is mapped to numerical IDs using a **Vocabulary Tokenizer** (such as Byte-Pair Encoding or SentencePiece).

```
"Hello world! Unbelievable" ──> [15432, 1917, 0, 2341, 1209, 342]
```

### Key Token Rules:
* $1\text{ Token} \approx 4\text{ characters}$ or $0.75\text{ English words}$.
* $100\text{ Tokens} \approx 75\text{ words}$.
* **Prompt Tokens**: Input message + hidden chat template structural tags (`<|im_start|>`, `<|im_end|>`).
* **Completion Tokens**: Output tokens generated one by one by the model.

---

## 2. The Autoregressive Generation Loop

LLMs generate text **one single token at a time**. 

```mermaid
sequenceDiagram
    participant App as Mobile App
    participant Loop as Autoregressive Loop
    participant Model as llama.cpp Engine

    App->>Loop: User Prompt ("The cat sat on the")
    Loop->>Model: Tokenize & Evaluate Prompt
    Model-->>Loop: Token Probabilities -> "mat" (92%)
    Loop-->>App: Stream Token "mat" via SSE
    Loop->>Model: Append "mat" -> Evaluate ("The cat sat on the mat")
    Model-->>Loop: Token Probabilities -> "and" (85%)
    Loop-->>App: Stream Token "and" via SSE
    Loop->>Model: Append "and" -> Evaluate ...
    Model-->>Loop: Token Probabilities -> "<|im_end|>" (EOG)
    Loop-->>App: Stream [DONE]
```

Every new word generated is appended to the prompt history to predict the next word, until an **End-of-Generation (EOG)** token is encountered.

---

## 3. Quantization: Shrinking 70GB Models for 4GB Phones

Full-precision models use 16-bit or 32-bit floating-point numbers (`FP16`/`FP32`) for each weight parameter. A 7-billion parameter model in FP16 requires **14 GB of RAM**, causing mobile OS memory managers to immediately terminate the process.

**Quantization** compresses these weights into 4-bit or 5-bit integers (`Q4`, `Q5`), reducing memory requirements by up to **75%** with negligible loss in accuracy.

```
FP16 Weight:  3.1415926535... (16 Bits) ──> Q4 Integer: 3 (4 Bits)
```

### Quantization Types Compared:

| Quantization Format | Bits/Weight | Quality Retained | RAM Needed (1.5B Model) | Recommendation |
| :--- | :--- | :--- | :--- | :--- |
| **FP16** | 16 | 100% | 3.2 GB | Desktop/Server only |
| **Q8_0** | 8 | 99.9% | 1.8 GB | High precision testing |
| **Q5_K_S** | ~5 | 99.1% | 1.1 GB | Higher accuracy |
| **Q4_K_M** | **~4** | **98.2%** | **0.95 GB** | **🥇 Mobile Gold Standard** |
| **Q2_K** | 2 | ~75% | 0.5 GB | Poor quality (Not recommended) |

---

## 4. KV Cache (Key-Value Attention Cache)

Without a **KV Cache**, the model would have to re-evaluate the entire conversation from token #1 every time it generates token #100, resulting in exponential slowing ($\mathcal{O}(N^2)$).

The **KV Cache** stores the computed attention matrices of previous tokens in RAM. When generating token #101, the model only computes math for token #100 and reads previous context from the cache, maintaining constant $\mathcal{O}(1)$ decode time per token.

---

## 5. Hardware Acceleration (Vulkan, Metal MPS & Android NNAPI)

A smartphone contains three types of computational hardware:
* **CPU**: Sequential cores (e.g. ARM Cortex-X4). Great for app logic, slow for AI (~4 tokens/sec).
* **GPU**: Parallel vector cores (Adreno 750, Mali-G78, Apple Silicon GPU). Fast generation (~35 tokens/sec).
* **NPU (Neural Processing Unit)**: Dedicated AI tensor hardware (Snapdragon Hexagon, Google Tensor TPU). Low power consumption (**60% battery savings**).

```
Mobile AI Request
       │
 ┌─────┴─────────────────────┬─────────────────────────┐
 ▼                           ▼                         ▼
Vulkan GPU (Android)    Metal MPS GPU (iOS)     Android NNAPI (NPU)
• Parallel Compute      • Unified RAM Pool      • Low-power Tensor Math
• 32 tokens/sec         • 42 tokens/sec         • 60% Battery Savings
```

### Mobile Hardware Accelerators Compared:

| Feature | CPU Cores | Vulkan GPU (Android) ⚡ | Metal MPS (Apple iOS) ⚡ | Android NNAPI NPU 🔋 |
| :--- | :--- | :--- | :--- | :--- |
| **Target OS** | All Platforms | Android (Qualcomm, Exynos, Pixel) | iOS / iPadOS / macOS | Android 8.1+ (Hexagon, Tensor TPU) |
| **Hardware Engine** | ARM Cortex | Vulkan Compute Shaders | Metal Performance Shaders | Dedicated NPU Tensor Silicon |
| **Speed (Qwen 1.5B)** | ~4 tokens/sec | **~32 tokens/sec (8x)** | **~42 tokens/sec (10x)** | **~28 tokens/sec (7x)** |
| **Power Consumption** | 3,800 mW (High) | 2,900 mW (Medium) | 2,500 mW (Medium) | **1,200 mW (Ultra Low 🔋)** |
| **Thermal Profile** | Hot (+8 °C) | Warm (+5 °C) | Cool (+3 °C) | **Cool (+1.8 °C)** |

---

## 📊 Performance Speedometers: TTFT vs TPS

When benchmarking local mobile inference, two metrics matter:

1. **TTFT (Time To First Token)**:
   $$\text{TTFT (ms)} = T_{\text{first token}} - T_{\text{send prompt}}$$
   *Measures how fast the model evaluates the initial prompt.*

2. **TPS (Tokens Per Second)**:
   $$\text{TPS} = \frac{\text{Completion Tokens} - 1}{\text{Total Decode Time (s)}}$$
   *Measures the typing speed during streaming generation.*
