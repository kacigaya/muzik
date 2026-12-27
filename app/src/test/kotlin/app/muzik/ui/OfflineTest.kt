package app.muzik.ui

import androidx.test.core.app.ApplicationProvider
import app.muzik.MuzikApp
import app.muzik.data.model.CollectionKind
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.Track
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.IOException
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineTest {
    private val app get() = ApplicationProvider.getApplicationContext<MuzikApp>()
    private val songs = (1..4).map { Track("dddddddddd$it", "Song $it", "Artist", null, null, 100) }
    private val done = setOf(songs[1].id, songs[3].id)

    private fun await(condition: () -> Boolean) {
        repeat(100) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            if (condition()) return
            Thread.sleep(10)
        }
        fail("Condition not met")
    }

    @Test
    fun playAllTakesOnlyDownloadedSongs() {
        val pick = offlinePlay(songs, 0, all = true) { it in done }
        assertEquals(listOf(songs[1], songs[3]), pick.tracks)
        assertEquals(0, pick.index)
        assertEquals("Playing the 2 songs you downloaded.", pick.message)
        assertEquals(null, offlinePlay(listOf(songs[1]), 0, all = true) { it in done }.message)
    }

    @Test
    fun aTappedSongStartsAtItsPlaceAmongDownloads() {
        val list = listOf(songs[1], songs[0], songs[1], songs[3])
        val pick = offlinePlay(list, 2, all = false) { it in done }
        assertEquals(listOf(songs[1], songs[1], songs[3]), pick.tracks)
        assertEquals(1, pick.index)
        assertEquals(null, pick.message)
    }

    @Test
    fun aSongThatIsNotDownloadedExplainsInsteadOfPlaying() {
        val pick = offlinePlay(songs, 0, all = false) { it in done }
        assertTrue(pick.tracks.isEmpty())
        assertEquals(NOT_DOWNLOADED, pick.message)
        assertEquals("Nothing here is downloaded yet.", offlinePlay(listOf(songs[0]), 0, all = true) { it in done }.message)
    }

    @Test
    fun startsOnlineWhenTheDeviceHasANetwork() {
        assertTrue(app.online.value)
    }

    @Test
    fun aSyncThatResumesAfterUnfollowDoesNotQueueDownloads() = runBlocking {
        val collection = MusicCollection("PLofflinetest02", CollectionKind.PLAYLIST, "Road trip", "", null)
        app.dao.follow(collection)
        app.dao.saveFollowTracks(collection.id, songs)
        app.dao.unfollow(collection.id)
        app.queueDownloads(songs, collection.id)
        for (song in songs) assertEquals(null, app.dao.download(song.id))
    }

    @Test
    fun aFollowedCollectionOpensFromItsSavedCopyOffline() {
        val collection = MusicCollection("PLofflinetest01", CollectionKind.PLAYLIST, "Road trip", "", null)
        runBlocking {
            app.dao.follow(collection)
            app.dao.saveFollowTracks(collection.id, songs.take(2))
        }
        val model = MuzikViewModel(app).apply { collectionTracks = { throw IOException("offline") } }
        await { model.follows.value.isNotEmpty() }
        app.setOnline(false)
        try {
            model.openCollection(collection)
            await { model.collection.value == Loadable.Ready(songs.take(2)) }
        } finally {
            app.setOnline(true)
        }
    }
}
