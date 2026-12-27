package app.muzik.playback.session

import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID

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
