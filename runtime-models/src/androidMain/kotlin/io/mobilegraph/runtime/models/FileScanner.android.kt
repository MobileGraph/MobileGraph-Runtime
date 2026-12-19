package io.mobilegraph.runtime.models

import java.io.File

public actual fun scanDirectoryFiles(dirPath: String): List<FileInfo> {
    val dir = File(dirPath)
    if (!dir.exists() || !dir.isDirectory) return emptyList()

    val results = mutableListOf<FileInfo>()
    try {
        dir.walkTopDown().maxDepth(3).forEach { file ->
            if (file.isFile) {
                results.add(FileInfo(file.name, file.absolutePath, file.length()))
            }
        }
    } catch (e: Exception) {
        // Ignore unreadable directories
    }
    return results
}
