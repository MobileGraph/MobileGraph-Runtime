package io.mobilegraph.runtime.models

import kotlinx.coroutines.flow.Flow

/**
 * Interface for downloading models from remote sources.
 *
 * This is a placeholder interface for Phase 2 implementation.
 * Initially stubbed to define the contract.
 */
public interface DownloadManager {
    /**
     * Downloads a model from the given URL.
     *
     * @param url the download URL
     * @param destinationPath where to save the model file
     * @return a flow of download progress (0.0 to 1.0)
     */
    public fun download(
        url: String,
        destinationPath: String,
    ): Flow<DownloadProgress>

    /**
     * Cancels an in-progress download.
     */
    public suspend fun cancel(downloadId: String)

    /**
     * Returns the status of an active download.
     */
    public suspend fun status(downloadId: String): DownloadProgress?
}

/**
 * Progress of a model download.
 */
public data class DownloadProgress(
    /** Unique download identifier. */
    val downloadId: String,
    /** Download progress from 0.0 to 1.0. */
    val progress: Float,
    /** Bytes downloaded so far. */
    val bytesDownloaded: Long,
    /** Total file size in bytes (-1 if unknown). */
    val totalBytes: Long,
    /** Current download state. */
    val state: DownloadState,
)

/**
 * State of a download operation.
 */
public enum class DownloadState {
    PENDING,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED,
}
