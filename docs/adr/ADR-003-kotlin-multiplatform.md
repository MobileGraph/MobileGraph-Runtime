# ADR-003: Kotlin Multiplatform

## Status
Accepted

## Context
MobileGraph Runtime targets both Android and iOS. We need to choose a technology that maximizes code sharing while maintaining platform-native performance for inference.

## Decision
Use Kotlin Multiplatform (KMP) with `expect`/`actual` declarations for platform-specific code (logging, UUID generation, file I/O). Share all domain models, service logic, API mapping, and HTTP server code in `commonMain`.

## Consequences
### Positive
- ~90% code sharing between Android and iOS
- Kotlin coroutines and Flow are ideal for streaming inference
- Ktor Server CIO works on both JVM/Android and Kotlin/Native
- kotlinx.serialization provides zero-reflection JSON on all platforms
- Single team maintains a single codebase

### Negative
- iOS integration requires XCFramework distribution
- Kotlin/Native has different memory model considerations
- Some libraries are JVM-only and need platform alternatives
- Build times are longer than single-platform projects

## Alternatives Considered
1. **Native per platform** (Kotlin for Android, Swift for iOS) — Duplicated logic, divergent APIs
2. **C/C++ shared core** — Maximum portability but poor developer experience, no coroutines
3. **Flutter/React Native** — Not suitable for a library/runtime; designed for UI apps
