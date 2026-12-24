package app.muzik.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.ContentMetadataMutations
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import app.muzik.MainActivity
import app.muzik.MuzikApp
import app.muzik.R
import app.muzik.data.AudioSource
import app.muzik.data.LEARN_FROM_SKIPS
import app.muzik.data.PlaySource
import app.muzik.data.RECOMMENDATION_PREFS
import app.muzik.data.Track
import app.muzik.data.VIDEO_ID
import app.muzik.data.YouTube
import app.muzik.data.mediaArtworkUrl
import app.muzik.data.sessionSkips
import app.muzik.data.squareArtwork
import app.muzik.download.ALTERNATE_SUFFIX
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

private const val SCHEME = "muzik"
private const val SOURCE_KEY = "source"

fun Track.toMediaItem(source: PlaySource? = null): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri("$SCHEME://track/$id")
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(mediaArtworkUrl(thumbnail, 544)?.toUri())
            .setDurationMs(if (durationSeconds > 0) durationSeconds * 1000 else null)
            .setExtras(source?.let { Bundle().apply { putString(SOURCE_KEY, it.name) } })
            .build(),
    )
    .build()

val MediaItem.source: PlaySource?
    get() = mediaMetadata.extras?.getString(SOURCE_KEY)?.let { name -> PlaySource.entries.firstOrNull { it.name == name } }

fun MediaItem.toTrack(): Track = Track(
    id = mediaId,
    title = mediaMetadata.title?.toString().orEmpty(),
    artist = mediaMetadata.artist?.toString().orEmpty(),
    album = mediaMetadata.albumTitle?.toString(),
    thumbnail = mediaMetadata.artworkUri?.toString(),
    durationSeconds = (mediaMetadata.durationMs ?: 0) / 1000,
)

@OptIn(UnstableApi::class)
internal class SquareArtworkLoader(private val loader: BitmapLoader) : BitmapLoader by loader {
    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        Futures.transform(loader.loadBitmap(uri), { squareArtwork(it, uri.toString()) }, MoreExecutors.directExecutor())

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? =
        metadata.artworkData?.let(::decodeBitmap) ?: metadata.artworkUri?.let(::loadBitmap)
}

@OptIn(UnstableApi::class)
internal class CoilBitmapLoader(private val context: Context, private val scope: CoroutineScope, decoder: BitmapLoader) : BitmapLoader by decoder {
    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = scope.future {
        val request = ImageRequest.Builder(context).data(uri.toString()).allowHardware(false).memoryCachePolicy(CachePolicy.DISABLED).build()
        when (val result = SingletonImageLoader.get(context).execute(request)) {
            is SuccessResult -> result.image.toBitmap()
            is ErrorResult -> throw IOException("Could not load artwork.", result.throwable)
        }
    }
}

internal class PlayHistory {
    private var recorded: String? = null

    fun played(track: Track?, playing: Boolean, transitioned: Boolean): Track? {
        if (transitioned) recorded = null
        if (!playing || track == null || track.id == recorded || !VIDEO_ID.matches(track.id)) return null
        recorded = track.id
        return track
    }
}

private const val SKIP_MS = 30_000L

internal class ListenTime {
    private var elapsed = 0L
    private var runningSince: Long? = null

    fun update(playing: Boolean, now: Long) {
        elapsed = playedAt(now)
        runningSince = now.takeIf { playing }
    }

    fun playedAt(now: Long) = elapsed + (runningSince?.let { (now - it).coerceAtLeast(0) } ?: 0)
}

internal class SkipTracker {
    private var id: String? = null
    private var time = ListenTime()

    fun update(id: String?, playing: Boolean, now: Long) {
        if (id != this.id) {
            this.id = id
            time = ListenTime()
        }
        time.update(playing, now)
    }

    fun transition(byUser: Boolean, now: Long): String? {
        val skipped = id.takeIf { byUser && it != null && VIDEO_ID.matches(it) && time.playedAt(now) in 1 until SKIP_MS }
        id = null
        time = ListenTime()
        return skipped
    }
}

