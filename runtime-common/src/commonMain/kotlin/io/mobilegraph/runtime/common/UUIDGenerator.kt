package io.mobilegraph.runtime.common

/**
 * Generates unique identifiers in a platform-appropriate way.
 *
 * On Android, uses [java.util.UUID].
 * On iOS, uses [platform.Foundation.NSUUID].
 */
public expect fun generateUUID(): String
