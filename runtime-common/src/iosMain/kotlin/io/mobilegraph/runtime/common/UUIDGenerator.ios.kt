package io.mobilegraph.runtime.common

import platform.Foundation.NSUUID

public actual fun generateUUID(): String = NSUUID().UUIDString()
