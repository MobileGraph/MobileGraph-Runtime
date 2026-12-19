# ADR-005: Embedded HTTP Server

## Status
Accepted

## Context
MobileGraph Runtime exposes an OpenAI-compatible API. The API needs to be served over HTTP from within the mobile application. We need to choose an embedded HTTP server solution.

## Decision
Use Ktor Server with the CIO (Coroutine I/O) engine. It runs in-process within the application, listening on a configurable port (default: 8080).

## Consequences
### Positive
- CIO is the only Ktor engine that supports both JVM/Android and Kotlin/Native (iOS)
- Coroutine-based — integrates naturally with the rest of the runtime
- Lightweight — no external native dependencies
- First-class support for content negotiation, CORS, routing, SSE
- Well-maintained by JetBrains

### Negative
- No HTTPS support on native targets without a reverse proxy
- Server runs in the same process — a crash in inference crashes the server
- Android requires careful lifecycle management (foreground service) for background operation
- iOS background execution limitations apply

## Alternatives Considered
1. **NanoHTTPD** — Java-only, no coroutines, no KMP support, abandoned maintenance
2. **Netty** — JVM-only, heavy dependency, not KMP-compatible
3. **Custom HTTP parser** — Maximum control but massive development effort
4. **Unix socket** — Avoids port conflicts but harder for clients to connect
