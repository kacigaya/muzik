package app.muzik.playback

import app.muzik.data.HiddenKind
import app.muzik.data.Track
import app.muzik.data.toHidden
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.io.IOException

class ContinuationTest {
    @Test
    fun radioOmitsQueueHiddenAndInvalidSongsAndRanksLessPreferredArtistsLast() {
        val seed = Track("aaaaaaaaaa1", "Seed", "First", null, null, 120)
        val hidden = seed.copy(id = "aaaaaaaaaa2")
        val less = seed.copy(id = "aaaaaaaaaa3", artist = "Second")
        val song = seed.copy(id = "aaaaaaaaaa4")
        assertEquals(
            listOf(song, less),
            radioTracks(
                listOf(seed),
                listOf(less, seed, hidden, song, song, seed.copy(id = "../")),
                listOf(hidden.toHidden(HiddenKind.TRACK, 0), less.toHidden(HiddenKind.ARTIST, 0)),
            ),
        )
    }

    @Test
    fun retriesOnceThenSkipsAtMostThreeWithoutWrapping() {
        val recovery = Recovery()
        val failure = PlaybackFailure.UNAVAILABLE
        assertEquals(2, recovery.target(failure, 2, 8))
        for (index in 2..4) assertEquals(index + 1, recovery.target(failure, index, 8))
        assertNull(recovery.target(failure, 5, 8))
        recovery.reset()
        assertEquals(7, recovery.target(failure, 7, 8))
        assertNull(recovery.target(failure, 7, 8))
    }

    @Test
    fun botCheckStopsEvenOnFirstFailure() {
        val failure = playbackFailure(IOException(ReCaptchaException("check", "https://example.com")))
        assertEquals(PlaybackFailure.BLOCKED, failure)
        assertNull(Recovery().target(failure, 0, 3))
    }
}
