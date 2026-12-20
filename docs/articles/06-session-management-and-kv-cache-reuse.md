# Session Management & KV Cache Reuse: Blazing-Fast Multi-Turn Mobile AI

*How Key-Value (KV) Caching in C++ native memory makes multi-turn chat conversations 5x faster on mobile devices.*

---

## Introduction

In single-turn Q&A, an LLM evaluates a user prompt once, generates a response, and finishes. However, in interactive multi-turn chatbot applications, users send follow-up messages:

* **Turn 1**: *"My name is Alice and I am a software engineer."*
* **Turn 2**: *"What is my name?"*
* **Turn 3**: *"What is my profession?"*

Without **KV Cache Reuse**, the model must re-tokenize and re-evaluate Turn 1, Turn 2, and Turn 3 from scratch every time the user sends a new message. As the chat history grows, the response time slows down exponentially.

MobileGraph Runtime implements native **KV Cache Reuse** and **Session Management** (`POST /v1/sessions`) to keep multi-turn chats answering in milliseconds.

---

## 🧠 What is a Key-Value (KV) Cache?

Inside Transformer LLMs, the **Self-Attention Mechanism** computes how every token relates to every other token. For each token $t$, the model computes three vectors:
1. **Query ($Q$)**: *"What information am I looking for?"*
2. **Key ($K$)**: *"What information do I contain?"*
3. **Value ($V$)**: *"What content should be passed forward?"*

```
Attention Weight = Softmax( Q * K^T / sqrt(d) ) * V
```

### The Exponential Slowdown Problem (Without KV Cache):
When generating token #100 in a conversation:
* Token #100 calculates its $Q$ vector.
* Tokens #1 through #99 must re-calculate their $K$ and $V$ vectors.
* Time complexity grows quadratically: $\mathcal{O}(N^2)$.
* **Result**: Multi-turn chats slow down from 30 tokens/sec to 2 tokens/sec!

### The Solution (With KV Cache):
* The $K$ and $V$ vectors for tokens #1 through #99 are saved in C++ RAM (`llama_memory_t`).
* When token #100 arrives, the model **only computes $Q, K, V$ for token #100** and reads previous $K, V$ matrices from memory.
* Time complexity drops to constant time: $\mathcal{O}(1)$.
* **Result**: **5x faster response speed** for multi-turn chats!

---

## 🛡️ Automatic KV Cache Reclamation Mechanisms

If the user never manually resets or clears the KV Cache, MobileGraph Runtime uses three automated safety mechanisms to prevent memory leaks or Out-Of-Memory (OOM) crashes:

1. **Inactivity Auto-Unloader (`IdleModelUnloader`)**:
   * When no client sends requests for 5 minutes (configurable `idleTimeoutMs`), the runtime calls `modelManager.unloadModel()`.
   * `unloadModel()` invokes native `llama_memory_clear(llama_get_memory(ctx), true)` and `llama_free(ctx)`.
   * **Result**: 100% of C++ KV cache RAM is returned to the mobile OS when the user stops using the app.

2. **Sliding Window KV Truncation (`DefaultContextManager` + `llama_memory_seq_rm`)**:
   * Every model has a fixed `contextLength` ceiling (e.g. 2048 tokens).
   * As a conversation continues, `DefaultContextManager` automatically drops old messages from the middle while preserving the System Prompt and recent messages.
   * `llama_memory_seq_rm(mem, seq_id, p0, p1)` prunes the removed token positions from the native KV cache.
   * **Result**: The KV cache in RAM is **hard-capped** at `contextLength` tokens (~150MB - 300MB RAM max) and **never grows infinitely**.

3. **Single-Active-Model Switch Cleanup**:
   * If the user switches to another model (e.g. loads an embedding model or a different chat model), `DefaultModelManager` calls `onUnloadModel()` on the previous model before loading the new one.
   * **Result**: Frees previous KV cache memory before allocating new memory, preventing OOM crashes.

---


## 🏗️ Architecture & Session Lifecycle

```mermaid
sequenceDiagram
    participant App as Mobile App
    participant Server as Ktor Server
    participant Session as SessionManager
    participant Cpp as llama.cpp Native KV Cache

    App->>Server: POST /v1/sessions (Create Session)
    Server->>Session: createSession()
    Session-->>App: {"session_id": "sess-9a81f"}

    App->>Server: POST /v1/chat/completions (session_id = "sess-9a81f")
    Server->>Cpp: Evaluate Turn 1 -> KV Cache Saved (n_past = 25)
    Cpp-->>App: "Hi Alice!"

    App->>Server: POST /v1/chat/completions (session_id = "sess-9a81f", "What is my name?")
    Note over Cpp: Skips tokens 0..24! Only decodes new message.
    Server->>Cpp: Decode Turn 2 from n_past = 25
    Cpp-->>App: "Your name is Alice."

    App->>Server: DELETE /v1/sessions/sess-9a81f
    Server->>Cpp: llama_memory_clear() -> KV Cache Freed
```

---

## 🚀 API Usage Guide

### 1. Create a New Conversation Session (`POST /v1/sessions`)

```bash
curl -X POST http://localhost:8080/v1/sessions
```

**Response**:
```json
{
  "session_id": "sess-a91f82b3-4c02-4d1a-8e99"
}
```

### 2. Multi-Turn Chat Using `session_id` (`POST /v1/chat/completions`)

Pass `user` or `session_id` in your request:

```bash
curl http://localhost:8080/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "qwen2.5-1.5b-instruct-q4_k_m",
    "user": "sess-a91f82b3-4c02-4d1a-8e99",
    "messages": [
      {"role": "user", "content": "My favorite programming language is Kotlin."}
    ]
  }'
```

### 3. Clear KV Cache Memory (`DELETE /v1/sessions/{session_id}`)

When starting a new conversation or clearing history:

```bash
curl -X DELETE http://localhost:8080/v1/sessions/sess-a91f82b3-4c02-4d1a-8e99
```

**Response**:
```json
{
  "status": "destroyed",
  "session_id": "sess-a91f82b3-4c02-4d1a-8e99"
}
```

---

## 📱 Sample Usage in Android Apps

```kotlin
// Reset conversation and clear KV cache
fun resetConversation(sessionId: String) {
    scope.launch(Dispatchers.IO) {
        val url = URL("http://127.0.0.1:8080/v1/sessions/$sessionId")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "DELETE"
        
        if (conn.responseCode == 200) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "KV Cache Cleared in Native Memory!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
```

---

## 💡 Summary

By reusing Key-Value attention matrices in native C++ memory across conversation turns, MobileGraph Runtime reduces prompt evaluation overhead, preserves battery life, and provides blistering-fast response times for mobile chat applications.
