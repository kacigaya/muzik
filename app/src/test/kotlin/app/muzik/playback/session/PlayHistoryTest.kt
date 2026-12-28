package app.muzik.playback.session

import app.muzik.data.model.Track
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

    @Test
    fun marksASkipOnlyWhenTheListenerMovesOnWithinThirtySeconds() {
        val skips = SkipTracker()
        skips.update(first.id, playing = true, now = 0)
        assertEquals(first.id, skips.transition(byUser = true, now = 29_999))
        skips.update(next.id, playing = true, now = 0)
        assertNull(skips.transition(byUser = true, now = 30_000))
        skips.update(first.id, playing = true, now = 0)
        assertNull(skips.transition(byUser = false, now = 5_000))
        skips.update(next.id, playing = false, now = 0)
        assertNull(skips.transition(byUser = true, now = 5_000))
        skips.update("../bad", playing = true, now = 0)
        assertNull(skips.transition(byUser = true, now = 5_000))
    }
}
