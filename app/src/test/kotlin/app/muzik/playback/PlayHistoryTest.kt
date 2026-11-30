package app.muzik.playback

import app.muzik.data.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayHistoryTest {
    private val first = Track("aaaaaaaaaa1", "First", "Artist", null, null, 120)
    private val next = first.copy(id = "aaaaaaaaaa2", title = "Next")

    @Test
    fun recordsTransitionsDuringContinuousPlaybackWithoutRecordingResumesTwice() {
        val history = PlayHistory()
        assertEquals(first, history.played(first, playing = true, transitioned = true))
        assertNull(history.played(first, playing = false, transitioned = false))
        assertNull(history.played(first, playing = true, transitioned = false))
        assertEquals(next, history.played(next, playing = true, transitioned = true))
        assertEquals(next, history.played(next, playing = true, transitioned = true))
    }

    @Test
    fun waitsForPlaybackAndRejectsInvalidIds() {
        val history = PlayHistory()
        assertNull(history.played(first, playing = false, transitioned = true))
        assertEquals(first, history.played(first, playing = true, transitioned = false))
        assertNull(history.played(first.copy(id = "../bad"), playing = true, transitioned = true))
    }
}
