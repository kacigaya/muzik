package app.muzik.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.metadata.MetadataOutput
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.exoplayer.video.VideoRendererEventListener
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.extractor.mp4.Mp4Extractor
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import app.muzik.MainActivity
import app.muzik.MuzikApp
import app.muzik.R
import app.muzik.data.discovery.LEARN_FROM_SKIPS
import app.muzik.data.discovery.RECOMMENDATION_PREFS
import app.muzik.data.discovery.sessionSkips
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.remote.youtube.YouTube
import app.muzik.playback.audio.AudioLookupException
import app.muzik.playback.audio.LeadingSilenceSink
import app.muzik.playback.library.CoilBitmapLoader
import app.muzik.playback.library.LibraryCallback
import app.muzik.playback.library.SquareArtworkLoader
import app.muzik.playback.queue.AutoplayStep
import app.muzik.playback.queue.autoplayStep
import app.muzik.playback.queue.radioTracks
import app.muzik.playback.queue.source
import app.muzik.playback.queue.toMediaItem
import app.muzik.playback.queue.toTrack
import app.muzik.playback.session.PlayHistory
import app.muzik.playback.session.PlaybackFailure
import app.muzik.playback.session.Recovery
import app.muzik.playback.session.SkipTracker
import app.muzik.playback.session.Sleep
import app.muzik.playback.session.playbackFailure
import app.muzik.playback.session.runSleepTimer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
internal class MusicRenderers(private val context: Context, private val isAlternative: (String) -> Boolean) : RenderersFactory {
    override fun createRenderers(
        eventHandler: Handler,
        videoRendererEventListener: VideoRendererEventListener,
        audioRendererEventListener: AudioRendererEventListener,
        textRendererOutput: TextOutput,
        metadataRendererOutput: MetadataOutput,
    ): Array<Renderer> = arrayOf(
        MediaCodecAudioRenderer(
            context,
            MediaCodecSelector.DEFAULT,
            eventHandler,
            audioRendererEventListener,
            LeadingSilenceSink(DefaultAudioSink.Builder(context).build(), isAlternative),
        ),
    )
}

@OptIn(UnstableApi::class)
internal fun musicExtractors() = ExtractorsFactory {
    arrayOf<Extractor>(
        Mp4Extractor(SubtitleParser.Factory.UNSUPPORTED),
        FragmentedMp4Extractor(SubtitleParser.Factory.UNSUPPORTED),
        MatroskaExtractor(SubtitleParser.Factory.UNSUPPORTED),
    )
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
