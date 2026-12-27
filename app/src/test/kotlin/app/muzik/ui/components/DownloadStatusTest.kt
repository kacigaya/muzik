package app.muzik.ui.components

import androidx.work.WorkInfo
import androidx.work.workDataOf
import app.muzik.data.model.Download
import app.muzik.data.model.DownloadState
import app.muzik.download.DOWNLOAD_ID
import app.muzik.download.DOWNLOAD_PROGRESS
import app.muzik.download.fetch.downloadFailure
import app.muzik.download.fetch.fetchInChunks
import app.muzik.ui.components.tracks.DownloadBatch
import app.muzik.ui.components.tracks.DownloadInfo
import app.muzik.ui.components.tracks.downloadInfo
import app.muzik.ui.components.tracks.nextBatch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import java.io.File
import java.io.IOException
import java.util.UUID

class DownloadStatusTest {
    @Test
    fun batchCountsFinishedSongsUntilTheQueueEmpties() {
        val first = nextBatch(null, setOf("a", "b"))
        val second = nextBatch(first, setOf("b", "c"))
        assertEquals(setOf("a", "b", "c"), second?.ids)
        assertEquals(1, second?.done)
        assertNull(nextBatch(second, emptySet()))
        assertEquals(DownloadBatch(setOf("d"), setOf("d")), nextBatch(null, setOf("d")))
    }

    @Test
    fun keepsFailureReasonsAfterWorkManagerPrunesTheJob() {
        val infos = listOf(
            WorkInfo(UUID.randomUUID(), WorkInfo.State.RUNNING, emptySet(), progress = workDataOf(DOWNLOAD_ID to "a", DOWNLOAD_PROGRESS to 0.5f)),
            WorkInfo(UUID.randomUUID(), WorkInfo.State.ENQUEUED, emptySet()),
        )
        val failed = Download("b", DownloadState.FAILED, 0, "Connection dropped")
        val info = downloadInfo(infos, true, DownloadBatch(setOf("a", "c"), setOf("a")), listOf(failed))
        assertEquals(mapOf("a" to 0.5f), info.progress)
        assertEquals(mapOf("b" to "Connection dropped"), info.reasons)
        assertEquals(0.75f, info.fraction, 0.001f)
        assertEquals("Downloading 2 of 2", info.label)
        assertEquals("Waiting for a connection · 1 of 2 done", info.copy(online = false).label)
        assertNull(DownloadInfo().label)
    }

    @Test
    fun namesTheFailureReason() {
        val blocked = downloadFailure(IOException(SignInConfirmNotBotException("bot")))
        assertEquals("YouTube bot check", blocked.message)
        assertEquals(false, blocked.retry)
        assertEquals(false, downloadFailure(IOException(ContentNotAvailableException("gone"))).retry)
        assertEquals("Not available on YouTube", downloadFailure(ContentNotAvailableException("gone")).message)
        assertEquals("Connection dropped", downloadFailure(IOException("reset")).message)
        assertEquals("Download failed", downloadFailure(IllegalStateException()).message)
    }

    @Test
    fun reportsProgressAfterEachChunk() = runBlocking<Unit> {
        val target = File.createTempFile("track", ".m4a").also { it.delete() }
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val start = chain.request().header("Range")!!.removePrefix("bytes=").substringBefore('-').toInt()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(206).message("Partial Content")
                .header("Content-Range", "bytes $start-${start + 3}/8").body(ByteArray(4).toResponseBody()).build()
        }.build()
        val seen = mutableListOf<Float>()
        fetchInChunks(client, "https://example.googlevideo.com/videoplayback", target) { seen += it }
        assertEquals(listOf(0.5f, 1f), seen)
        target.delete()
    }

    @Test
    fun tooLargeFileHasItsOwnReason() = runBlocking<Unit> {
        val target = File.createTempFile("track", ".m4a").also { it.delete() }
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(ByteArray(64).toResponseBody()).build()
        }.build()
        val error = runCatching { fetchInChunks(client, "https://example.googlevideo.com/videoplayback", target, maxBytes = 8) }.exceptionOrNull()!!
        assertEquals("File too large", downloadFailure(error).message)
        File(target.path + ".part").delete()
    }
}
