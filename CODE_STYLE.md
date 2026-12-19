# Code Style Guide

## Naming Conventions

| Element | Convention | Example |
|:--|:--|:--|
| Package | lowercase, no underscores | `io.mobilegraph.runtime.core` |
| Class/Interface | PascalCase | `InferenceBackend`, `ModelManager` |
| Interface impl | `Default` prefix | `DefaultGenerationService` |
| Function | camelCase | `loadModel()`, `generateStream()` |
| Property | camelCase | `modelState`, `maxTokens` |
| Constant | SCREAMING_SNAKE_CASE | `API_PREFIX`, `CONTENT_TYPE_JSON` |
| Enum entry | SCREAMING_SNAKE_CASE | `CHAT_COMPLETION`, `GPU_ACCELERATION` |
| Type parameter | Single letter | `T`, `R` |

## Package Organization

```
io.mobilegraph.runtime.{module}/
├── domain/          # Data classes, enums, value objects
├── service/         # Interfaces
│   └── impl/        # Default implementations
├── routes/          # HTTP route handlers (server only)
└── ...
```

## Architecture Rules

1. **Dependency direction:** `common` ← `core` ← `backends`/`models` ← `api` ← `server`
2. **No circular dependencies** between modules
3. **Only `runtime-server`** may depend on Ktor
4. **Only `runtime-common`** may use `expect`/`actual` declarations
5. **All public API types** must be `@Serializable`
6. **Use `RuntimeResult<T>`** for operations that can fail (not exceptions)
7. **Use `Flow<T>`** for streaming data

## Error Handling

- Throw `RuntimeException` subtypes for domain errors
- Use `RuntimeResult<T>` return types in service interfaces
- Map exceptions to HTTP status codes in `ErrorMapper`
- Never expose stack traces to API consumers

## Logging

- Use `RuntimeLogger` (never `println` or `Log.d` directly)
- Use lazy message lambdas: `logger.d(TAG) { "message" }`
- Tag = class name or module name
- Log at appropriate levels:
  - `VERBOSE`: Extremely detailed internal state
  - `DEBUG`: Developer debugging information
  - `INFO`: Significant lifecycle events (start, stop, model loaded)
  - `WARN`: Recoverable issues
  - `ERROR`: Failures that affect functionality

## Documentation

- All public APIs must have KDoc
- Include `@param`, `@return`, `@throws` where applicable
- Document non-obvious behavior and constraints
- Use code examples in KDoc for complex APIs
