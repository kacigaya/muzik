package app.muzik.playback.audio

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.ContentMetadataMutations
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import app.muzik.data.model.Track
import app.muzik.data.remote.youtube.AudioSource
import app.muzik.download.fetch.alternateFile
import app.muzik.download.fetch.partialFile
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AudioResolverTest {
    @get:Rule val folder = TemporaryFolder()
    private lateinit var cache: SimpleCache
    private lateinit var downloads: File
    private val lookups = mutableListOf<String>()
    private val seenTracks = mutableListOf<Track?>()
    private var itag = 251
    private var upload: String? = null
    private lateinit var resolver: AudioResolver

    @Before
    fun setUp() {
        cache = SimpleCache(folder.newFolder("audio"), NoOpCacheEvictor(), StandaloneDatabaseProvider(RuntimeEnvironment.getApplication()))
        downloads = folder.newFolder("downloads")
        resolver = AudioResolver({ File(downloads, "$it.m4a") }, { cache }) { id, track ->
            lookups += id
            seenTracks += track
            AudioSource("https://rr1.googlevideo.com/videoplayback?id=$id&itag=$itag", System.currentTimeMillis() + 60_000, itag, upload ?: id)
        }
    }

    @After
    fun tearDown() = cache.release()

    @Test
    fun streamsUnderVideoIdKeyAndReusesLookup() {
        val first = resolver.resolve(spec(ID))
        val second = resolver.resolve(spec(ID, position = 1_000))
        assertEquals("muzik://track/$ID", first.uri.toString())
        assertEquals(ID, first.key)
        assertEquals(ID, second.key)
        assertEquals("https://rr1.googlevideo.com/videoplayback?id=$ID&itag=251", resolver.resolveStream(first).uri.toString())
        assertEquals(listOf(ID), lookups)
    }

    @Test
    fun playsCachedSongWithoutLookup() {
        cacheBytes(4_096)
        val resolved = resolver.resolve(spec(ID, position = 1_024))
        resolver.prefetch(ID)
        assertEquals("muzik://track/$ID", resolved.uri.toString())
        assertEquals(ID, resolved.key)
        assertEquals(emptyList<String>(), lookups)
    }

    @Test
    fun marksOnlyTheResolvedUploadIncludingCacheHits() {
        upload = OTHER_ID
        resolver.prefetch(ID)
        assertFalse(resolver.isAlternative(ID))
        resolver.resolve(spec(ID))
        assertTrue(resolver.isAlternative(ID))
        cacheBytes(4_096)
        resolver.remember(emptyList())
        resolver.forget()
        assertFalse(resolver.isAlternative(ID))
        resolver.resolve(spec(ID))
        assertTrue(resolver.isAlternative(ID))
        assertEquals(listOf(ID), lookups)
        upload = null
        resolver.resolve(spec(ID, position = 8_192))
        assertFalse(resolver.isAlternative(ID))
    }

    @Test
    fun distinguishesAlternativeDownloadsFromOlderFiles() {
        val file = File(downloads, "$ID.m4a")
        val alternate = alternateFile(file)
        assertEquals(partialFile(file), partialFile(alternate))
        var local = alternate
        val player = AudioResolver({ local }, { error("Unexpected cache access") })
        alternate.writeBytes(ByteArray(8))
        player.resolve(spec(ID))
        assertTrue(player.isAlternative(ID))
        local = file
        file.writeBytes(ByteArray(8))
        player.resolve(spec(ID))
        assertFalse(player.isAlternative(ID))
    }

    @Test
    fun dropsPartialBytesOfAnotherFormat() {
        cacheBytes(4_096, length = 1_024)
        itag = 140
        resolver.resolve(spec(ID))
        assertEquals(0, cache.getCachedBytes(ID, 0, 4_096))
        assertEquals("https://rr1.googlevideo.com/videoplayback?id=$ID&itag=140", resolver.resolveStream(spec(ID)).uri.toString())
    }

    @Test
    fun dropsCachedBytesOfAnotherUpload() {
        resolver.resolve(spec(ID))
        cacheBytes(4_096)
        upload = OTHER_ID
        resolver.forget()
        resolver.resolve(spec(ID, position = 8_192))
        assertEquals(0, cache.getCachedBytes(ID, 0, 4_096))
        assertEquals("https://rr1.googlevideo.com/videoplayback?id=$ID&itag=251", resolver.resolveStream(spec(ID)).uri.toString())
    }

    @Test
    fun refusesMissingSpanOfAnotherFormat() {
        cacheBytes(4_096)
        val resolved = resolver.resolve(spec(ID))
        itag = 140
        assertThrows(IOException::class.java) { resolver.resolveStream(resolved) }
    }

    @Test
    fun prefetchFillsLookupForNextSong() {
        resolver.prefetch(ID)
        resolver.resolve(spec(ID))
        assertEquals(listOf(ID), lookups)
    }

    @Test
    fun downloadedSongSkipsCacheAndLookup() {
        val file = File(downloads, "$ID.m4a").apply { writeBytes(ByteArray(8)) }
        resolver.prefetch(ID)
        assertEquals(Uri.fromFile(file), resolver.resolve(spec(ID)).uri)
        assertEquals(emptyList<String>(), lookups)
    }

    @Test
    fun passesRememberedTrackToLookup() {
        val track = Track(ID, "Alunissons", "Nekfeu", null, null, 279)
        resolver.remember(listOf(track, track.copy(id = OTHER_ID)))
        resolver.resolve(spec(ID))
        assertEquals(listOf(track), seenTracks)
    }

    @Test
    fun forgetsTracksOutsideTheQueue() {
        resolver.remember(listOf(Track(ID, "Alunissons", "Nekfeu", null, null, 279)))
        resolver.remember(listOf(Track(OTHER_ID, "Cheum", "Nekfeu", null, null, 197)))
        resolver.resolve(spec(ID))
        assertEquals(listOf<Track?>(null), seenTracks)
    }

    private fun cacheBytes(size: Int, length: Long = C.LENGTH_UNSET.toLong()) {
        cache.applyContentMetadataMutations(ID, ContentMetadataMutations().set("muzik-itag", 251L))
        val bytes = ByteArray(size) { it.toByte() }
        CacheWriter(CacheDataSource(cache, ByteArrayDataSource(bytes)), spec(ID).buildUpon().setKey(ID).setLength(length).build(), null, null).cache()
    }

    private fun spec(id: String, position: Long = 0) = DataSpec.Builder().setUri("muzik://track/$id").setPosition(position).build()

    private companion object {
        const val ID = "dQw4w9WgXcQ"
        const val OTHER_ID = "9XOy4j6yOA4"
    }
}
