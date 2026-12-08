package app.muzik.playback

import android.net.Uri
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import app.muzik.data.AudioSource
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AudioResolverTest {
    @get:Rule val folder = TemporaryFolder()
    private lateinit var cache: SimpleCache
    private lateinit var downloads: File
    private val lookups = mutableListOf<String>()
    private lateinit var resolver: AudioResolver

    @Before
    fun setUp() {
        cache = SimpleCache(folder.newFolder("audio"), NoOpCacheEvictor(), StandaloneDatabaseProvider(RuntimeEnvironment.getApplication()))
        downloads = folder.newFolder("downloads")
        resolver = AudioResolver({ File(downloads, "$it.m4a") }, { cache }) {
            lookups += it
            AudioSource("https://rr1.googlevideo.com/videoplayback?id=$it", System.currentTimeMillis() + 60_000)
        }
    }

    @After
    fun tearDown() = cache.release()

    @Test
    fun streamsUnderVideoIdKeyAndReusesLookup() {
        val first = resolver.resolve(spec(ID))
        val second = resolver.resolve(spec(ID, position = 1_000))
        assertEquals("https://rr1.googlevideo.com/videoplayback?id=$ID", first.uri.toString())
        assertEquals(ID, first.key)
        assertEquals(ID, second.key)
        assertEquals(listOf(ID), lookups)
    }

    @Test
    fun playsCachedSongWithoutLookup() {
        val bytes = ByteArray(4_096) { it.toByte() }
        CacheWriter(CacheDataSource(cache, ByteArrayDataSource(bytes)), spec(ID).buildUpon().setKey(ID).build(), null, null).cache()
        val resolved = resolver.resolve(spec(ID, position = 1_024))
        resolver.prefetch(ID)
        assertEquals("muzik://track/$ID", resolved.uri.toString())
        assertEquals(ID, resolved.key)
        assertEquals(emptyList<String>(), lookups)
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

    private fun spec(id: String, position: Long = 0) = DataSpec.Builder().setUri("muzik://track/$id").setPosition(position).build()

    private companion object {
        const val ID = "dQw4w9WgXcQ"
    }
}
