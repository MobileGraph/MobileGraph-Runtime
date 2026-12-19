# ADR-007: Single Active Model

## Status
Accepted

## Context
Mobile devices have limited RAM (4-8 GB total, shared with OS and apps). LLM models consume 2-8 GB. We need to decide how many models can be loaded simultaneously.

## Decision
Only one model may be loaded at a time. Loading a new model automatically unloads the previous one.

## Consequences
### Positive
- Predictable memory usage — at most one model's memory footprint
- Simpler model lifecycle management
- No risk of OOM from multiple concurrent models
- Clear mental model for developers

### Negative
- Model switching has latency (unload + load)
- Cannot serve requests from different models concurrently
- Some use cases (e.g., embedding model + chat model) require sequential loading

## Alternatives Considered
1. **Multiple concurrent models** — Flexible but risky on mobile (OOM kills the app)
2. **Model pool with eviction** — Sophisticated but complex; appropriate for servers, not mobile
3. **Hot/cold model slots** — Keep one model warm, others unloaded; adds complexity for marginal benefit on mobile

## Future
When devices have 16+ GB RAM, we may revisit this decision and allow a small number of concurrent models with memory-aware scheduling.
