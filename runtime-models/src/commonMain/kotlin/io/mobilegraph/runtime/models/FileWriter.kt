package io.mobilegraph.runtime.models

/**
 * Cross-platform file writer for streaming downloads.
 */
public expect class FileWriter(filePath: String) {
    public fun write(bytes: ByteArray, offset: Int, length: Int)
    public fun close()
    public fun delete()
}
