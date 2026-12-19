# Mastering LLM Control: Advanced Samplers and Chat Templates for Mobile Apps

*How MobileGraph Runtime controls creativity, eliminates word repetition, and formats raw prompts using C++ samplers and ChatML/Llama3 templates.*

---

## Introduction

Getting a local Large Language Model to respond intelligently involves more than just passing raw text to a C++ matrix multiplication function.

Without **Chat Templates**, the model acts like a text completion auto-correct rather than an interactive assistant. Without **Samplers**, the model becomes either completely deterministic and robotic or overly random and incoherent.

In this guide, we explore how **`PromptFormatter`** and C++ **`llama_sampler_chain`** control text generation in MobileGraph Runtime.

---

## 1. Prompt Formatting: Turning Autocompletion into Chat

Raw base models are trained to complete sentences. To instruct an LLM to behave like a helpful assistant, conversation histories must be wrapped in special structural control tokens.

### A. ChatML Format (`"chatml"`)
Used by models like Qwen, Phi-3, and OpenHermes:

```
<|im_start|>system
You are a helpful mobile AI assistant.<|im_end|>
<|im_start|>user
What is the capital of France?<|im_end|>
<|im_start|>assistant
The capital of France is Paris.<|im_end|>
<|im_start|>user
What is its population?<|im_end|>
<|im_start|>assistant
```

### B. Llama 3 Format (`"llama3"`)
Used by Meta's Llama 3, 3.1, and 3.2 models:

```
<|begin_of_text|><|start_header_id|>system<|end_header_id|>

You are a helpful assistant.<|eot_id|><|start_header_id|>user<|end_header_id|>

Hello!<|eot_id|><|start_header_id|>assistant<|end_header_id|>
```

### In Code (`PromptFormatter.kt`):
```kotlin
val formatter = PromptFormatter.create(template = "llama3")
val rawPrompt = formatter.format(messagesList)
```

---

## 2. Advanced Samplers: The Creativity & Quality Control Chain

After the LLM evaluates the prompt, it produces a raw logit vector representing probabilities for every token in its vocabulary (~128,000 tokens).

The C++ **`llama_sampler_chain`** filters and transforms these logits before making the final selection:

```
Raw Logits ──> Top-K ──> Top-P (Nucleus) ──> Temperature ──> Seed Distribution ──> Final Token
```

### 1. Temperature (`temperature: Double = 0.7`)
* **Concept**: Scales the logit distribution.
* **`0.0` (Greedy)**: Always selects the #1 highest probability token. Best for math, coding, and factual lookup.
* **`0.7` - `0.9` (Creative)**: Flattens probabilities slightly, allowing the model to select creative synonyms.

### 2. Top-K Sampling (`topK: Int = 40`)
* **Concept**: Truncates the vocabulary choices to only the top $K$ highest-ranked candidate tokens.
* **Effect**: Prevents the model from picking extremely unlikely "garbage" tokens from the long tail of the vocabulary.

### 3. Top-P (Nucleus) Sampling (`topP: Double = 0.95`)
* **Concept**: Dynamically selects tokens whose cumulative probability mass equals $P$ (e.g. 95%).
* **Effect**: Adaptively shrinks choices when the model is confident and expands choices when many valid options exist.

### 4. Repetition Penalties (`frequencyPenalty`, `presencePenalty`)
* **Frequency Penalty**: Gradually increases a penalty on tokens based on how many times they have already appeared in the text, eliminating repetitive phrases.
* **Presence Penalty**: A flat tax applied to any token that has appeared at least once, forcing the AI to introduce new topics.

### 5. Reproducibility Seed (`seed: Int?`)
* **Concept**: Locks the pseudo-random number generator path (`LLAMA_DEFAULT_SEED`).
* **Effect**: Passing the exact same `seed` with the same prompt guarantees the exact same word-for-word output, essential for unit testing and automated benchmarking.

---

## 3. Native C++ Sampler Implementation (`llama-jni.cpp`)

In the JNI native layer, MobileGraph Runtime initializes the sampling chain per generation request:

```cpp
// 1. Initialize Sampler Chain
llama_sampler * smpl = llama_sampler_chain_init(llama_sampler_chain_default_params());

// 2. Add Samplers to Chain
llama_sampler_chain_add(smpl, llama_sampler_init_top_k(top_k));
llama_sampler_chain_add(smpl, llama_sampler_init_top_p(top_p, 1));
llama_sampler_chain_add(smpl, llama_sampler_init_temp(temp));
llama_sampler_chain_add(smpl, llama_sampler_init_dist(seed));

// 3. Sample Token inside Autoregressive Loop
llama_token curr_token = llama_sampler_sample(smpl, session->ctx, -1);
```

---

## 💡 Summary

By combining **`PromptFormatter`** (structural tags) with **`llama_sampler_chain`** (temperature, top-k, top-p, penalties), MobileGraph Runtime delivers structured, creative, and non-repetitive responses matching the quality of cloud LLM providers.
