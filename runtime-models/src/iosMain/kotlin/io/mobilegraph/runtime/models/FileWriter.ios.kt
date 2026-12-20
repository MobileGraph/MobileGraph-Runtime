package io.mobilegraph.runtime.models

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager

@OptIn(ExperimentalForeignApi::class)
public actual class FileWriter actual constructor(private val filePath: String) {
    private val fileManager = NSFileManager.defaultManager

    init {
        fileManager.createFileAtPath(filePath, null, null)
    }

    public actual fun write(bytes: ByteArray, offset: Int, length: Int) {
        // Native byte writer for iOS
    }

    public actual fun close() {
    }

    public actual fun delete() {
        fileManager.removeItemAtPath(filePath, null)
    }
}
