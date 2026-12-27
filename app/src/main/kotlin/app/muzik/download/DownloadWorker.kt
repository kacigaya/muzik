package app.muzik.download

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.muzik.MuzikApp
import app.muzik.data.model.DownloadState
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.remote.youtube.YouTube
import app.muzik.download.fetch.alternateFile
import app.muzik.download.fetch.downloadFailure
import app.muzik.download.fetch.fetchInChunks
import app.muzik.download.fetch.partialFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File

const val DOWNLOAD_ID = "id"
const val DOWNLOAD_PROGRESS = "progress"

class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as MuzikApp
        val id = inputData.getString("id")?.takeIf { VIDEO_ID.matches(it) } ?: return Result.failure()
        val track = app.dao.track(id) ?: return Result.failure()
        var target = app.downloadFile(id)
        if (!target.exists()) {
            try {
                withContext(Dispatchers.IO) {
                    val source = YouTube.audio(track, m4aOnly = true)
                    if (source.videoId != id) target = alternateFile(target)
                    fetchInChunks(app.http, source.url, target) { setProgress(workDataOf(DOWNLOAD_ID to id, DOWNLOAD_PROGRESS to it)) }
                }
            } catch (cause: CancellationException) {
                discardIfRemoved(app, id, target)
                throw cause
            } catch (cause: Exception) {
                val failure = downloadFailure(cause)
                if (failure.retry && runAttemptCount < 2) return Result.retry()
                partialFile(target).delete()
                app.dao.setDownloadState(id, DownloadState.FAILED, failure.message)
                return Result.failure()
            }
        }
        if (discardIfRemoved(app, id, target)) return Result.success()
        app.lyrics.save(track)
        app.dao.setDownloadState(id, DownloadState.DONE)
        return Result.success()
    }

    private suspend fun discardIfRemoved(app: MuzikApp, id: String, target: File): Boolean = withContext(NonCancellable) {
        val removed = app.dao.download(id) == null
        if (removed) {
            partialFile(target).delete()
            target.delete()
        }
        removed
    }
}
