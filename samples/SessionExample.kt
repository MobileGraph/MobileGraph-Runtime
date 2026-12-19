package io.mobilegraph.runtime.samples

/**
 * Sample: Session & Context Window Management
 *
 * Demonstrates how MobileGraph Runtime manages conversation context,
 * token budgets, and sliding window truncation.
 */

/*
 * Step 1: Initialize ContextManager and Request
 *
 * ```kotlin
 * val contextManager = DefaultContextManager()
 *
 * val messages = listOf(
 *     ChatMessage(role = ChatMessage.Role.SYSTEM, content = "You are a concise AI assistant."),
 *     ChatMessage(role = ChatMessage.Role.USER, content = "My name is Alice."),
 *     ChatMessage(role = ChatMessage.Role.ASSISTANT, content = "Nice to meet you, Alice!"),
 *     ChatMessage(role = ChatMessage.Role.USER, content = "What is my name?")
 * )
 *
 * // Fit conversation into constrained 512-token context window
 * val fittedMessages = contextManager.fitToContext(messages, maxTokens = 512)
 * ```
 *
 * Step 2: Manage Sessions
 *
 * ```kotlin
 * val sessionManager = DefaultSessionManager()
 *
 * // Create a unique session
 * val sessionId = sessionManager.createSession()
 *
 * // Verify session exists
 * val exists = sessionManager.hasSession(sessionId) // true
 *
 * // Destroy session when user closes conversation
 * sessionManager.destroySession(sessionId)
 * ```
 */
