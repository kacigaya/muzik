package app.muzik.data.remote.youtube

import androidx.core.net.toUri
import app.muzik.data.artwork.isSquareCover
import app.muzik.data.artwork.trustedArtworkUrl
import app.muzik.data.model.Artist
import app.muzik.data.model.CHANNEL_ID
import app.muzik.data.model.CollectionKind
import app.muzik.data.model.ImportMatch
import app.muzik.data.model.ImportReview
import app.muzik.data.model.LIST_ID
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.SongQuery
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.model.matches
import app.muzik.data.model.toArtist
import app.muzik.data.model.toCollection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import org.schabi.newpipe.extractor.exceptions.YoutubeMusicPremiumContentException
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

data class SearchResults(
    val songs: List<Track>,
    val albums: List<MusicCollection>,
    val playlists: List<MusicCollection>,
    val artists: List<Artist> = emptyList(),
)

data class ArtistPage(val songs: List<Track>, val albums: List<MusicCollection>)

data class AudioSource(val url: String, val expiresAt: Long, val itag: Int, val videoId: String)

private const val MAX_COLLECTION_TRACKS = 1000
internal const val MAX_RADIO_TRACKS = 50
internal const val MAX_RADIO_PAGES = 2
private const val MAX_CACHED_COVERS = 512
internal val ARTIST_AFFIX = Regex("^Official |(?: - (?:Topic|Official|Officiel)| (?:Official|Officiel|Music)|VEVO)+$", RegexOption.IGNORE_CASE)

private const val MAX_CACHED_ALTERNATES = 256
private const val ALBUM_SEARCH = "Eg-KAQwIABAAGAEgACgAMABqChAEEAUQAxAKEAk="
private const val MAX_PREMIUM_ALBUMS = 2

object YouTube {
    const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
    val mediaUserAgent: String get() = YoutubeParsingHelper.getVisionOsUserAgent(null)
    private val covers = LinkedHashMap<String, String>()
    private val alternates = LinkedHashMap<String, List<String>>()

    fun init(client: OkHttpClient) = NewPipe.init(OkHttpDownloader(client))

    suspend fun search(query: String): SearchResults = coroutineScope {
        val songs = async { searchSongs(query) }
        val albums = async { albumHits(query) }
        val playlists = async { searchItems(query, YoutubeSearchQueryHandlerFactory.MUSIC_PLAYLISTS) }
        val artists = async { searchArtists(query) }
        val hits = albums.await()
        SearchResults(
            (premiumSongs(query, hits) + songs.await()).distinctBy { it.id },
            hits.map { it.album },
            playlists.await().filterIsInstance<PlaylistInfoItem>().mapNotNull { it.toCollection(CollectionKind.PLAYLIST) },
            artists.await(),
        )
    }

    suspend fun artist(artist: Artist): ArtistPage = coroutineScope {
        require(CHANNEL_ID.matches(artist.id)) { "Invalid artist." }
        val songs = async { searchItems(artist.name, YoutubeSearchQueryHandlerFactory.MUSIC_SONGS) }
        val albums = async {
            try {
                releases(artist)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                emptyList()
            }.ifEmpty {
                searchItems(artist.name, YoutubeSearchQueryHandlerFactory.MUSIC_ALBUMS).filterIsInstance<PlaylistInfoItem>()
                    .filter { channelId(it.uploaderUrl) == artist.id }.mapNotNull { it.toCollection(CollectionKind.ALBUM) }
            }
        }
        ArtistPage(
            songs.await().filterIsInstance<StreamInfoItem>().filter { channelId(it.uploaderUrl) == artist.id }
                .mapNotNull { it.toTrack(null) }.also(::rememberCovers),
            albums.await(),
        )
    }

    suspend fun releases(artist: Artist): List<MusicCollection> = withContext(Dispatchers.IO) {
        require(CHANNEL_ID.matches(artist.id)) { "Invalid artist." }
        artistAlbums(musicApi("browse") { put("browseId", artist.id) }, artist.name)
    }

    /** NewPipe drops premium-only albums from search, so Muzik reads the album results itself. */
    private suspend fun albumHits(query: String): List<AlbumHit> = withContext(Dispatchers.IO) {
        albumResults(musicApi("search") { put("query", query); put("params", ALBUM_SEARCH) })
    }

