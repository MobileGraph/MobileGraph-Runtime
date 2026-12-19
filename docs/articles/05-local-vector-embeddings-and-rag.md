# Local Vector Embeddings & On-Device RAG with MobileGraph Runtime

*How MobileGraph Runtime converts text into high-dimensional vector embeddings on-device to power private semantic search and RAG.*

---

## Introduction

While Large Language Models (LLMs) excel at generating human-like responses, they need external context to answer questions about private user data (e.g., local PDF documents, personal notes, or chat history).

To give an AI access to local documents without uploading them to the cloud, developers use **Retrieval-Augmented Generation (RAG)**. The heart of RAG is **Vector Embeddings** — converting text into mathematical coordinate vectors that capture semantic meaning.

MobileGraph Runtime implements the standard OpenAI **`POST /v1/embeddings`** endpoint, generating vector embeddings locally on Android and iOS hardware.

---

## 🏗️ Architecture & Vector Extraction Flow

```mermaid
flowchart TD
    App[Mobile App / RAG Pipeline] -->|POST /v1/embeddings| Server[Embedded Ktor Server]
    Server -->|EmbeddingRequest| Service[DefaultEmbeddingService]
    Service -->|backend.embeddings| Llama[LlamaBackend]
    Llama -->|nativeEmbedding| JNI[llama-jni.cpp]
    JNI -->|llama_get_embeddings| Engine[llama.cpp Engine]
    Engine -->|FloatArray [0.012, -0.045, ...]| App
```

### How `llama.cpp` Extracts Vector Embeddings:
1. **Tokenization**: Input text string is tokenized into token IDs.
2. **Context Evaluation**: Tokens are passed through model layers via `llama_decode()`.
3. **Hidden State Extraction**: Instead of predicting the next token, the C++ engine extracts the raw float vector from the last hidden layer using `llama_get_embeddings_ith(ctx, -1)`.
4. **Dimension Count**: Returns an array of $N$ floats (e.g. 384, 768, 1536, or 2048 dimensions depending on the model).

---

## 💡 Core Terminologies Explained

### 1. What is an Embedding?
An embedding is a list of floating-point numbers (e.g. `[0.012, -0.045, 0.089, ...]`) that places a piece of text into a high-dimensional concept space.
* Words/sentences with **similar meanings** are placed close to each other in this mathematical space.
* *"The cat sat on the mat"* and *"A feline rested on the rug"* will produce vectors that point in nearly the same direction.

### 2. Cosine Similarity
To check if two sentences mean the same thing, you calculate the **dot product** (Cosine Similarity) of their vectors:
$$\text{Similarity}(\mathbf{A}, \mathbf{B}) = \frac{\mathbf{A} \cdot \mathbf{B}}{\|\mathbf{A}\| \|\mathbf{B}\|}$$
* **`1.0`**: Identical semantic meaning.
* **`0.0`**: Completely unrelated concepts.
* **`-1.0`**: Opposite meanings.

### 3. On-Device RAG (Retrieval-Augmented Generation)
1. **Chunking**: Split local documents into small paragraphs.
2. **Embedding**: Call `POST /v1/embeddings` to generate vectors for each paragraph and store them in a local SQLite/Room database.
3. **Query**: When a user asks a question, convert the question to a vector.
4. **Search**: Find the top 3 paragraphs with the highest Cosine Similarity.
5. **Prompting**: Send those 3 paragraphs + question to `POST /v1/chat/completions` for the final answer.

---

## 🚀 Usage Guide & API Specs

### 1. Generating Embeddings via cURL

```bash
curl http://localhost:8080/v1/embeddings \
  -H "Content-Type: application/json" \
  -d '{
    "model": "qwen2.5-1.5b-instruct-q4_k_m",
    "input": [
      "On-device AI is private and fast.",
      "Local LLMs protect user privacy."
    ]
  }'
```

### OpenAI-Compatible JSON Response:
```json
{
  "object": "list",
  "data": [
    {
      "object": "embedding",
      "embedding": [0.01243, -0.04512, 0.08921, 0.00341, -0.01298],
      "index": 0
    },
    {
      "object": "embedding",
      "embedding": [0.01189, -0.04390, 0.08811, 0.00312, -0.01150],
      "index": 1
    }
  ],
  "model": "qwen2.5-1.5b-instruct-q4_k_m",
  "usage": {
    "prompt_tokens": 12,
    "total_tokens": 12
  }
}
```

---

## 📱 Android Sample Implementation

```kotlin
suspend fun generateLocalEmbedding(text: String): List<Float> = withContext(Dispatchers.IO) {
    val url = URL("http://127.0.0.1:8080/v1/embeddings")
    val conn = url.openConnection() as HttpURLConnection
    conn.requestMethod = "POST"
    conn.setRequestProperty("Content-Type", "application/json")
    conn.doOutput = true

    val jsonPayload = """
        {
          "model": "qwen2.5-1.5b-instruct-q4_k_m",
          "input": ["${text}"]
        }
    """.trimIndent()

    conn.outputStream.write(jsonPayload.toByteArray(Charsets.UTF_8))

    val responseStr = conn.inputStream.bufferedReader().readText()
    val jsonObj = JSONObject(responseStr)
    val embeddingArray = jsonObj.getJSONArray("data")
        .getJSONObject(0)
        .getJSONArray("embedding")

    val vector = mutableListOf<Float>()
    for (i in 0 until embeddingArray.length()) {
        vector.add(embeddingArray.getDouble(i).toFloat())
    }
    vector
}
```

---

## 💡 Summary

By combining local vector generation via **`POST /v1/embeddings`** with local chat completions via **`POST /v1/chat/completions`**, developers can build 100% private, offline RAG search engines directly on mobile devices without any cloud subscription fees.
