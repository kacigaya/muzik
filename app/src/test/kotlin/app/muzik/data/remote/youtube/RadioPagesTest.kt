package app.muzik.data.remote.youtube

import app.muzik.data.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class RadioPagesTest {
    private fun track(n: Int) = Track("aaaaaaaa%03d".format(n), "Song $n", "Artist", null, null, 100)
    private fun tracks(range: IntRange) = range.map(::track)

    @Test
    fun stopsAtTheCapInOrder() {
        val loads = mutableListOf<Int>()
        val radio = runBlocking {
            radioPages(track(0).id, tracks(1..20), 1) { page -> loads += page; tracks(page * 20 + 1..page * 20 + 20) to page + 1 }
        }
        assertEquals(tracks(1..MAX_RADIO_TRACKS), radio)
        assertEquals(listOf(1, 2), loads)
    }

    @Test
    fun stopsAfterTheAllowedPages() {
        val loads = mutableListOf<Int>()
        val radio = runBlocking {
            radioPages(track(0).id, tracks(1..1), 1) { page -> loads += page; tracks(page + 1..page + 1) to page + 1 }
        }
        assertEquals(tracks(1..1 + MAX_RADIO_PAGES), radio)
        assertEquals((1..MAX_RADIO_PAGES).toList(), loads)
    }

    @Test
    fun stopsWhenAPageAddsNothingNewAndDropsTheSeed() {
        var loads = 0
        val radio = runBlocking {
            radioPages(track(0).id, listOf(track(0), track(1), track(2), track(1)), 1) { page -> loads++; listOf(track(2), track(0), track(1)) to page + 1 }
        }
        assertEquals(tracks(1..2), radio)
        assertEquals(1, loads)
    }

    @Test
    fun keepsEarlierPagesWhenALaterPageFails() {
        val radio = runBlocking {
            radioPages(track(0).id, tracks(1..2), 1) { page -> if (page == 1) tracks(3..3) to 2 else throw IOException("No recorded response") }
        }
        assertEquals(tracks(1..3), radio)
    }

    @Test
    fun rethrowsCancellation() {
        assertThrows(CancellationException::class.java) {
            runBlocking { radioPages<Int>(track(0).id, tracks(1..2), 1) { throw CancellationException() } }
        }
    }
}
