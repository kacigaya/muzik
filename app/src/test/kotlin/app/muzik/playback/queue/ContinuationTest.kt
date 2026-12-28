package app.muzik.playback.queue

import androidx.media3.common.C
import app.muzik.data.discovery.toHidden
import app.muzik.data.model.HiddenKind
import app.muzik.data.model.Track
import app.muzik.playback.session.PlaybackFailure
import app.muzik.playback.session.Recovery
import app.muzik.playback.session.playbackFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    fun radioRanksArtistsSkippedThisSessionLast() {
        val seed = Track("aaaaaaaaaa1", "Seed", "First", null, null, 120)
        val skipped = seed.copy(id = "aaaaaaaaaa2", artist = "Second")
        val less = seed.copy(id = "aaaaaaaaaa3", artist = "Third")
        val hidden = seed.copy(id = "aaaaaaaaaa4", artist = "Second")
        val song = seed.copy(id = "aaaaaaaaaa5")
        assertEquals(
            listOf(song, skipped, less),
            radioTracks(
                listOf(seed),
                listOf(skipped, less, hidden, song),
                listOf(hidden.toHidden(HiddenKind.TRACK, 0), less.toHidden(HiddenKind.ARTIST, 0)),
                setOf("second"),
            ),
        )
    }

    @Test
    fun retriesOnceThenStopsUntilReset() {
        val recovery = Recovery()
        val failure = PlaybackFailure.UNAVAILABLE
        assertTrue(recovery.retry(failure))
        assertFalse(recovery.retry(failure))
        recovery.reset()
        assertTrue(recovery.retry(failure))
    }

    @Test
    fun autoplayAppendsThirtySecondsBeforeTheLastSongEnds() {
        assertEquals(AutoplayStep.Wait(150_000), autoplayStep(false, true, 200_000, 20_000, 1f))
        assertEquals(AutoplayStep.Wait(60_000), autoplayStep(false, true, 200_000, 20_000, 2f))
        assertEquals(AutoplayStep.Wait(1_000), autoplayStep(false, true, 200_000, 169_900, 1f))
        assertEquals(AutoplayStep.Early, autoplayStep(false, true, 200_000, 170_000, 1f))
        assertEquals(AutoplayStep.Early, autoplayStep(false, true, 200_000, 250_000, 1f))
        assertEquals(AutoplayStep.Early, autoplayStep(false, true, 20_000, 0, 1f))
        assertEquals(AutoplayStep.None, autoplayStep(false, false, 200_000, 190_000, 1f))
        assertEquals(AutoplayStep.None, autoplayStep(false, true, C.TIME_UNSET, 190_000, 1f))
        assertEquals(AutoplayStep.AfterEnd, autoplayStep(true, true, C.TIME_UNSET, 0, 1f))
    }

    @Test
    fun botCheckStopsEvenOnFirstFailure() {
        val failure = playbackFailure(IOException(ReCaptchaException("check", "https://example.com")))
        assertEquals(PlaybackFailure.BLOCKED, failure)
        assertFalse(Recovery().retry(failure))
    }
}