sealed interface Sleep {
    data object Off : Sleep
    data class At(val elapsedMs: Long) : Sleep
    data object EndOfTrack : Sleep
}

suspend fun runSleepTimer(sleep: MutableStateFlow<Sleep>, now: () -> Long, pauseAtEnd: (Boolean) -> Unit, pause: () -> Unit) {
    sleep.collectLatest { value ->
        pauseAtEnd(value == Sleep.EndOfTrack)
        if (value is Sleep.At) {
            delay(value.elapsedMs - now())
            pause()
            sleep.value = Sleep.Off
        }
    }
}

private class AudioLookupException(cause: Throwable) : IOException("Could not resolve audio.", cause)

private const val AUDIO_CACHE_BYTES = 256L * 1024 * 1024
private const val ITAG_KEY = "muzik-itag"
private const val VIDEO_KEY = "muzik-video"

@OptIn(UnstableApi::class)
fun openAudioCache(context: Context): Cache =
    SimpleCache(File(context.cacheDir, "audio"), LeastRecentlyUsedCacheEvictor(AUDIO_CACHE_BYTES), StandaloneDatabaseProvider(context))

/** Resolves on the device, so YouTube sees the listener's own IP address. */
@OptIn(UnstableApi::class)
class AudioResolver(
    private val downloadFile: (String) -> File,
    openCache: () -> Cache,
    private val lookup: (String, Track?) -> AudioSource = { id, track ->
        if (track == null) YouTube.audio(id, m4aOnly = false) else YouTube.audio(track, m4aOnly = false)
    },
) {
    val cache by lazy(openCache)
    private val sources = ConcurrentHashMap<String, AudioSource>()
    private val pending = ConcurrentHashMap<String, Any>()
    private val tracks = ConcurrentHashMap<String, Track>()

    private val alternatives = ConcurrentHashMap.newKeySet<String>()

    internal fun isAlternative(id: String) = id in alternatives

    /** The service reports its queue, so the lookup can search for premium-only tracks by title. */
    fun remember(tracks: List<Track>) {
        val ids = tracks.map { it.id }.toHashSet()
        this.tracks.keys.retainAll(ids)
        alternatives.retainAll(ids)
        for (track in tracks) this.tracks[track.id] = track
    }

    fun resolve(spec: DataSpec): DataSpec {
        if (spec.uri.scheme != SCHEME) return spec
        val id = idOf(spec)
        val file = downloadFile(id)
        if (file.exists()) {
            if (file.name.endsWith(ALTERNATE_SUFFIX)) alternatives.add(id) else alternatives.remove(id)
            return spec.withUri(Uri.fromFile(file))
        }
        if (!cached(id, spec.position, spec.length)) {
            val source = source(id)
            if (cachedItag(id) != source.itag.toLong() || cachedVideo(id) != source.videoId) {
                cache.removeResource(id)
                cache.applyContentMetadataMutations(
                    id,
                    ContentMetadataMutations().set(ITAG_KEY, source.itag.toLong()).set(VIDEO_KEY, source.videoId),
                )
            }
        }
        val video = cachedVideo(id).orEmpty()
        if (video != id && VIDEO_ID.matches(video)) alternatives.add(id) else alternatives.remove(id)
        return spec.buildUpon().setKey(id).build()
    }

    fun resolveStream(spec: DataSpec): DataSpec {
        if (spec.uri.scheme != SCHEME) return spec
        val id = idOf(spec)
        val source = source(id)
        if (cachedItag(id) != source.itag.toLong() || cachedVideo(id) != source.videoId) {
            throw IOException("Cached audio is from another upload.")
        }
        return spec.withUri(source.url.toUri())
    }

    fun prefetch(id: String) {
        try {
            if (VIDEO_ID.matches(id) && !downloadFile(id).exists() && !cached(id, 0, C.LENGTH_UNSET.toLong())) source(id)
        } catch (_: Exception) {
        }
    }

    fun forget() = sources.clear()

    private fun fresh(id: String) = sources[id]?.takeIf { it.expiresAt > System.currentTimeMillis() }

    private fun source(id: String): AudioSource {
        fresh(id)?.let { return it }
        val lock = pending.computeIfAbsent(id) { Any() }
        try {
            synchronized(lock) {
                fresh(id)?.let { return it }
                val source = try {
                    lookup(id, tracks[id])
                } catch (cause: Exception) {
                    throw AudioLookupException(cause)
                }
                sources[id] = source
                return source
            }
        } finally {
            pending.remove(id, lock)
        }
    }

    private fun idOf(spec: DataSpec) = spec.uri.lastPathSegment?.takeIf { VIDEO_ID.matches(it) } ?: throw IllegalArgumentException("Invalid track.")

    private fun cachedItag(id: String) = cache.getContentMetadata(id).get(ITAG_KEY, C.INDEX_UNSET.toLong())

    private fun cachedVideo(id: String) = cache.getContentMetadata(id).get(VIDEO_KEY, "")

    private fun cached(id: String, position: Long, length: Long): Boolean {
        val total = ContentMetadata.getContentLength(cache.getContentMetadata(id))
        if (total == C.LENGTH_UNSET.toLong()) return false
        val size = if (length == C.LENGTH_UNSET.toLong()) total - position else length
        return size > 0 && cache.isCached(id, position, size)
    }
}

