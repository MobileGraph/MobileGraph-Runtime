# ADR-001: OpenAI-Compatible API

## Status
Accepted

## Context
MobileGraph Runtime needs a REST API for applications to interact with locally-running LLMs. We need to decide on the API design — whether to create a proprietary API or adopt an existing standard.

## Decision
Adopt the OpenAI Chat Completions API as the standard API for MobileGraph Runtime. Implement `POST /v1/chat/completions`, `POST /v1/embeddings`, and `GET /v1/models` with full JSON schema compatibility.

## Consequences
### Positive
- Zero learning curve for developers already using OpenAI
- Drop-in replacement — switch between cloud and local with one config change
- Compatible with every OpenAI client library (Python, JS, Swift, Kotlin, etc.)
- Compatible with frameworks like LangChain, MobileGraph SDK, and others

### Negative
- Some OpenAI features are not applicable locally (fine-tuning, assistants API)
- Must return proper error responses for unsupported features
- Locked into OpenAI's schema evolution decisions

## Alternatives Considered
1. **Custom proprietary API** — Maximum flexibility but high adoption friction
2. **gRPC** — Better performance but worse mobile compatibility and debugging
3. **GraphQL** — Overkill for the simple request/response pattern of inference
