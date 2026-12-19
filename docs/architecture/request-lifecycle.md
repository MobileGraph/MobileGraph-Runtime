# Request Lifecycle

## End-to-End Inference Flow

```mermaid
sequenceDiagram
    autonumber
    actor Client as Client App (OpenAI SDK / HTTP)
    participant Ktor as Ktor HTTP Server
    participant Router as Route Handler
    participant Validator as RequestValidator
    participant Queue as RequestQueue (Backpressure)
    participant Service as GenerationService
    participant Backend as InferenceBackend
    participant Model as On-Device Model (llama.cpp / MediaPipe)

    Client->>Ktor: POST /v1/chat/completions (JSON / Stream)
    Ktor->>Router: Dispatch route
    Router->>Validator: Validate payload (schema, params)
    alt Validation Failed
        Validator-->>Router: RuntimeException.InvalidRequest
        Router-->>Ktor: 400 Bad Request (OpenAI Error JSON)
        Ktor-->>Client: Error Response
    end
    Validator-->>Router: Valid Request

    Router->>Queue: enqueue(requestId)
    alt Queue Full
        Queue-->>Router: false (Max depth exceeded)
        Router-->>Ktor: 429 Too Many Requests (Rate limit)
        Ktor-->>Client: Error Response
    end
    Queue-->>Router: true (Acquired slot)

    Router->>Service: complete() / completeStream()
    Service->>Backend: generate() / generateStream()
    Backend->>Model: Execute token generation loop

    alt Non-Streaming Request
        Model-->>Backend: Full generated text & usage
        Backend-->>Service: GenerationResult
        Service-->>Router: ChatCompletionResponse
        Router-->>Ktor: HTTP 200 OK (application/json)
        Ktor-->>Client: ChatCompletionResponse JSON
    else Streaming Request (stream=true)
        loop Token by Token
            Model-->>Backend: Token string
            Backend-->>Service: GenerationToken
            Service-->>Router: ChatCompletionChunk
            Router-->>Ktor: SSE format ("data: {json}\n\n")
            Ktor-->>Client: Stream event
        end
        Router-->>Ktor: SSE Done marker ("data: [DONE]\n\n")
        Ktor-->>Client: Stream terminated
    end

    Router->>Queue: complete(requestId) (Release slot)
```
