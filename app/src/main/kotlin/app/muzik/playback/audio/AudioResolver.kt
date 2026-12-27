package app.muzik.playback.audio

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.ContentMetadataMutations
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.remote.youtube.AudioSource
import app.muzik.data.remote.youtube.YouTube
import app.muzik.download.fetch.ALTERNATE_SUFFIX
import app.muzik.playback.queue.SCHEME
import app.muzik.playback.queue.source
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

internal class AudioLookupException(cause: Throwable) : IOException("Could not resolve audio.", cause)

private const val AUDIO_CACHE_BYTES = 256L * 1024 * 1024
private const val ITAG_KEY = "muzik-itag"
private const val VIDEO_KEY = "muzik-video"

@OptIn(UnstableApi::class)
fun openAudioCache(context: Context): Cache =
    SimpleCache(File(context.cacheDir, "audio"), LeastRecentlyUsedCacheEvictor(AUDIO_CACHE_BYTES), StandaloneDatabaseProvider(context))

/** Resolves on the device, so YouTube sees the listener's own IP address. */
@OptIn(UnstableApi::class)
class AudioResolver(
    private val downloadFile: (String) -> File,
    openCache: () -> Cache,
    private val lookup: (String, Track?) -> AudioSource = { id, track ->
        if (track == null) YouTube.audio(id, m4aOnly = false) else YouTube.audio(track, m4aOnly = false)
    },
) {
    val cache by lazy(openCache)
    private val sources = ConcurrentHashMap<String, AudioSource>()
    private val pending = ConcurrentHashMap<String, Any>()
    private val tracks = ConcurrentHashMap<String, Track>()

    private val alternatives = ConcurrentHashMap.newKeySet<String>()

    internal fun isAlternative(id: String) = id in alternatives

    /** The service reports its queue, so the lookup can search for premium-only tracks by title. */
    fun remember(tracks: List<Track>) {
        val ids = tracks.map { it.id }.toHashSet()
        this.tracks.keys.retainAll(ids)
        alternatives.retainAll(ids)
        for (track in tracks) this.tracks[track.id] = track
    }

    fun resolve(spec: DataSpec): DataSpec {
        if (spec.uri.scheme != SCHEME) return spec
        val id = idOf(spec)
        val file = downloadFile(id)
        if (file.exists()) {
            if (file.name.endsWith(ALTERNATE_SUFFIX)) alternatives.add(id) else alternatives.remove(id)
            return spec.withUri(Uri.fromFile(file))
        }
        if (!cached(id, spec.position, spec.length)) {
            val source = source(id)
            if (cachedItag(id) != source.itag.toLong() || cachedVideo(id) != source.videoId) {
                cache.removeResource(id)
                cache.applyContentMetadataMutations(
                    id,
                    ContentMetadataMutations().set(ITAG_KEY, source.itag.toLong()).set(VIDEO_KEY, source.videoId),
                )
            }
        }
        val video = cachedVideo(id).orEmpty()
        if (video != id && VIDEO_ID.matches(video)) alternatives.add(id) else alternatives.remove(id)
        return spec.buildUpon().setKey(id).build()
    }

    fun resolveStream(spec: DataSpec): DataSpec {
        if (spec.uri.scheme != SCHEME) return spec
        val id = idOf(spec)
        val source = source(id)
        if (cachedItag(id) != source.itag.toLong() || cachedVideo(id) != source.videoId) {
            throw IOException("Cached audio is from another upload.")
        }
        return spec.withUri(source.url.toUri())
    }

    fun prefetch(id: String) {
        try {
            if (VIDEO_ID.matches(id) && !downloadFile(id).exists() && !cached(id, 0, C.LENGTH_UNSET.toLong())) source(id)
        } catch (_: Exception) {
        }
    }

    fun forget() = sources.clear()

    private fun fresh(id: String) = sources[id]?.takeIf { it.expiresAt > System.currentTimeMillis() }

    private fun source(id: String): AudioSource {
        fresh(id)?.let { return it }
        val lock = pending.computeIfAbsent(id) { Any() }
        try {
            synchronized(lock) {
                fresh(id)?.let { return it }
                val source = try {
                    lookup(id, tracks[id])
                } catch (cause: Exception) {
                    throw AudioLookupException(cause)
                }
                sources[id] = source
                return source
            }
        } finally {
            pending.remove(id, lock)
        }
    }

    private fun idOf(spec: DataSpec) = spec.uri.lastPathSegment?.takeIf { VIDEO_ID.matches(it) } ?: throw IllegalArgumentException("Invalid track.")

    private fun cachedItag(id: String) = cache.getContentMetadata(id).get(ITAG_KEY, C.INDEX_UNSET.toLong())

    private fun cachedVideo(id: String) = cache.getContentMetadata(id).get(VIDEO_KEY, "")

    private fun cached(id: String, position: Long, length: Long): Boolean {
        val total = ContentMetadata.getContentLength(cache.getContentMetadata(id))
        if (total == C.LENGTH_UNSET.toLong()) return false
        val size = if (length == C.LENGTH_UNSET.toLong()) total - position else length
        return size > 0 && cache.isCached(id, position, size)
    }
}
