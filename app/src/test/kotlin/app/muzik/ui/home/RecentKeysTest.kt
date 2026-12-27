package app.muzik.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentKeysTest {
    private val keys = RecentKeys()

    @Test
    fun onlyReplayedSongsGetANewKey() {
        assertEquals(listOf("a-0", "b-0", "c-0", "d-0"), keys.update(listOf("a", "b", "c", "d")))
        assertEquals(listOf("d-1", "a-0", "b-0", "c-0"), keys.update(listOf("d", "a", "b", "c")))
        assertEquals(listOf("d-1", "a-0", "b-0", "c-0"), keys.update(listOf("d", "a", "b", "c")))
        assertEquals(listOf("b-1", "d-1", "a-0", "c-0"), keys.update(listOf("b", "d", "a", "c")))
    }

    @Test
    fun severalPlaysAtOnceKeepTheOtherKeys() {
        keys.update(listOf("a", "b", "c", "d"))
        assertEquals(listOf("new-0", "c-1", "d-1", "a-0", "b-0"), keys.update(listOf("new", "c", "d", "a", "b")))
        assertEquals(listOf("c-2", "new-0", "d-1", "a-0"), keys.update(listOf("c", "new", "d", "a")))
    }
}
