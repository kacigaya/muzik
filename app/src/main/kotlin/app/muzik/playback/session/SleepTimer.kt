package app.muzik.playback.session

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest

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
