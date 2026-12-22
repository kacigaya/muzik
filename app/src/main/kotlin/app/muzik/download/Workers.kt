package app.muzik.download

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.muzik.MuzikApp
import app.muzik.R
import app.muzik.data.CollectionKind
import app.muzik.data.DownloadState
import app.muzik.data.VIDEO_ID
import app.muzik.data.YouTube
import app.muzik.data.newReleases
import app.muzik.data.toArtist
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Year

private const val CHUNK_BYTES = 4L * 1024 * 1024
const val FOLLOW_STATUS = "follow_status"
private const val STALE_CHECK_MS = 10 * 60_000L

data class FollowStatus(val checkedAt: Long = 0, val added: Int = 0, val checking: Boolean = false)

fun followStatus(values: Map<String, *>, now: Long): Map<String, FollowStatus> {
    val result = mutableMapOf<String, FollowStatus>()
    for ((key, value) in values) {
        val id = key.substringAfter('-')
        val status = result[id] ?: FollowStatus()
        result[id] = when {
            value !is Number -> status
            key.startsWith("checked-") -> status.copy(checkedAt = value.toLong())
            key.startsWith("added-") -> status.copy(added = value.toInt())
            key.startsWith("checking-") -> status.copy(checking = now - value.toLong() in 0 until STALE_CHECK_MS)
            else -> status
        }
    }
    return result
}

fun forgetFollowStatus(context: Context, id: String) {
    context.getSharedPreferences(FOLLOW_STATUS, Context.MODE_PRIVATE).edit {
        remove("checked-$id")
        remove("added-$id")
        remove("checking-$id")
        remove("releases-$id")
    }
}
private const val MAX_BYTES = 300L * 1024 * 1024
const val DOWNLOAD_ID = "id"
const val DOWNLOAD_PROGRESS = "progress"

private class FileTooLargeException : IOException("The file is too large.")

internal enum class DownloadFailure(val message: String, val retry: Boolean = false) {
    BLOCKED("YouTube bot check"),
    UNAVAILABLE("Not available on YouTube"),
    TOO_LARGE("File too large"),
    CONNECTION("Connection dropped", retry = true),
    OTHER("Download failed", retry = true),
}

internal fun downloadFailure(cause: Throwable): DownloadFailure {
    val causes = generateSequence(cause) { it.cause }.toList()
    return when {
        causes.any { it is SignInConfirmNotBotException || it is ReCaptchaException } -> DownloadFailure.BLOCKED
        causes.any { it is ContentNotAvailableException } -> DownloadFailure.UNAVAILABLE
        causes.any { it is FileTooLargeException } -> DownloadFailure.TOO_LARGE
        causes.any { it is IOException } -> DownloadFailure.CONNECTION
        else -> DownloadFailure.OTHER
    }
}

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

internal const val ALTERNATE_SUFFIX = ".alternate.m4a"

internal fun alternateFile(target: File) = File(target.parentFile, target.nameWithoutExtension + ALTERNATE_SUFFIX)

fun partialFile(target: File) = File(target.parentFile, target.name.replace(ALTERNATE_SUFFIX, ".m4a") + ".part")

// Small ranges keep googlevideo from throttling one long response.
suspend fun fetchInChunks(client: OkHttpClient, url: String, target: File, maxBytes: Long = MAX_BYTES, onProgress: suspend (Float) -> Unit = {}) {
    val partial = partialFile(target)
    partial.delete()
    var position = 0L
    var total = -1L
    partial.outputStream().use { output ->
        while (total < 0 || position < total) {
            currentCoroutineContext().ensureActive()
            val request = Request.Builder().url(url)
                .header("User-Agent", YouTube.mediaUserAgent)
                .header("Range", "bytes=$position-${position + CHUNK_BYTES - 1}")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code != 206 && !(response.code == 200 && position == 0L)) throw IOException("Media request failed (${response.code}).")
                val written = response.body.byteStream().copyTo(output, maxBytes - position + 1)
                if (written == 0L) throw IOException("Empty media response.")
                position += written
                total = if (response.code == 200) position else contentRangeTotal(response.header("Content-Range")) ?: throw IOException("Missing Content-Range.")
                if (total > maxBytes || position > maxBytes) throw FileTooLargeException()
                if (position > total) throw IOException("Invalid media length.")
            }
            onProgress(position.toFloat() / total)
        }
    }
    if (!partial.renameTo(target)) throw IOException("Could not save the file.")
}

private fun InputStream.copyTo(output: OutputStream, limit: Long): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var copied = 0L
    while (copied < limit) {
        val read = read(buffer, 0, minOf(buffer.size.toLong(), limit - copied).toInt())
        if (read < 0) break
        output.write(buffer, 0, read)
        copied += read
    }
    return copied
}

fun contentRangeTotal(header: String?): Long? = header?.substringAfterLast('/', "")?.toLongOrNull()

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as MuzikApp
        val only = inputData.getString("id")
        val follows = app.dao.followList().filter { only == null || it.id == only }
        val status = app.getSharedPreferences(FOLLOW_STATUS, Context.MODE_PRIVATE)
        var failures = 0
        for (collection in follows) {
            status.edit { putLong("checking-${collection.id}", System.currentTimeMillis()) }
            try {
                val releases = if (collection.kind == CollectionKind.ARTIST) YouTube.releases(collection.toArtist()) else null
                val seen = status.getStringSet("releases-${collection.id}", null)
                val tracks = if (releases == null) {
                    YouTube.tracks(collection)
                } else {
                    newReleases(releases, seen, Year.now().value).flatMap { YouTube.tracks(it) }.distinctBy { it.id }
                }
                if (releases == null && !app.dao.saveFollowTracks(collection.id, tracks)) continue
                val known = tracks.mapNotNull { app.dao.download(it.id) }.filter { it.state != DownloadState.FAILED }.map { it.trackId }.toSet()
                val added = tracks.filter { it.id !in known }
                app.queueDownloads(added, collection.id)
                if (!app.dao.isFollowed(collection.id)) continue
                status.edit {
                    putLong("checked-${collection.id}", System.currentTimeMillis())
                    putInt("added-${collection.id}", if (only == null) added.size else 0)
                    if (!releases.isNullOrEmpty()) putStringSet("releases-${collection.id}", seen.orEmpty() + releases.map { it.id })
                }
                if (!app.dao.isFollowed(collection.id)) {
                    forgetFollowStatus(app, collection.id)
                    continue
                }
                if (only == null && added.isNotEmpty()) notify(collection.title, added.size)
            } catch (cause: CancellationException) {
                throw cause
            } catch (_: Exception) {
                failures += 1
            } finally {
                status.edit { remove("checking-${collection.id}") }
            }
        }
        return if (follows.isNotEmpty() && failures == follows.size && runAttemptCount < 2) Result.retry() else Result.success()
    }

    private fun notify(title: String, count: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val text = if (count == 1) "1 new track is downloading." else "$count new tracks are downloading."
        val notification = NotificationCompat.Builder(applicationContext, MuzikApp.RELEASES_CHANNEL)
            .setSmallIcon(R.drawable.ic_music_note)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(title.hashCode(), notification)
    }
}