private const val IDLE_STOP_MS = 15 * 60_000L

@OptIn(UnstableApi::class)
class PlaybackService : MediaLibraryService() {
    private var session: MediaLibrarySession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val queue = MutableStateFlow<List<Track>?>(null)
    private val saving = MutableStateFlow<Pair<List<Track>, List<PlaySource?>>?>(null)
    private val saved by lazy { getSharedPreferences("playback", MODE_PRIVATE) }
    private val recommendations by lazy { getSharedPreferences(RECOMMENDATION_PREFS, MODE_PRIVATE) }
    private val history = PlayHistory()
    private val skips = SkipTracker()
    private var watch: Job? = null
    private var ongoing: Boolean? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as MuzikApp
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(YouTube.mediaUserAgent)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
        val cached by lazy {
            CacheDataSource.Factory()
                .setCache(app.resolver.cache)
                .setUpstreamDataSourceFactory(ResolvingDataSource.Factory(http, app.resolver::resolveStream))
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        }
        val upstream = DefaultDataSource.Factory(this) { cached.createDataSource() }
        val mediaSources = ProgressiveMediaSource.Factory(ResolvingDataSource.Factory(upstream, app.resolver::resolve), musicExtractors())
            .setLoadErrorHandlingPolicy(object : DefaultLoadErrorHandlingPolicy() {
                override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                    if (loadErrorInfo.exception is AudioLookupException) return C.TIME_UNSET
                    return super.getRetryDelayMsFor(loadErrorInfo)
                }
            })
        val player = ExoPlayer.Builder(this, MusicRenderers(this, app.resolver::isAlternative), mediaSources)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMsForStreaming(60_000, 300_000, 1_000, 2_000)
                    .build(),
            )
            .build()
        val status = app.playback
        val recovery = Recovery()
        var waitingForRadio = false
        val started = MutableStateFlow(false)
        var preparedQueue: List<Track>? = null
        var autoplayWait: Job? = null
        var earlyAppended: MediaItem? = null
        var candidates = emptyList<Track>()

        suspend fun ranked(tracks: List<Track>) = radioTracks(
            tracks,
            candidates,
            app.dao.hiddenList(),
            if (recommendations.getBoolean(LEARN_FROM_SKIPS, true)) app.dao.sessionSkips(System.currentTimeMillis()) else emptySet(),
        ).take(10)

        fun continueQueue() {
            autoplayWait?.cancel()
            autoplayWait = null
            val ended = player.playbackState == Player.STATE_ENDED
            if (ended && !waitingForRadio || !status.autoplay.value || !app.online.value || preparedQueue != queue.value) return
            val more = status.suggestions.value
            if (more == null) {
                if (ended) status.notices.tryEmit("Couldn’t load more songs.")
                return
            }
            waitingForRadio = false
            if (more.isEmpty() || !player.playWhenReady || player.repeatMode != Player.REPEAT_MODE_OFF || app.sleep.value == Sleep.EndOfTrack) return
            when (val step = autoplayStep(ended, !player.hasNextMediaItem() && earlyAppended !== player.currentMediaItem, player.duration, player.currentPosition, player.playbackParameters.speed)) {
                AutoplayStep.None -> Unit
                is AutoplayStep.Wait -> autoplayWait = scope.launch {
                    delay(step.delayMs)
                    continueQueue()
                }
                AutoplayStep.Early, AutoplayStep.AfterEnd -> {
                    val start = player.mediaItemCount
                    if (step == AutoplayStep.Early) earlyAppended = player.currentMediaItem
                    preparedQueue = null
                    status.suggestions.value = null
                    player.addMediaItems(more.map { it.toMediaItem(PlaySource.RADIO) })
                    if (step == AutoplayStep.AfterEnd) {
                        player.seekToDefaultPosition(start)
                        player.prepare()
                    }
                }
            }
        }

        scope.launch {
            var previous: Track? = null
            combine(queue, status.autoplay, app.online, started) { tracks, enabled, online, active ->
                tracks?.takeIf { active && enabled && online && it.isNotEmpty() }
            }.collectLatest { tracks ->
                preparedQueue = null
                status.suggestions.value = null
                if (tracks == null) {
                    if (!status.autoplay.value || queue.value.isNullOrEmpty()) waitingForRadio = false
                    return@collectLatest
                }
                val more = try {
                    if (previous != tracks.last()) {
                        candidates = YouTube.radio(tracks.last())
                        previous = tracks.last()
                    }
                    ranked(tracks)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                preparedQueue = tracks
                status.suggestions.value = more
                continueQueue()
            }
        }
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                app.resolver.forget()
                val failure = playbackFailure(error)
                val index = player.currentMediaItemIndex
                if (!player.playWhenReady || !recovery.retry(failure)) {
                    status.failure.value = failure
                    recovery.reset()
                    return
                }
                status.failure.value = PlaybackFailure.RETRYING
                scope.launch {
                    delay(350)
                    if (player.playerError !== error || !player.playWhenReady || player.currentMediaItemIndex != index) return@launch
                    player.prepare()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState != Player.STATE_ENDED) waitingForRadio = false
                if (playbackState == Player.STATE_READY) {
                    recovery.reset()
                    started.value = true
                }
                if (playbackState != Player.STATE_IDLE) status.failure.value = null
                if (playbackState == Player.STATE_ENDED && player.playWhenReady && status.autoplay.value) {
                    waitingForRadio = true
                    continueQueue()
                }
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                val window = Timeline.Window()
                val items = (0 until timeline.windowCount).map { timeline.getWindow(it, window).mediaItem }
                val tracks = items.map { it.toTrack() }
                saving.value = tracks to items.map { it.source }
                if (tracks != queue.value) waitingForRadio = false
                queue.value = tracks
                app.resolver.remember(tracks)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) {
                    waitingForRadio = false
                    if (status.failure.value == PlaybackFailure.RETRYING) {
                        status.failure.value = player.playerError?.let(::playbackFailure)
                        recovery.reset()
                    }
                }
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM && app.sleep.value == Sleep.EndOfTrack) {
                    app.sleep.value = Sleep.Off
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                earlyAppended = null
                recovery.reset()
                status.failure.value = null
                val skipped = skips.transition(reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK, SystemClock.elapsedRealtime())
                if (skipped != null && recommendations.getBoolean(LEARN_FROM_SKIPS, true)) scope.launch {
                    app.dao.markSkipped(skipped)
                    val tracks = preparedQueue
                    if (tracks == null || status.suggestions.value == null) return@launch
                    val more = ranked(tracks)
                    if (preparedQueue === tracks && status.suggestions.value != null) status.suggestions.value = more
                }
            }

            override fun onEvents(player: Player, events: Player.Events) {
                app.controls.update(player)
                if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                    skips.update(player.currentMediaItem?.mediaId, player.isPlaying, SystemClock.elapsedRealtime())
                    val source = player.currentMediaItem?.source
                    val track = history.played(
                        player.currentMediaItem?.toTrack(),
                        player.isPlaying,
                        events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION),
                    )
                    if (track != null) scope.launch { app.dao.recordPlay(track, source = source) }
                }
                if (player.isPlaying && events.containsAny(
                        Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_TIMELINE_CHANGED,
                    )
                ) {
                    val next = player.nextMediaItemIndex.takeIf { it != C.INDEX_UNSET }?.let { player.getMediaItemAt(it).mediaId }
                    if (next != null) scope.launch(Dispatchers.IO) { app.resolver.prefetch(next) }
                }
                if (events.containsAny(
                        Player.EVENT_TIMELINE_CHANGED,
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_POSITION_DISCONTINUITY,
                        Player.EVENT_IS_PLAYING_CHANGED,
                    )
                ) savePosition(player)
                if (player.playbackState != Player.STATE_ENDED && events.containsAny(
                        Player.EVENT_TIMELINE_CHANGED,
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_POSITION_DISCONTINUITY,
                        Player.EVENT_PLAY_WHEN_READY_CHANGED,
                        Player.EVENT_PLAYBACK_STATE_CHANGED,
                        Player.EVENT_PLAYBACK_PARAMETERS_CHANGED,
                        Player.EVENT_REPEAT_MODE_CHANGED,
                    )
                ) continueQueue()
                watchPlayback(player)
            }
        })
        scope.launch {
            restoreQueue(player, app)
            saving.filterNotNull().collect { (tracks, sources) -> app.dao.saveQueue(tracks, sources) }
        }
        scope.launch {
            runSleepTimer(app.sleep, SystemClock::elapsedRealtime, { player.pauseAtEndOfMediaItems = it }, player::pause)
        }
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        setMediaNotificationProvider(DefaultMediaNotificationProvider.Builder(this).build().apply { setSmallIcon(R.drawable.ic_logo) })
        session = MediaLibrarySession.Builder(this, player, LibraryCallback(app, scope) { savedItems(app) })
            .setSessionActivity(open)
            .setBitmapLoader(CacheBitmapLoader(SquareArtworkLoader(CoilBitmapLoader(this, scope, DataSourceBitmapLoader(this)))))
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    private suspend fun restoreQueue(player: Player, app: MuzikApp) {
        val items = savedItems(app)
        if (items.mediaItems.isEmpty() || player.mediaItemCount > 0) return
        player.setMediaItems(items.mediaItems, items.startIndex, items.startPositionMs)
    }

    private suspend fun savedItems(app: MuzikApp): MediaSession.MediaItemsWithStartPosition {
        val queued = app.dao.queue().filter { VIDEO_ID.matches(it.track.id) }
        val index = if (queued.isEmpty()) C.INDEX_UNSET else saved.getInt("index", 0).coerceIn(queued.indices)
        return MediaSession.MediaItemsWithStartPosition(
            queued.map { it.track.toMediaItem(it.source) },
            index,
            saved.getLong("position", 0).coerceAtLeast(0),
        )
    }

    private fun watchPlayback(player: Player) {
        val now = player.playWhenReady && player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED
        if (now == ongoing) return
        ongoing = now
        watch?.cancel()
        watch = scope.launch {
            if (now) {
                while (true) {
                    delay(15_000)
                    if (player.isPlaying) savePosition(player)
                }
            } else {
                delay(IDLE_STOP_MS)
                stopSelf()
            }
        }
    }

    private fun savePosition(player: Player) {
        saved.edit().putInt("index", player.currentMediaItemIndex).putLong("position", player.currentPosition.coerceAtLeast(0)).apply()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.player?.let(::savePosition)
        val app = application as MuzikApp
        (application as MuzikApp).playback.run {
            failure.value = null
            suggestions.value = null
        }
        scope.cancel()
        app.sleep.value = Sleep.Off
        session?.run {
            player.release()
            release()
        }
        session = null
        app.controls.stopped()
        super.onDestroy()
    }
}