    /** Song search hides premium-only songs, so take the songs named in the query from premium albums. */
    private suspend fun premiumSongs(query: String, hits: List<AlbumHit>): List<Track> = coroutineScope {
        hits.filter { it.premium }.take(MAX_PREMIUM_ALBUMS).map { hit ->
            async {
                try {
                    tracks(hit.album)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    emptyList()
                }
            }
        }.awaitAll().flatten().filter { namesSong(query, it) }
    }

    private fun musicApi(endpoint: String, fields: JsonObjectBuilder.() -> Unit): String {
        val body = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", YoutubeParsingHelper.getYoutubeMusicClientVersion())
                    put("hl", "en")
                }
            }
            fields()
        }
        return YoutubeParsingHelper.getValidJsonResponseBody(
            NewPipe.getDownloader().postWithContentTypeJson(
                "https://music.youtube.com/youtubei/v1/$endpoint?prettyPrint=false",
                YoutubeParsingHelper.getYoutubeMusicHeaders(),
                body.toString().toByteArray(),
            ),
        )
    }

    suspend fun tracks(collection: MusicCollection): List<Track> = withContext(Dispatchers.IO) {
        val album = if (collection.kind == CollectionKind.ALBUM) collection.title else null
        val (items, _) = playlistItems(playlistInfo(collection.id))
        val cover = trustedArtworkUrl(collection.thumbnail).takeIf { album != null }
        items.mapNotNull { item ->
            item.toTrack(album)?.let { track -> cover?.let { track.copy(thumbnail = it) } ?: track }
        }.distinctBy { it.id }.also(::rememberCovers)
    }

    internal suspend fun importPlaylist(id: String): ImportReview = withContext(Dispatchers.IO) {
        val info = playlistInfo(id)
        val (items, limited) = playlistItems(info)
        require(items.isNotEmpty())
        val matches = items.map { item ->
            val track = item.toTrack(null)
            ImportMatch(SongQuery(track?.title ?: item.name, track?.artist ?: item.uploaderName.orEmpty()), track)
        }
        val notice = if (limited) "Only the first $MAX_COLLECTION_TRACKS songs are shown." else null
        ImportReview(info.name.ifBlank { "Imported playlist" }, matches, notice)
    }

    internal suspend fun searchSongs(query: String): List<Track> =
        searchItems(query, YoutubeSearchQueryHandlerFactory.MUSIC_SONGS).filterIsInstance<StreamInfoItem>()
            .mapNotNull { it.toTrack(null) }.also(::rememberCovers)

    @JvmName("searchAlbums")
    internal suspend fun searchAlbums(query: String): List<MusicCollection> = albumHits(query).map { it.album }

    internal suspend fun searchArtists(query: String): List<Artist> =
        searchItems(query, YoutubeSearchQueryHandlerFactory.MUSIC_ARTISTS).filterIsInstance<ChannelInfoItem>()
            .mapNotNull { it.toArtist() }

    private fun rememberCovers(tracks: List<Track>) = synchronized(covers) {
        for (track in tracks) {
            val cover = trustedArtworkUrl(track.thumbnail)?.takeIf(::isSquareCover) ?: continue
            covers[track.id] = cover
            if (covers.size > MAX_CACHED_COVERS) covers.remove(covers.keys.first())
        }
    }

    private fun playlistInfo(id: String): PlaylistInfo {
        require(LIST_ID.matches(id)) { "Invalid collection." }
        return PlaylistInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/playlist?list=$id")
    }

    private suspend fun playlistItems(info: PlaylistInfo): Pair<List<StreamInfoItem>, Boolean> {
        val service = ServiceList.YouTube
        val items = info.relatedItems.toMutableList()
        var page: Page? = info.nextPage
        while (page != null && items.size < MAX_COLLECTION_TRACKS) {
            currentCoroutineContext().ensureActive()
            val more = PlaylistInfo.getMoreItems(service, info.url, page)
            items += more.items
            page = more.nextPage
        }
        return items.take(MAX_COLLECTION_TRACKS) to (page != null || items.size > MAX_COLLECTION_TRACKS)
    }

    suspend fun suggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        ServiceList.YouTube.suggestionExtractor.suggestionList(query)
    }

    suspend fun radio(track: Track): List<Track> = withContext(Dispatchers.IO) {
        require(VIDEO_ID.matches(track.id)) { "Invalid video ID." }
        val info = PlaylistInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=${track.id}&list=RDAMVM${track.id}")
        val tracks = radioPages(track.id, info.relatedItems.mapNotNull { it.toTrack(null) }, info.nextPage) { page ->
            PlaylistInfo.getMoreItems(ServiceList.YouTube, info.url, page).let { more -> more.items.mapNotNull { it.toTrack(null) } to more.nextPage }
        }
        synchronized(covers) {
            tracks.map { song -> covers[song.id]?.let { song.copy(thumbnail = it) } ?: song }
        }
    }

    fun audio(id: String, m4aOnly: Boolean): AudioSource {
        require(VIDEO_ID.matches(id)) { "Invalid video ID." }
        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$id")
        val stream = bestAudio(info.audioStreams, m4aOnly) ?: error("No playable audio.")
        val expire = stream.content.toUri().getQueryParameter("expire")?.toLongOrNull()
        val expiresAt = minOf(System.currentTimeMillis() + 60 * 60_000, (expire ?: Long.MAX_VALUE / 1000) * 1000 - 60_000)
        return AudioSource(stream.content, expiresAt, stream.itag, id)
    }

    fun audio(track: Track, m4aOnly: Boolean): AudioSource = try {
        audio(track.id, m4aOnly)
    } catch (cause: YoutubeMusicPremiumContentException) {
        alternateAudio(track, m4aOnly, cause)
    }

    private fun alternateAudio(track: Track, m4aOnly: Boolean, cause: YoutubeMusicPremiumContentException): AudioSource {
        val ids = alternateIds(track) ?: throw cause
        for (id in ids) {
            try {
                val source = audio(id, m4aOnly)
                synchronized(alternates) { alternates[track.id] = listOf(id) + ids.filterNot { it == id } }
                return source
            } catch (_: ContentNotAvailableException) {
            } catch (_: IllegalStateException) {
            }
        }
        throw cause
    }

    private fun alternateIds(track: Track): List<String>? {
        synchronized(alternates) { alternates[track.id] }?.let { return it }
        val picks = try {
            alternatePicks(track, videoSearch(alternateQuery(track)))
        } catch (cause: SignInConfirmNotBotException) {
            throw cause
        } catch (cause: ReCaptchaException) {
            throw cause
        } catch (_: Exception) {
            null
        } ?: return null
        synchronized(alternates) {
            alternates[track.id] = picks
            if (alternates.size > MAX_CACHED_ALTERNATES) alternates.remove(alternates.keys.first())
        }
        return picks
    }

    private suspend fun searchItems(query: String, filter: String) = withContext(Dispatchers.IO) {
        val service = ServiceList.YouTube
        SearchInfo.getInfo(service, service.searchQHFactory.fromQuery(query, listOf(filter), "")).relatedItems
    }
}

