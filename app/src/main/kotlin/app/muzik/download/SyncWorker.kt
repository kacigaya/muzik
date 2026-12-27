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
import app.muzik.MuzikApp
import app.muzik.R
import app.muzik.data.model.CollectionKind
import app.muzik.data.model.DownloadState
import app.muzik.data.model.toArtist
import app.muzik.data.remote.youtube.YouTube
import app.muzik.data.remote.youtube.newReleases
import kotlinx.coroutines.CancellationException
import java.time.Year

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
