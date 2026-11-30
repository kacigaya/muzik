package app.muzik.playback

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import app.muzik.MuzikApp
import app.muzik.data.Track
import app.muzik.data.VIDEO_ID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val FOUR_MINUTES = 240_000L

internal class ListenTime {
    private var elapsed = 0L
    private var runningSince: Long? = null

    fun update(playing: Boolean, now: Long) {
        elapsed = playedAt(now)
        runningSince = now.takeIf { playing }
    }

    fun remaining(durationMs: Long, now: Long): Long {
        val threshold = if (durationMs > 0) (durationMs / 2).coerceIn(1, FOUR_MINUTES) else FOUR_MINUTES
        return (threshold - playedAt(now)).coerceAtLeast(0)
    }

    private fun playedAt(now: Long) = elapsed + (runningSince?.let { (now - it).coerceAtLeast(0) } ?: 0)
}

@OptIn(UnstableApi::class)
internal class ListenMonitor(private val app: MuzikApp, private val scope: CoroutineScope) {
    private class Listen(val track: Track, val account: String, val listenedAt: Long, var duration: Long) {
        val time = ListenTime()
        var queued = false
    }

    private var current: Listen? = null
    private var tick: Job? = null

    fun update(player: Player, transitioned: Boolean = false) {
        tick?.cancel()
        tick = null
        val now = SystemClock.elapsedRealtime()
        val account = app.scrobbles.account
        val item = player.currentMediaItem
        val before = current
        if (before != null) {
            if (transitioned || before.track.id != item?.mediaId || before.account != account || player.playbackState == Player.STATE_ENDED) {
                before.time.update(false, now)
                if (before.account == account) queueIfDue(before, now)
                current = null
            }
        }
        if (account == null || item == null || !VIDEO_ID.matches(item.mediaId)) return
        val active = current ?: run {
            if (!player.isPlaying) return
            val track = item.toTrack()
            val duration = player.duration.takeIf { it > 0 } ?: (item.mediaMetadata.durationMs ?: 0L)
            Listen(track, account, System.currentTimeMillis() / 1000, duration).also { current = it }
        }
        if (player.duration > 0) active.duration = player.duration
        active.time.update(player.isPlaying, now)
        queueIfDue(active, now)
        if (player.isPlaying && !active.queued) {
            tick = scope.launch {
                delay(active.time.remaining(active.duration, now))
                tick = null
                update(player)
            }
        }
    }

    private fun queueIfDue(listen: Listen, now: Long) {
        if (listen.queued || listen.time.remaining(listen.duration, now) > 0) return
        listen.queued = true
        scope.launch { app.scrobbles.add(listen.account, listen.track, listen.listenedAt) }
    }
}
