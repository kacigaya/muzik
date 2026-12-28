package app.muzik.data.transfer

import app.muzik.data.discovery.toHidden
import app.muzik.data.model.Artist
import app.muzik.data.model.BACKUP_VERSION
import app.muzik.data.model.BackupPlay
import app.muzik.data.model.BackupPlaylist
import app.muzik.data.model.Hidden
import app.muzik.data.model.HiddenKind
import app.muzik.data.model.LibraryBackup
import app.muzik.data.model.Like
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track
import app.muzik.data.model.toCollection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class LibraryBackupTest {
    @Test
    fun skipsInvalidRowsAndSongReferences() {
        val decoded = decodeBackup(
            """
            {
              "version": 1,
              "tracks": [
                {"id":"aaaaaaaaaa1","title":"A","artist":"Artist","album":null,"thumbnail":"file:///private.png","durationSeconds":42},
                {"id":"../../files","title":"B","artist":"Artist","album":null,"thumbnail":null,"durationSeconds":42},
                false
              ],
              "likes": [{"trackId":"aaaaaaaaaa1","likedAt":1},{"trackId":"aaaaaaaaaa9","likedAt":1}],
              "playlists": [{"name":"Mix","trackIds":["aaaaaaaaaa9","aaaaaaaaaa1","../../files"]}],
              "follows": [{"id":"../../files","title":"Mix","subtitle":"","thumbnail":null,"kind":"PLAYLIST"}],
              "plays": [{"trackId":"aaaaaaaaaa1","playedAt":1},{"trackId":"aaaaaaaaaa1","playedAt":-1}]
            }
            """.trimIndent(),
        )
        assertEquals(7, decoded.skipped)
        assertEquals("aaaaaaaaaa1", decoded.library.tracks.single().id)
        assertNull(decoded.library.tracks.single().thumbnail)
        assertEquals(listOf(Like("aaaaaaaaaa1", 1)), decoded.library.likes)
        assertEquals(listOf(BackupPlaylist("Mix", listOf("aaaaaaaaaa1"))), decoded.library.playlists)
        assertEquals(emptyList<MusicCollection>(), decoded.library.follows)
        assertEquals(listOf(BackupPlay("aaaaaaaaaa1", 1)), decoded.library.plays)
    }

    @Test
    fun rejectsUnsupportedVersionAndMissingSections() {
        assertThrows(IllegalArgumentException::class.java) { decodeBackup("""{"version":1}""") }
        assertThrows(IllegalArgumentException::class.java) {
            decodeBackup("""{"version":2,"tracks":[],"likes":[],"playlists":[],"follows":[],"plays":[],"hidden":{}}""")
        }
        val backup = LibraryBackup(4, emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        assertThrows(IllegalArgumentException::class.java) { backup.encode().inputStream().decodeBackup() }
    }

    @Test
    fun restoresABackupWithNothingHidden() {
        val track = Track("aaaaaaaaaa1", "A", "Artist", null, null, 42)
        val backup = LibraryBackup(BACKUP_VERSION, listOf(track), emptyList(), emptyList(), emptyList(), listOf(BackupPlay(track.id, 1)))
        val decoded = backup.encode().inputStream().decodeBackup()
        assertEquals(backup, decoded.library)
        assertEquals(0, decoded.skipped)
    }

    @Test
    fun keepsFollowedArtistsWithAChannelId() {
        val artist = Artist("UCharborlights00000000ab", "The Harbor Lights", null).toCollection()
        val backup = LibraryBackup(BACKUP_VERSION, emptyList(), emptyList(), emptyList(), listOf(artist, artist.copy(id = "PLplaylist000001")), emptyList())
        val decoded = backup.encode().inputStream().decodeBackup()
        assertEquals(listOf(artist), decoded.library.follows)
        assertEquals(1, decoded.skipped)
    }

    @Test
    fun keepsSkipsAndValidHiddenItems() {
        val track = Track("aaaaaaaaaa1", "A", "Mira Vale", null, null, 42)
        val hidden = listOf(
            track.toHidden(HiddenKind.TRACK, 1),
            track.toHidden(HiddenKind.ARTIST, 2),
            Hidden(HiddenKind.TRACK, "../../files", "Bad", "", null, 3),
            Hidden(HiddenKind.ARTIST, "Mira Vale", "Mixed case", "", null, 4),
            Hidden(HiddenKind.ARTIST, "mira vale", "Duplicate", "", "file:///private.png", 5),
        )
        val plays = listOf(BackupPlay(track.id, 1), BackupPlay(track.id, 2, skipped = true))
        val decoded = LibraryBackup(BACKUP_VERSION, listOf(track), emptyList(), emptyList(), emptyList(), plays, hidden)
            .encode().inputStream().decodeBackup()
        assertEquals(plays, decoded.library.plays)
        assertEquals(hidden.take(2), decoded.library.hidden)
        assertEquals(3, decoded.skipped)
    }

    @Test
    fun readsAVersionTwoFileWithoutPlaySources() {
        val decoded = decodeBackup(
            """
            {
              "version": 2,
              "tracks": [{"id":"aaaaaaaaaa1","title":"A","artist":"Artist","album":null,"thumbnail":null,"durationSeconds":42}],
              "likes": [], "playlists": [], "follows": [], "hidden": [],
              "plays": [{"trackId":"aaaaaaaaaa1","playedAt":1,"skipped":true}]
            }
            """.trimIndent(),
        )
        assertEquals(listOf(BackupPlay("aaaaaaaaaa1", 1, skipped = true)), decoded.library.plays)
        assertEquals(0, decoded.skipped)
    }

    @Test
    fun keepsKnownPlaySourcesAndSkipsUnknownOnes() {
        val track = Track("aaaaaaaaaa1", "A", "Artist", null, null, 42)
        val plays = listOf(BackupPlay(track.id, 1, source = PlaySource.SUGGESTION), BackupPlay(track.id, 2, source = PlaySource.MIX))
        val text = LibraryBackup(BACKUP_VERSION, listOf(track), emptyList(), emptyList(), emptyList(), plays).encode().decodeToString()
        val decoded = decodeBackup(text)
        assertEquals(plays, decoded.library.plays)
        assertEquals(0, decoded.skipped)
        val unknown = decodeBackup(text.replace("\"MIX\"", "\"RADAR\""))
        assertEquals(plays.take(1), unknown.library.plays)
        assertEquals(1, unknown.skipped)
    }

    @Test
    fun boundsBackupBytesAndJsonItemsBeforeParsing() {
        assertThrows(IllegalArgumentException::class.java) {
            ByteArray(4 * 1024 * 1024 + 1).inputStream().decodeBackup()
        }
        val dense = """{"version":1,"tracks":[],"likes":[],"playlists":[],"follows":[],"plays":[],"extra":[""" +
            "0,".repeat(250_000) + "0]}"
        assertThrows(IllegalArgumentException::class.java) { dense.byteInputStream().decodeBackup() }
    }
}
