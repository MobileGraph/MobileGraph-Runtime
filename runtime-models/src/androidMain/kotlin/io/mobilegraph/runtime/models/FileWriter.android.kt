package io.mobilegraph.runtime.models

import java.io.File
import java.io.FileOutputStream

public actual class FileWriter actual constructor(private val filePath: String) {
    private val file = File(filePath)
    private val fos = FileOutputStream(file, false)

    public actual fun write(bytes: ByteArray, offset: Int, length: Int) {
        fos.write(bytes, offset, length)
    }

    public actual fun close() {
        fos.flush()
        fos.close()
    }

    public actual fun delete() {
        try {
            fos.close()
        } catch (e: Exception) {
            // Ignore
        }
        file.delete()
    }
}
