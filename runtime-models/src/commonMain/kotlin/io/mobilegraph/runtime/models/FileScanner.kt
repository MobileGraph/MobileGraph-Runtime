package io.mobilegraph.runtime.models

/**
 * Basic file information returned by [scanDirectoryFiles].
 */
public data class FileInfo(
    val name: String,
    val absolutePath: String,
    val sizeBytes: Long,
)

/**
 * Scans a directory for files across platforms.
 *
 * @param dirPath absolute path to the directory
 * @return list of files found in the directory
 */
public expect fun scanDirectoryFiles(dirPath: String): List<FileInfo>
