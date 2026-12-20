package io.mobilegraph.runtime.models

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.utils.io.*
import io.mobilegraph.runtime.common.RuntimeLogger
import io.mobilegraph.runtime.common.SystemClock
import io.mobilegraph.runtime.common.generateUUID
import io.mobilegraph.runtime.common.platformLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Download manager implementation for streaming downloads from HuggingFace and remote URLs.
 */
public class HuggingFaceDownloader(
    private val client: HttpClient = HttpClient(CIO),
    private val repository: ModelRepository? = null,
    private val logger: RuntimeLogger = platformLogger(),
) : DownloadManager {

    private val mutex = Mutex()
    private val activeJobs = mutableMapOf<String, Job>()
    private val activeStatuses = mutableMapOf<String, DownloadProgress>()

    override fun download(
        url: String,
        destinationPath: String,
    ): Flow<DownloadProgress> = callbackFlow {
        val downloadId = "dl-${generateUUID()}"
        val writer = FileWriter(destinationPath)
        val startTime = SystemClock.now().toEpochMilliseconds()

        try {
            logger.i(TAG) { "Starting download from URL: $url to $destinationPath" }

            val initialProgress = DownloadProgress(
                downloadId = downloadId,
                progress = 0.0f,
                bytesDownloaded = 0L,
                totalBytes = -1L,
                state = DownloadState.DOWNLOADING,
            )
            updateStatus(initialProgress)
            trySend(initialProgress)

            client.prepareGet(url).execute { response ->
                if (!response.status.isSuccess()) {
                    val errorMsg = "HTTP download failed with status ${response.status}"
                    logger.e(TAG) { errorMsg }
                    val failedProgress = initialProgress.copy(
                        state = DownloadState.FAILED,
                        errorMessage = errorMsg,
                    )
                    updateStatus(failedProgress)
                    trySend(failedProgress)
                    writer.delete()
                    close()
                    return@execute
                }

                val totalBytes = response.contentLength() ?: -1L
                val channel: ByteReadChannel = response.bodyAsChannel()
                val buffer = ByteArray(64 * 1024)
                var downloadedBytes = 0L

                while (!channel.isClosedForRead) {
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read <= 0) break

                    writer.write(buffer, 0, read)
                    downloadedBytes += read

                    val now = SystemClock.now().toEpochMilliseconds()
                    val elapsedSec = (now - startTime) / 1000.0
                    val speed = if (elapsedSec > 0) (downloadedBytes / elapsedSec).toLong() else 0L

                    val progressRatio = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes.toFloat()) else 0.0f
                    val remainingBytes = if (totalBytes > 0) (totalBytes - downloadedBytes) else 0L
                    val eta = if (speed > 0) (remainingBytes / speed) else -1L

                    val currentProgress = DownloadProgress(
                        downloadId = downloadId,
                        progress = progressRatio.coerceIn(0.0f, 1.0f),
                        bytesDownloaded = downloadedBytes,
                        totalBytes = totalBytes,
                        speedBytesPerSec = speed,
                        etaSeconds = eta,
                        state = DownloadState.DOWNLOADING,
                    )
                    updateStatus(currentProgress)
                    trySend(currentProgress)
                }

                writer.close()

                val completedProgress = DownloadProgress(
                    downloadId = downloadId,
                    progress = 1.0f,
                    bytesDownloaded = downloadedBytes,
                    totalBytes = if (totalBytes > 0) totalBytes else downloadedBytes,
                    state = DownloadState.COMPLETED,
                )
                updateStatus(completedProgress)
                trySend(completedProgress)

                logger.i(TAG) { "Download completed successfully: $destinationPath ($downloadedBytes bytes)" }

                // Auto-register model in repository
                val filename = destinationPath.substringAfterLast('/').substringAfterLast('\\')
                val format = ModelFormat.fromPath(filename)
                if (format != ModelFormat.UNKNOWN) {
                    val modelId = filename.substringBeforeLast('.')
                    val descriptor = ModelDescriptor(
                        id = modelId,
                        path = destinationPath,
                        format = format,
                        sizeBytes = downloadedBytes,
                        quantization = QuantizationDetector.detect(filename),
                        displayName = modelId,
                    )
                    (repository as? FileSystemModelRepository)?.registerModel(descriptor)
                    (repository as? InMemoryModelRepository)?.registerModel(descriptor)
                }

                close()
            }
        } catch (e: CancellationException) {
            writer.delete()
            val cancelledProgress = DownloadProgress(
                downloadId = downloadId,
                progress = 0.0f,
                bytesDownloaded = 0L,
                totalBytes = -1L,
                state = DownloadState.CANCELLED,
            )
            updateStatus(cancelledProgress)
            trySend(cancelledProgress)
            close()
        } catch (e: Exception) {
            writer.delete()
            val failedProgress = DownloadProgress(
                downloadId = downloadId,
                progress = 0.0f,
                bytesDownloaded = 0L,
                totalBytes = -1L,
                state = DownloadState.FAILED,
                errorMessage = e.message ?: "Download failed",
            )
            updateStatus(failedProgress)
            trySend(failedProgress)
            close()
        }
    }

    override suspend fun cancel(downloadId: String) {
        mutex.withLock {
            activeJobs[downloadId]?.cancel()
            activeJobs.remove(downloadId)
        }
    }

    override suspend fun status(downloadId: String): DownloadProgress? = mutex.withLock { activeStatuses[downloadId] }

    private suspend fun updateStatus(progress: DownloadProgress) {
        mutex.withLock {
            activeStatuses[progress.downloadId] = progress
        }
    }

    private companion object {
        const val TAG = "HuggingFaceDownloader"
    }
}
