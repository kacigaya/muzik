package app.muzik.playback

import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.media3.common.C
import app.muzik.data.Hidden
import app.muzik.data.HiddenKind
import app.muzik.data.Track
import app.muzik.data.VIDEO_ID
import app.muzik.data.artistKey
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException

internal class PlaybackStatus(private val preferences: SharedPreferences) {
    val autoplay = MutableStateFlow(preferences.getBoolean("autoplay", true))
    val suggestions = MutableStateFlow<List<Track>?>(null)
    val failure = MutableStateFlow<PlaybackFailure?>(null)
    val notices = MutableSharedFlow<String>(extraBufferCapacity = 1)

    fun setAutoplay(enabled: Boolean) {
        preferences.edit { putBoolean("autoplay", enabled) }
        autoplay.value = enabled
    }
}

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

internal fun radioTracks(queue: List<Track>, candidates: List<Track>, hidden: List<Hidden>): List<Track> {
    val used = queue.mapTo(hashSetOf()) { it.id }
    val less = mutableSetOf<String>()
    for (item in hidden) {
        if (item.kind == HiddenKind.TRACK) used.add(item.key) else less.add(item.key)
    }
    return candidates.filter { VIDEO_ID.matches(it.id) && used.add(it.id) }
        .sortedBy { it.artistKey in less }
}

enum class PlaybackFailure(val message: String) {
    BLOCKED("YouTube blocked this network. Try another network, such as mobile data."),
    UNAVAILABLE("This track is not available."),
    OTHER("Could not play this track. Check your connection and try again."),
    RETRYING("Trying again…"),
}

internal fun playbackFailure(error: Throwable): PlaybackFailure {
    val causes = generateSequence(error) { it.cause }.toList()
    return when {
        causes.any { it is SignInConfirmNotBotException || it is ReCaptchaException } -> PlaybackFailure.BLOCKED
        causes.any { it is ContentNotAvailableException } -> PlaybackFailure.UNAVAILABLE
        else -> PlaybackFailure.OTHER
    }
}

internal class Recovery {
    private var attempts = 0

    fun reset() {
        attempts = 0
    }

    fun target(failure: PlaybackFailure, index: Int, size: Int): Int? {
        if (failure == PlaybackFailure.BLOCKED || index !in 0 until size) return null
        if (attempts == 0) {
            attempts++
            return index
        }
        if (attempts > 3 || index + 1 >= size) return null
        attempts++
        return index + 1
    }
}
