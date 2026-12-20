package io.mobilegraph.runtime.models

import kotlinx.coroutines.flow.Flow

/**
 * Interface for downloading models from remote sources (such as HuggingFace).
 */
public interface DownloadManager {
    /**
     * Downloads a model file from a URL to a local destination path.
     *
     * @param url remote download URL (e.g. HuggingFace .gguf URL)
     * @param destinationPath local file path where the model should be saved
     * @return a flow emitting live [DownloadProgress] updates
     */
    public fun download(
        url: String,
        destinationPath: String,
    ): Flow<DownloadProgress>

    /**
     * Cancels an in-progress download by ID.
     */
    public suspend fun cancel(downloadId: String)

    /**
     * Returns the current progress status of a download.
     */
    public suspend fun status(downloadId: String): DownloadProgress?
}

/**
 * Progress status of an active or completed model download.
 */
public data class DownloadProgress(
    /** Unique download identifier. */
    val downloadId: String,
    /** Download completion ratio from 0.0f to 1.0f. */
    val progress: Float,
    /** Total bytes downloaded so far. */
    val bytesDownloaded: Long,
    /** Total size of the file in bytes (-1 if unknown). */
    val totalBytes: Long,
    /** Instantaneous download speed in bytes per second. */
    val speedBytesPerSec: Long = 0L,
    /** Estimated time remaining in seconds (-1 if unknown). */
    val etaSeconds: Long = -1L,
    /** Current download state. */
    val state: DownloadState,
    /** Optional error description if state is FAILED. */
    val errorMessage: String? = null,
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
