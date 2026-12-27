package app.muzik.playback.session

import org.junit.Assert.assertEquals
import org.junit.Test

class ListenTimeTest {
    @Test
    fun countsOnlyTimeSpentPlaying() {
        val timer = ListenTime()
        timer.update(true, now = 100)
        timer.update(false, now = 15_100)
        assertEquals(15_000L, timer.playedAt(now = 80_100))
        timer.update(true, now = 80_100)
        assertEquals(60_000L, timer.playedAt(now = 125_100))
    }
}
