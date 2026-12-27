package app.muzik.playback.session

import android.content.SharedPreferences
import androidx.core.content.edit
import app.muzik.data.model.Track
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
    private var retried = false

    fun reset() {
        retried = false
    }

    fun retry(failure: PlaybackFailure): Boolean {
        if (failure == PlaybackFailure.BLOCKED || retried) return false
        retried = true
        return true
    }
}
