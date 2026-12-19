package io.mobilegraph.runtime.models

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSFileType
import platform.Foundation.NSFileTypeRegular
import platform.Foundation.NSNumber

@OptIn(ExperimentalForeignApi::class)
public actual fun scanDirectoryFiles(dirPath: String): List<FileInfo> {
    val fileManager = NSFileManager.defaultManager
    val results = mutableListOf<FileInfo>()

    val contents = fileManager.contentsOfDirectoryAtPath(dirPath, null) as? List<*> ?: return emptyList()
    for (item in contents) {
        val fileName = item as? String ?: continue
        val fullPath = "$dirPath/$fileName"
        val attrs = fileManager.attributesOfItemAtPath(fullPath, null) as? Map<*, *> ?: continue
        val fileType = attrs[NSFileType] as? String
        if (fileType == NSFileTypeRegular) {
            val fileSize = (attrs[NSFileSize] as? NSNumber)?.longLongValue ?: 0L
            results.add(FileInfo(fileName, fullPath, fileSize))
        }
    }

    return results
}
