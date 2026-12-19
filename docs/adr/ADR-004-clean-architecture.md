# ADR-004: Clean Architecture

## Status
Accepted

## Context
The runtime has multiple concerns: HTTP handling, API validation, business logic, model management, and inference. These need clear boundaries to maintain testability and extensibility.

## Decision
Apply Clean Architecture with strict layering. Inner modules (common, core) define interfaces and domain types. Outer modules (server) implement and compose. The dependency rule is enforced by Gradle module boundaries — inner modules cannot import outer modules.

## Consequences
### Positive
- Each module can be tested in isolation
- The runtime can be embedded without the HTTP server
- Clear contracts between layers
- New features don't break existing modules

### Negative
- More files and modules than a monolithic approach
- Data mapping between layers (e.g., BackendResult → ChatCompletionResponse)
- Steeper initial learning curve for contributors

## Alternatives Considered
1. **Monolithic module** — Simpler structure but poor testability and high coupling
2. **Hexagonal Architecture** — Similar benefits but adds ports/adapters terminology overhead
3. **Microservices** — Inappropriate for an embedded mobile library
