package app.muzik.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class ListenTimeTest {
    @Test
    fun countsOnlyTimeSpentPlayingUpToHalfTheTrack() {
        val timer = ListenTime()
        timer.update(true, now = 100)
        timer.update(false, now = 15_100)
        assertEquals(45_000L, timer.remaining(durationMs = 120_000, now = 80_100))
        timer.update(true, now = 80_100)
        assertEquals(0L, timer.remaining(durationMs = 120_000, now = 125_100))
    }

    @Test
    fun capsTheThresholdAtFourMinutes() {
        val timer = ListenTime()
        timer.update(true, now = 100)
        assertEquals(1L, timer.remaining(durationMs = 1_000_000, now = 240_099))
        assertEquals(0L, timer.remaining(durationMs = 0, now = 240_100))
    }
}
