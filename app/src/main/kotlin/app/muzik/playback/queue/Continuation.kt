package app.muzik.playback.queue

import androidx.media3.common.C
import app.muzik.data.model.Hidden
import app.muzik.data.model.HiddenKind
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.model.artistKey

internal const val AUTOPLAY_LEAD_MS = 30_000L

internal sealed interface AutoplayStep {
    data object None : AutoplayStep
    data object Early : AutoplayStep
    data object AfterEnd : AutoplayStep
    data class Wait(val delayMs: Long) : AutoplayStep
}

internal fun autoplayStep(ended: Boolean, last: Boolean, durationMs: Long, positionMs: Long, speed: Float): AutoplayStep {
    if (ended) return AutoplayStep.AfterEnd
    if (!last || durationMs == C.TIME_UNSET || speed <= 0f) return AutoplayStep.None
    val wait = ((durationMs - positionMs).coerceAtLeast(0) / speed).toLong() - AUTOPLAY_LEAD_MS
    return if (wait <= 0) AutoplayStep.Early else AutoplayStep.Wait(wait.coerceAtLeast(1_000))
}

internal fun radioTracks(
    queue: List<Track>,
    candidates: List<Track>,
    hidden: List<Hidden>,
    skippedArtists: Set<String> = emptySet(),
): List<Track> {
    val used = queue.mapTo(hashSetOf()) { it.id }
    val less = skippedArtists.toMutableSet()
    for (item in hidden) {
        if (item.kind == HiddenKind.TRACK) used.add(item.key) else less.add(item.key)
    }
    return candidates.filter { VIDEO_ID.matches(it.id) && used.add(it.id) }
        .sortedBy { it.artistKey in less }
}
