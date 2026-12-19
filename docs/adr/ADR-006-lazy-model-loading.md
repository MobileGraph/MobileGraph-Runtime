# ADR-006: Lazy Model Loading

## Status
Accepted

## Context
LLM model files are large (2-8 GB) and take significant time to load (2-30 seconds). We need to decide when models are loaded into memory.

## Decision
Models are loaded on-demand via an explicit `loadModel()` call. The server starts immediately without loading any model. The `/health` and `/ready` endpoints reflect whether a model is loaded.

## Consequences
### Positive
- Server starts instantly (< 100ms)
- Health checks work before any model is loaded
- Application controls timing (e.g., load after user opts in, or during splash screen)
- Memory is only consumed when needed
- Supports future idle unloading — automatically free memory when model is unused

### Negative
- First inference request after load takes longer (cold start)
- Applications must handle the "no model loaded" state gracefully
- Two-step startup (start server → load model) is slightly more complex than one-step

## Alternatives Considered
1. **Eager loading at startup** — Simpler but blocks server start, wastes memory if model isn't needed
2. **Load on first request** — Transparent but causes unpredictable latency on the first request
