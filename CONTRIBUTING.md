# Contributing to MobileGraph Runtime

Thank you for your interest in contributing! This guide will help you get started.

## Getting Started

1. Fork the repository
2. Clone your fork
3. Create a feature branch from `main`
4. Make your changes
5. Submit a pull request

## Branch Naming

Use descriptive branch names:

```
feature/llama-cpp-backend
fix/streaming-chunking-bug
docs/update-architecture
refactor/model-manager-state
chore/update-ktor-version
```

## Pull Request Guidelines

### Before Submitting

- [ ] Code compiles: `./gradlew build`
- [ ] Tests pass: `./gradlew check`
- [ ] New code has tests
- [ ] Documentation is updated if needed
- [ ] Commit messages are clear and descriptive

### PR Description

Include:
- **What** changed and **why**
- Link to related issue (if any)
- Screenshots or curl examples for API changes
- Migration notes for breaking changes

### Review Process

1. All PRs require at least one approval
2. CI must pass (build + tests)
3. Maintainers may request changes
4. Squash merge is preferred for clean history

## Coding Style

### Kotlin

- Follow [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
- Use `public` visibility explicitly for API surfaces
- Document all public APIs with KDoc
- Prefer `sealed class` for type hierarchies
- Prefer `data class` for value types
- Prefer `interface` over abstract class
- Use `@Serializable` for all API models

### Naming

- Interfaces: noun (e.g., `InferenceBackend`, `ModelManager`)
- Implementations: `Default` prefix (e.g., `DefaultGenerationService`)
- Extensions: verb (e.g., `asRuntimeResult()`)
- Constants: `SCREAMING_SNAKE_CASE`
- Packages: lowercase, no underscores

### Architecture Rules

- Inner modules must NOT depend on outer modules
- Only `runtime-server` may depend on Ktor
- Domain models must be serializable with `kotlinx.serialization`
- Use `RuntimeResult<T>` for fallible operations, not exceptions
- Use `Flow<T>` for streaming data

## Testing

### Running Tests

```bash
# All tests
./gradlew check

# Specific module
./gradlew :runtime-core:test

# Android tests
./gradlew :runtime-server:testDebugUnitTest
```

### Writing Tests

- Place tests in `src/commonTest/kotlin/` for shared tests
- Use `kotlin-test` assertions
- Use `kotlinx-coroutines-test` for coroutine testing
- Mock backends using `MockInferenceBackend`
- Test API contracts, not implementation details

## Adding a New Backend

1. Create a new module: `runtime-backends/runtime-backend-{name}/`
2. Implement `InferenceBackend` interface
3. Implement `BackendFactory`
4. Add tests
5. Register in documentation
6. Add a sample usage

## Reporting Issues

- Use GitHub Issues
- Include: steps to reproduce, expected vs actual behavior, device/OS info
- For security issues, see [SECURITY.md](SECURITY.md)

## License

By contributing, you agree that your contributions will be licensed under the Apache License 2.0.
