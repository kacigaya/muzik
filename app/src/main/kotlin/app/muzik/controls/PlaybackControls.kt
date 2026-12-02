package app.muzik.controls

import androidx.core.graphics.scale
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.OptIn
import androidx.glance.appwidget.updateAll
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.muzik.MuzikApp
import app.muzik.data.Track
import app.muzik.data.VIDEO_ID
import app.muzik.data.artworkCrop
import app.muzik.data.centerSquare
import app.muzik.data.cropLetterbox
import app.muzik.data.isVideoFrame
import app.muzik.data.trimBands
import app.muzik.data.trustedArtworkUrl
import app.muzik.playback.PlaybackService
import app.muzik.playback.toTrack
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json

internal data class ControlState(
    val track: Track? = null,
    val playing: Boolean = false,
    val previous: Boolean = false,
    val next: Boolean = false,
)

internal class PlaybackControls(private val context: MuzikApp) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val preferences = context.getSharedPreferences("playback_controls", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(ControlState(track = savedTrack()))
    val state = _state.asStateFlow()
    private var reportedByPlayer = false

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val artwork = state.map { trustedArtworkUrl(it.track?.thumbnail) }.distinctUntilChanged()
        .mapLatest { url -> url to loadArtwork(url) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), null to null)

    init {
        scope.launch {
            state.collectLatest {
                NowPlayingWidget().updateAll(context)
            }
        }
        if (_state.value.track == null) scope.launch {
            val queue = context.dao.queue().filter { VIDEO_ID.matches(it.id) }
            if (!reportedByPlayer && queue.isNotEmpty()) {
                val playback = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
                val index = playback.getInt("index", 0).coerceIn(queue.indices)
                _state.value = ControlState(track = queue[index])
            }
        }
    }

    @OptIn(UnstableApi::class)
    fun update(player: Player) {
        reportedByPlayer = true
        val track = player.currentMediaItem?.toTrack()?.takeIf { VIDEO_ID.matches(it.id) }
        if (track != _state.value.track) {
            preferences.edit().putString("track", track?.let { Json.encodeToString(it) }).apply()
        }
        _state.value = ControlState(
            track = track,
            playing = track != null && controlsPlaying(player.playWhenReady, player.playbackState),
            previous = player.hasPreviousMediaItem(),
            next = player.hasNextMediaItem(),
        )
    }

    fun stopped() {
        _state.value = _state.value.copy(playing = false, previous = false, next = false)
    }

    private fun savedTrack(): Track? = preferences.getString("track", null)?.let {
        runCatching { Json.decodeFromString<Track>(it) }.getOrNull()?.takeIf { track -> VIDEO_ID.matches(track.id) }
    }

    private suspend fun loadArtwork(url: String?): Bitmap? = withContext(Dispatchers.IO) {
        url ?: return@withContext null
        val request = ImageRequest.Builder(context).data(url).size(192, 192)
            .scale(Scale.FILL).allowHardware(false).build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult
        val image = result?.image ?: return@withContext null
        val bitmap = image.toBitmap(image.width, image.height, Bitmap.Config.RGB_565)
        val square = centerSquare(cropLetterbox(bitmap, artworkCrop(url)).let { if (isVideoFrame(url)) trimBands(it) else it })
        square.scale(192, 192)
    }
}

internal enum class PlaybackControl { TOGGLE, PREVIOUS, NEXT }

internal enum class PlayToggle { PAUSE, PLAY, PREPARE_AND_PLAY, RESTART_AND_PLAY }

private fun controlsPlaying(playWhenReady: Boolean, state: Int): Boolean =
    playWhenReady && (state == Player.STATE_READY || state == Player.STATE_BUFFERING)

internal fun playToggle(playWhenReady: Boolean, state: Int, hasError: Boolean, hasItems: Boolean): PlayToggle =
    when {
        controlsPlaying(playWhenReady, state) -> PlayToggle.PAUSE
        hasItems && (hasError || state == Player.STATE_IDLE) -> PlayToggle.PREPARE_AND_PLAY
        hasItems && state == Player.STATE_ENDED -> PlayToggle.RESTART_AND_PLAY
        else -> PlayToggle.PLAY
    }

@OptIn(UnstableApi::class)
internal suspend fun controlPlayback(context: Context, control: PlaybackControl) = withContext(Dispatchers.Main.immediate) {
    val appContext = context.applicationContext
    val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
    val connection = MediaController.Builder(appContext, token).buildAsync()
    try {
        val controller = withTimeoutOrNull(5_000) { connection.await() } ?: return@withContext
        when (control) {
            PlaybackControl.TOGGLE -> when (
                playToggle(controller.playWhenReady, controller.playbackState, controller.playerError != null, controller.mediaItemCount > 0)
            ) {
                PlayToggle.PAUSE -> controller.pause()
                PlayToggle.PLAY -> controller.play()
                PlayToggle.PREPARE_AND_PLAY -> {
                    controller.prepare()
                    controller.play()
                }
                PlayToggle.RESTART_AND_PLAY -> {
                    controller.seekToDefaultPosition()
                    controller.play()
                }
            }
            PlaybackControl.PREVIOUS -> if (controller.hasPreviousMediaItem()) controller.seekToPreviousMediaItem()
            PlaybackControl.NEXT -> if (controller.hasNextMediaItem()) controller.seekToNextMediaItem()
        }
    } catch (cause: CancellationException) {
        throw cause
    } catch (_: Exception) {
    } finally {
        MediaController.releaseFuture(connection)
    }
}
