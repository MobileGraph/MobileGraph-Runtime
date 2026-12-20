package io.mobilegraph.runtime.models

import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import io.ktor.utils.io.*
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HuggingFaceDownloaderTest {

    @Test
    fun testMockDownloadFlow() = runTest {
        val mockEngine = MockEngine { _ ->
            respond(
                content = ByteReadChannel("Mock GGUF Model Data Payload".encodeToByteArray()),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentLength, "30"),
            )
        }

        val client = HttpClient(mockEngine)
        val repository = InMemoryModelRepository()
        val downloader = HuggingFaceDownloader(client = client, repository = repository)

        val progressList = downloader.download(
            url = "https://huggingface.co/mock/model.gguf",
            destinationPath = "/tmp/mock-model.gguf",
        ).toList()

        assertTrue(progressList.isNotEmpty())
        val lastProgress = progressList.last()
        assertEquals(DownloadState.COMPLETED, lastProgress.state)
        assertEquals(1.0f, lastProgress.progress)

        val discovered = repository.discoverModels()
        assertEquals(1, discovered.size)
        assertEquals("mock-model", discovered[0].id)
    }
}
