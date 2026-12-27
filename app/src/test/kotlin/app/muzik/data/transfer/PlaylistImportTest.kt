package app.muzik.data.transfer

import app.muzik.data.model.SongQuery
import app.muzik.data.model.Track
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class PlaylistImportTest {
    @Test
    fun acceptsOnlySupportedHttpsLinksAndValidIds() {
        assertEquals(PlaylistLink.YouTube("PLplaylist000001"), parsePlaylistLink("https://music.youtube.com/playlist?list=PLplaylist000001&si=ignore"))
        assertEquals(PlaylistLink.Spotify("37i9dQZF1DXcBWIGoYBM5M"), parsePlaylistLink("https://open.spotify.com/intl-en/playlist/37i9dQZF1DXcBWIGoYBM5M"))
        assertNull(parsePlaylistLink("https://youtube.com.example/playlist?list=PLplaylist000001"))
        assertNull(parsePlaylistLink("https://www.youtube.com/playlist?list=%2e%2e%2fetc%2fpasswd"))
        assertNull(parsePlaylistLink("https://open.spotify.com:8443/playlist/37i9dQZF1DXcBWIGoYBM5M"))
        assertNull(parsePlaylistLink("https://open.spotify.com/album/37i9dQZF1DXcBWIGoYBM5M"))
    }

    @Test
    fun readsCsvBomQuotesAndCrLf() {
        val csv = "\uFEFFartist,title,notes\r\n\"A, B\",\"Song \"\"Two\"\"\",\"two\nlines\"\r\n\r\nArtist,Last,"
        assertEquals(
            listOf(SongQuery("Song \"Two\"", "A, B"), SongQuery("Last", "Artist")),
            csv.byteInputStream().readPlaylistCsv().songs,
        )
        assertThrows(IllegalArgumentException::class.java) { parsePlaylistCsv("title,artist\n\"unclosed,Artist") }
        assertThrows(IllegalArgumentException::class.java) { parsePlaylistCsv("name,artist\nTrack,Artist") }
    }

    @Test
    fun readsEmbeddedSpotifyMetadataForTheRequestedPlaylist() {
        val id = "37i9dQZF1DXcBWIGoYBM5M"
        val html = """
            <script type="application/json" id="__NEXT_DATA__">
              {"props":{"pageProps":{"state":{"data":{"entity":{
                "uri":"spotify:playlist:$id","title":"Example mix",
                "trackList":[{"title":"A & B","subtitle":"One & Two","audioPreview":{"url":"ignored"}}]
              }}}}}}
            </script>
        """.trimIndent()
        assertEquals(ImportSource("Example mix", listOf(SongQuery("A & B", "One & Two"))), parseSpotifyPlaylist(html, id))
        assertThrows(IllegalArgumentException::class.java) { parseSpotifyPlaylist(html, "different") }
    }

    @Test
    fun keepsSourceOrderAndReportsMissingOrFailedMatches() = runBlocking {
        val song = SongQuery("Morning Light", "The Harbor Lights")
        val expected = Track("aaaaaaaaaa1", "Morning Light", "The Harbor Lights", null, null, 42)
        val calls = ArrayList<String>()
        val review = matchImport(ImportSource("Mix", listOf(song, SongQuery("Missing", "Artist"), song))) { query ->
            calls += query
            if (query.startsWith("Missing")) error("Network error")
            listOf(expected.copy(id = "../invalid"), expected.copy(id = "aaaaaaaaaa2", artist = "Cover artist"), expected)
        }
        assertEquals(2, calls.size)
        assertEquals(listOf(expected, null, expected), review.matches.map { it.track })
        assertEquals(listOf(false, true, false), review.matches.map { it.searchFailed })
    }

    @Test
    fun reportsProgressAfterEachBatch() = runBlocking {
        val songs = (1..5).map { SongQuery("Song $it", "Artist") }
        val found = Track("aaaaaaaaaa1", "Song 1", "Artist", null, null, 42)
        val steps = ArrayList<ImportProgress>()
        matchImport(ImportSource("Mix", songs), steps::add) { query -> if (query.startsWith("Song 1 ")) listOf(found) else emptyList() }
        assertEquals(listOf(0 to 5, 4 to 5, 5 to 5), steps.map { it.done to it.total })
        assertEquals(listOf(emptyList(), listOf(found), listOf(found)), steps.map { it.found })
    }

    @Test
    fun picksTheRightArtistOverAnExactTitleFromAnotherArtist() {
        val song = SongQuery("Home", "The Harbor Lights, Guest")
        val wrong = Track("aaaaaaaaaa1", "Home", "Another artist", null, null, 42)
        val right = Track("aaaaaaaaaa2", "Home (Remastered)", "The Harbor Lights", null, null, 42)
        assertEquals(right, matchImportSong(song, listOf(wrong, right)))
        assertNull(matchImportSong(song, listOf(wrong)))
    }
}
