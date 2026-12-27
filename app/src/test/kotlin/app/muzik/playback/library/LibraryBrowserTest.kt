package app.muzik.playback.library

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.muzik.data.database.MuzikDatabase
import app.muzik.data.model.Download
import app.muzik.data.model.DownloadState
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Playlist
import app.muzik.data.model.Track
import app.muzik.playback.queue.source
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(UnstableApi::class)
class LibraryBrowserTest {
    @Test
    fun browsesOnlyValidSongsAndPagesTheLibraryInOrder() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).build()
        try {
            val dao = db.music()
            val first = Track("aaaaaaaaaa1", "First", "Artist", null, null, 10)
            val second = first.copy(id = "aaaaaaaaaa2", title = "Second")
            val invalid = first.copy(id = "../invalid")
            dao.like(invalid)
            dao.like(first)
            dao.upsertTracks(listOf(second))
            dao.setDownload(Download(first.id, DownloadState.DONE, 1))
            dao.setDownload(Download(second.id, DownloadState.QUEUED, 2))
            val playlist = dao.createPlaylist(Playlist(name = "Trip mix"))
            dao.addToPlaylist(playlist, listOf(second, invalid, first))

            val browser = LibraryBrowser(dao)
            assertEquals(listOf("likes", "playlists", "downloads"), browser.children(ROOT_ID, 0, 10)?.map { it.mediaId })
            assertEquals(listOf(first.id), browser.children("likes", 0, 10)?.map { it.mediaId })
            assertEquals(listOf(first.id), browser.children("downloads", 0, 10)?.map { it.mediaId })
            val folder = browser.children("playlists", 0, 10)!!.single()
            assertEquals("muzik-playlist-$playlist", folder.mediaId)
            assertTrue(folder.mediaMetadata.isBrowsable == true)
            assertEquals(listOf(second.id), browser.children(folder.mediaId, 0, 1)?.map { it.mediaId })
            assertEquals(listOf(first.id), browser.children(folder.mediaId, 1, 1)?.map { it.mediaId })
            assertEquals(emptyList<String>(), browser.children(folder.mediaId, Int.MAX_VALUE, Int.MAX_VALUE)?.map { it.mediaId })
            assertEquals("muzik://track/${first.id}", browser.item(first.id)?.localConfiguration?.uri.toString())
            assertEquals(PlaySource.LIBRARY, browser.item(first.id)?.source)
            assertNull(browser.children(ROOT_ID, -1, 1))
            assertNull(browser.children("muzik-playlist-../1", 0, 1))
            assertNull(browser.item(invalid.id))
            assertEquals(listOf(second.id, first.id), browser.search("Trip mix").map { it.mediaId })
            assertEquals(listOf(first.id, second.id), browser.search("Artist").map { it.mediaId })
            assertEquals(emptyList<String>(), browser.search("..%").map { it.mediaId })
        } finally {
            db.close()
        }
    }
}
