package app.muzik.ui.player

import androidx.test.core.app.ApplicationProvider
import app.muzik.MuzikApp
import app.muzik.data.model.Track
import app.muzik.data.remote.Lyrics
import app.muzik.data.remote.formatOffset
import app.muzik.data.remote.romanize
import app.muzik.ui.MuzikViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LyricsTest {
    private val app get() = ApplicationProvider.getApplicationContext<MuzikApp>()
    private val track = Track("aaaaaaaaaa1", "A", "Artist", null, null, 100)

    @Test
    fun romanizesOnlyOtherScripts() {
        assertEquals("Privet", romanize("Привет"))
        assertEquals("kon'nichiha", romanize("こんにちは"))
        assertNull(romanize("Café au lait, 2 fois!"))
        assertNull(romanize("♪"))
    }

    @Test
    fun describesTheOffset() {
        assertEquals("Lines in sync", formatOffset(0))
        assertEquals("Lines 0.5 s earlier", formatOffset(-500))
        assertEquals("Lines 1.5 s later", formatOffset(1500))
    }

    @Test
    fun savesTheOffsetForEachTrack() {
        val model = MuzikViewModel(app).apply { findLyrics = { Lyrics("[00:01.00]a") } }
        model.loadLyrics(track)
        model.shiftLyrics(500)
        model.shiftLyrics(500)
        assertEquals(1000L, model.lyricsOffset.value)
        model.shiftLyrics(60_000)
        assertEquals(30_000L, model.lyricsOffset.value)

        val other = MuzikViewModel(app).apply { findLyrics = { null } }
        other.loadLyrics(track.copy(id = "aaaaaaaaaa2"))
        assertEquals(0L, other.lyricsOffset.value)
        other.loadLyrics(track)
        assertEquals(30_000L, other.lyricsOffset.value)
        other.resetLyricsOffset()
        assertEquals(0L, MuzikViewModel(app).apply { findLyrics = { null }; loadLyrics(track) }.lyricsOffset.value)
    }
}
