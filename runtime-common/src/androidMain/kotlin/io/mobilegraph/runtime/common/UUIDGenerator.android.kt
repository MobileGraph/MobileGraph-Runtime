package io.mobilegraph.runtime.common

import java.util.UUID

public actual fun generateUUID(): String = UUID.randomUUID().toString()
