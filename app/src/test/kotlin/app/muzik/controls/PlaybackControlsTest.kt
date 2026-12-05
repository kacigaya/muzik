package app.muzik.controls

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackControlsTest {
    @Test
    fun pausesAnActiveOrBufferingQueue() {
        assertEquals(PlayToggle.PAUSE, playToggle(true, Player.STATE_READY, false, true))
        assertEquals(PlayToggle.PAUSE, playToggle(true, Player.STATE_BUFFERING, false, true))
    }

    @Test
    fun preparesARestoredQueueAndRequestsResumptionWhenEmpty() {
        assertEquals(PlayToggle.PREPARE_AND_PLAY, playToggle(false, Player.STATE_IDLE, false, true))
        assertEquals(PlayToggle.PLAY, playToggle(false, Player.STATE_IDLE, false, false))
        assertEquals(PlayToggle.RESTART_AND_PLAY, playToggle(true, Player.STATE_ENDED, false, true))
    }
}
