package app.muzik

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.annotation.VisibleForTesting
import androidx.room.Room
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import app.muzik.controls.PlaybackControls
import app.muzik.data.database.MuzikDatabase
import app.muzik.data.model.Download
import app.muzik.data.model.DownloadState
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.remote.LyricsRepository
import app.muzik.data.remote.youtube.YouTube
import app.muzik.download.DownloadWorker
import app.muzik.download.SyncWorker
import app.muzik.download.fetch.alternateFile
import app.muzik.download.fetch.partialFile
import app.muzik.playback.audio.AudioResolver
import app.muzik.playback.audio.openAudioCache
import app.muzik.playback.session.PlaybackStatus
import app.muzik.playback.session.Sleep
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

class MuzikApp : Application(), Configuration.Provider, SingletonImageLoader.Factory {
    override val workManagerConfiguration: Configuration get() = Configuration.Builder().build()

    override fun newImageLoader(context: PlatformContext) = ImageLoader.Builder(context)
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.1).build() }
        .build()

    lateinit var database: MuzikDatabase
        private set
    lateinit var http: OkHttpClient
        private set
    lateinit var lyrics: LyricsRepository
        private set
    lateinit var resolver: AudioResolver
        private set
    internal val playback by lazy { PlaybackStatus(getSharedPreferences("playback", MODE_PRIVATE)) }
    val sleep = MutableStateFlow<Sleep>(Sleep.Off)
    private val network = MutableStateFlow(true)
    val online: StateFlow<Boolean> = network.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val dao get() = database.music()
    internal val controls by lazy { PlaybackControls(this) }
    val downloadsDir: File get() = File(filesDir, "downloads").apply { mkdirs() }

    override fun onCreate() {
        super.onCreate()
        http = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followSslRedirects(false)
            .build()
        YouTube.init(http)
        watchNetwork()
        database = Room.databaseBuilder(this, MuzikDatabase::class.java, "muzik.db").build()
        lyrics = LyricsRepository(http, "Muzik/${BuildConfig.VERSION_NAME} ( https://github.com/kacigaya/muzik )", downloadsDir)
        resolver = AudioResolver(::downloadFile, { openAudioCache(this) }) { id, track ->
            val known = track ?: runBlocking { dao.track(id) }
            if (known == null) YouTube.audio(id, m4aOnly = false) else YouTube.audio(known, m4aOnly = false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(RELEASES_CHANNEL, "New tracks", NotificationManager.IMPORTANCE_DEFAULT),
        )
        WorkManager.getInstance(this).cancelUniqueWork("listenbrainz")
        deleteSharedPreferences("listenbrainz")
        deleteSharedPreferences("updates")
        scope.launch { File(cacheDir, "updates").deleteRecursively() }
        scope.launch {
            dao.hasFollows().distinctUntilChanged().collect { any ->
                val work = WorkManager.getInstance(this@MuzikApp)
                if (any) {
                    work.enqueueUniquePeriodicWork(
                        "follows",
                        ExistingPeriodicWorkPolicy.UPDATE,
                        PeriodicWorkRequestBuilder<SyncWorker>(12, TimeUnit.HOURS).setConstraints(sync).build(),
                    )
                } else {
                    work.cancelUniqueWork("follows")
                }
            }
        }
    }

    private fun watchNetwork() {
        val manager = getSystemService(ConnectivityManager::class.java) ?: return
        network.value = manager.activeNetwork != null
        manager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                this@MuzikApp.network.value = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }

            override fun onLost(network: Network) {
                this@MuzikApp.network.value = false
            }
        })
    }

    @VisibleForTesting
    internal fun setOnline(online: Boolean) {
        network.value = online
    }

    fun downloadFile(id: String): File {
        require(VIDEO_ID.matches(id)) { "Invalid video ID." }
        val file = File(downloadsDir, "$id.m4a")
        return alternateFile(file).takeIf { it.isFile } ?: file
    }

    suspend fun queueDownloads(tracks: List<Track>, followId: String? = null) {
        dao.upsertTracks(tracks)
        val existing = tracks.mapNotNull { dao.download(it.id) }.filter { it.state != DownloadState.FAILED }.map { it.trackId }.toSet()
        val work = WorkManager.getInstance(this)
        for (track in tracks.filter { it.id !in existing }) {
            if (followId != null && !dao.isFollowed(followId)) return
            dao.setDownload(Download(track.id, DownloadState.QUEUED, System.currentTimeMillis()))
            work.enqueueUniqueWork(
                "download-${track.id}",
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<DownloadWorker>().setConstraints(connected).setInputData(workDataOf("id" to track.id)).build(),
            )
        }
    }

    suspend fun removeDownload(id: String) {
        WorkManager.getInstance(this).cancelUniqueWork("download-$id")
        dao.removeDownload(id)
        downloadFile(id).delete()
        partialFile(downloadFile(id)).delete()
        lyrics.cached(id).delete()
    }

    suspend fun follow(collection: MusicCollection) {
        dao.follow(collection)
        WorkManager.getInstance(this).enqueueUniqueWork(
            "follow-${collection.id}",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(connected).setInputData(workDataOf("id" to collection.id)).build(),
        )
    }

    companion object {
        const val RELEASES_CHANNEL = "releases"
        private val connected = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        private val sync = Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build()
    }
}