fun bestAudio(streams: List<AudioStream>, m4aOnly: Boolean): AudioStream? = streams
    .filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.isUrl }
    .filter { !m4aOnly || it.format == MediaFormat.M4A }
    .filter { it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL }
    .maxByOrNull { it.averageBitrate }

internal suspend fun <P : Any> radioPages(seed: String, first: List<Track>, next: P?, load: suspend (P) -> Pair<List<Track>, P?>): List<Track> {
    val tracks = LinkedHashMap<String, Track>()
    fun add(items: List<Track>) = items.count { it.id != seed && tracks.putIfAbsent(it.id, it) == null }
    add(first)
    var page = next
    var loads = 0
    while (page != null && tracks.size < MAX_RADIO_TRACKS && loads++ < MAX_RADIO_PAGES) {
        currentCoroutineContext().ensureActive()
        val (items, following) = try {
            load(page)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            break
        }
        page = following.takeIf { add(items) > 0 }
    }
    return tracks.values.take(MAX_RADIO_TRACKS)
}

fun channelId(url: String?): String? =
    url?.substringAfter("/channel/", "")?.substringBefore('/')?.substringBefore('?')?.takeIf { CHANNEL_ID.matches(it) }

private class OkHttpDownloader(private val client: OkHttpClient) : Downloader() {
    override fun execute(request: Request): Response {
        val data = request.dataToSend()
        val body = data?.toRequestBody() ?: if (request.httpMethod() == "POST") ByteArray(0).toRequestBody() else null
        val builder = okhttp3.Request.Builder().url(request.url()).method(request.httpMethod(), body)
            .header("User-Agent", YouTube.USER_AGENT)
        for ((name, values) in request.headers()) {
            builder.removeHeader(name)
            values.forEach { builder.addHeader(name, it) }
        }
        client.newCall(builder.build()).execute().use { response ->
            if (response.code == 429) throw ReCaptchaException("YouTube asked for a CAPTCHA.", request.url())
            return Response(response.code, response.message, response.headers.toMultimap(), response.body.string(), response.request.url.toString())
        }
    }
}
