package app.muzik.data

import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.ServiceList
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
import org.schabi.newpipe.extractor.stream.StreamType
import java.text.Normalizer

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
private const val MAX_ALTERNATE_TRIES = 6
private const val MAX_CACHED_ALTERNATES = 256
private const val ALBUM_SEARCH = "Eg-KAQwIABAAGAEgACgAMABqChAEEAUQAxAKEAk="
private const val MAX_PREMIUM_ALBUMS = 2
private val YEAR = Regex("\\d{4}")

internal data class AlbumHit(val album: MusicCollection, val premium: Boolean)

/** Whole albums can be YouTube Music Premium only; play a matching public upload instead. */
private val ALTERNATE_REJECTS = setOf(
    "slowed", "reverb", "nightcore", "sped", "hour", "hours", "live", "cover", "covers",
    "remix", "instrumental", "karaoke", "reaction", "concert", "festival", "tour", "fancam",
)
private const val MAX_ALTERNATE_DRIFT = 60L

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

private fun alternateQuery(track: Track): String =
    listOf(track.artist.takeUnless { it.isBlank() || it == "Unknown artist" }, track.title)
        .filterNotNull().joinToString(" ")

private fun videoSearch(query: String): List<StreamInfoItem> {
    val service = ServiceList.YouTube
    return SearchInfo.getInfo(service, service.searchQHFactory.fromQuery(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), ""))
        .relatedItems.filterIsInstance<StreamInfoItem>()
}

internal fun alternatePicks(track: Track, items: List<StreamInfoItem>): List<String> {
    val words = normalizedWords(track.title)
    if (words.isEmpty() || (words.size <= 2 && track.durationSeconds == 0L)) return emptyList()
    val artist = track.artist.takeUnless { it.isBlank() || it == "Unknown artist" }?.let(::normalizedWords)
    val rejects = ALTERNATE_REJECTS - words - (artist ?: emptySet())
    val wanted = track.durationSeconds
    data class Pick(
        val id: String,
        val verifiedArtist: Boolean,
        val fromArtist: Boolean,
        val version: Int,
        val views: Long,
        val diff: Long,
    )
    val priority = compareBy<Pick>({ !it.verifiedArtist }, { !it.fromArtist }, { it.version })
        .thenByDescending { it.views }
        .thenBy { it.diff }
    return items.mapNotNull item@{ item ->
        if (item.streamType == StreamType.LIVE_STREAM) return@item null
        val id = item.url?.toHttpUrlOrNull()?.queryParameter("v")?.takeIf { VIDEO_ID.matches(it) } ?: return@item null
        if (id == track.id) return@item null
        val name = normalizedWords(item.name)
        val channel = item.uploaderName.orEmpty()
        val uploader = normalizedWords(channel)
        val fromArtist = artist != null && (artist == uploader || artist == normalizedWords(channel.replace(ARTIST_AFFIX, "")))
        if (words.any { it !in name }) return@item null
        if (!fromArtist && artist?.any { it !in name && it !in uploader } == true) return@item null
        if ((name + uploader).any { it in rejects }) return@item null
        val duration = item.duration.coerceAtLeast(0)
        val diff = if (wanted > 0 && duration > 0) {
            val drift = kotlin.math.abs(duration - wanted)
            if (drift > MAX_ALTERNATE_DRIFT || duration !in wanted * 7 / 10..wanted * 14 / 10) return@item null
            drift
        } else {
            Long.MAX_VALUE
        }
        val version = when {
            "audio" in name -> 0
            "lyric" in name || "lyrics" in name -> 1
            "paroles" in name -> 2
            else -> 3
        }
        Pick(id, fromArtist && item.isUploaderVerified, fromArtist, version, item.viewCount.coerceAtLeast(0), diff)
    }.sortedWith(priority).take(MAX_ALTERNATE_TRIES).map { it.id }
}

private fun normalizedWords(value: String): Set<String> = Normalizer.normalize(value, Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "").lowercase().split(Regex("[^\\p{L}\\p{N}]+"))
    .filter { it.isNotBlank() }.toSet()

private fun bestImage(images: List<Image>): String? =
    images.maxByOrNull { it.width * it.height }?.url?.takeIf { it.startsWith("https://") }

internal fun trustedArtworkUrl(value: String?): String? {
    val url = value?.toHttpUrlOrNull() ?: return null
    if (!url.isHttps || url.port != 443 || url.username.isNotEmpty() || url.password.isNotEmpty()) return null
    return url.toString().takeIf {
        url.host.endsWith(".ytimg.com") || url.host in SIZED_ARTWORK_HOSTS
    }
}

private val SIZED_ARTWORK_HOSTS = setOf("lh3.googleusercontent.com", "yt3.googleusercontent.com", "yt3.ggpht.com")
private val SIZED_ARTWORK = Regex("=w(\\d{1,5})-h(\\d{1,5})([-a-z0-9]*)$")
private val SQUARE_ARTWORK = Regex("=s(\\d{1,5})([-a-z0-9]*)$")
private val ARTWORK_SIZES = listOf(226, 544, 1200)
private val VIDEO_ARTWORK = Regex("/vi/([^/]+)/(maxresdefault|hq720|sddefault|hqdefault|mqdefault|default)\\.jpg")

private fun isSquareCover(url: String): Boolean {
    val parsed = url.toHttpUrlOrNull() ?: return false
    if (parsed.host !in SIZED_ARTWORK_HOSTS) return false
    val size = SIZED_ARTWORK.find(parsed.encodedPath)?.groupValues
    return size?.let { it[1] == it[2] } ?: SQUARE_ARTWORK.containsMatchIn(parsed.encodedPath)
}

private fun videoArtwork(url: HttpUrl): MatchResult? =
    VIDEO_ARTWORK.matchEntire(url.encodedPath)?.takeIf {
        url.host == "i.ytimg.com" && VIDEO_ID.matches(it.groupValues[1])
    }

private fun resizedArtworkPath(path: String, size: Int): String {
    SIZED_ARTWORK.find(path)?.let { match ->
        val (width, height, flags) = match.destructured
        val scaledHeight = (size.toLong() * height.toLong() / width.toLong().coerceAtLeast(1)).coerceIn(1L, size * 4L)
        return path.replaceRange(match.range, "=w$size-h$scaledHeight$flags")
    }
    return SQUARE_ARTWORK.find(path)?.let { path.replaceRange(it.range, "=s$size${it.groupValues[2]}") } ?: path
}

fun artworkCandidates(url: String?, px: Int): List<String> {
    if (url == null) return emptyList()
    val parsed = trustedArtworkUrl(url)?.toHttpUrlOrNull() ?: return listOf(url)
    if (parsed.host in SIZED_ARTWORK_HOSTS) {
        val size = ARTWORK_SIZES.firstOrNull { it >= px } ?: ARTWORK_SIZES.last()
        val path = parsed.encodedPath
        val resizedUrls = ARTWORK_SIZES.asReversed().filter { it <= size }.map {
            val resized = resizedArtworkPath(path, it)
            if (resized == path) url else parsed.newBuilder().encodedPath(resized).build().toString()
        }
        return (resizedUrls + url).distinct()
    }
    val id = videoArtwork(parsed)?.groupValues?.get(1) ?: return listOf(url)
    val variants = buildList {
        if (px > 360) addAll(listOf("maxresdefault", "hq720"))
        if (px > 268) add("sddefault")
        add("hqdefault")
    }
    return (variants.map { "https://i.ytimg.com/vi/$id/$it.jpg" } + url).distinct()
}

data class ArtworkCrop(val left: Float = 0f, val top: Float = 0f, val right: Float = 1f, val bottom: Float = 1f)

fun artworkCrop(url: String): ArtworkCrop {
    val parsed = trustedArtworkUrl(url)?.toHttpUrlOrNull() ?: return ArtworkCrop()
    if (parsed.queryParameter("sqp") != null) return ArtworkCrop()
    return when (videoArtwork(parsed)?.groupValues?.get(2)) {
        "sddefault" -> ArtworkCrop(top = 60f / 480, bottom = 420f / 480)
        "hqdefault" -> ArtworkCrop(top = 46f / 360, bottom = 314f / 360)
        else -> ArtworkCrop()
    }
}

fun isVideoFrame(url: String): Boolean = trustedArtworkUrl(url)?.toHttpUrlOrNull()?.let(::videoArtwork) != null

fun artworkUrl(url: String?, px: Int): String? =
    if (url?.toHttpUrlOrNull()?.host in SIZED_ARTWORK_HOSTS) artworkCandidates(url, px).firstOrNull() else url

internal fun mediaArtworkUrl(url: String?, px: Int): String? {
    val parsed = trustedArtworkUrl(url)?.toHttpUrlOrNull() ?: return null
    val artwork = videoArtwork(parsed) ?: return artworkUrl(url, px)
    val (id, variant) = artwork.destructured
    return when (variant) {
        "maxresdefault", "hq720", "sddefault" -> url
        else -> "https://i.ytimg.com/vi/$id/hqdefault.jpg"
    }
}

private fun queryParam(url: String, name: String): String? = url.toUri().getQueryParameter(name)

fun channelId(url: String?): String? =
    url?.substringAfter("/channel/", "")?.substringBefore('/')?.substringBefore('?')?.takeIf { CHANNEL_ID.matches(it) }

internal fun albumResults(json: String): List<AlbumHit> =
    Json.parseToJsonElement(json).find("musicResponsiveListItemRenderer").filterIsInstance<JsonObject>().mapNotNull { item ->
        val page = item.path("navigationEndpoint", "browseEndpoint", "browseEndpointContextSupportedConfigs",
            "browseEndpointContextMusicConfig", "pageType")?.jsonPrimitive?.contentOrNull
        if (page != "MUSIC_PAGE_TYPE_ALBUM") return@mapNotNull null
        val id = item.find("playlistId").firstNotNullOfOrNull { value ->
            (value as? JsonPrimitive)?.contentOrNull?.takeIf { it.startsWith("OLAK5uy_") && LIST_ID.matches(it) }
        } ?: return@mapNotNull null
        val columns = (item["flexColumns"] as? JsonArray).orEmpty().map {
            (it as? JsonObject)?.path("musicResponsiveListItemFlexColumnRenderer") as? JsonObject
        }
        val title = columns.getOrNull(0)?.runs("text").orEmpty().ifBlank { return@mapNotNull null }
        val artist = columns.getOrNull(1)?.runs("text").orEmpty().split(" • ").drop(1).dropLastWhile { YEAR.matches(it) }
        val cover = (item.path("thumbnail", "musicThumbnailRenderer", "thumbnail", "thumbnails") as? JsonArray)
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
        val play = item.path("overlay", "musicItemThumbnailOverlayRenderer", "content", "musicPlayButtonRenderer",
            "playNavigationEndpoint", "watchPlaylistEndpoint")
        AlbumHit(MusicCollection(id, CollectionKind.ALBUM, title, artist.joinToString(" · "), trustedArtworkUrl(cover)), play == null)
    }.distinctBy { it.album.id }

internal fun namesSong(query: String, track: Track): Boolean {
    val wanted = normalizedWords(query) - normalizedWords(track.artist)
    return wanted.isNotEmpty() && normalizedWords(track.title).containsAll(wanted)
}

internal fun newReleases(releases: List<MusicCollection>, known: Set<String>?, year: Int): List<MusicCollection> =
    if (known == null) emptyList()
    else releases.filter { it.id !in known && (YEAR.findAll(it.subtitle.substringAfter(" · ")).lastOrNull()?.value?.toInt() ?: year) >= year - 1 }

internal fun artistAlbums(json: String, artist: String): List<MusicCollection> {
    val items = Json.parseToJsonElement(json).find("musicTwoRowItemRenderer").filterIsInstance<JsonObject>()
    return items.mapNotNull { item ->
        val id = item.path("thumbnailOverlay", "musicItemThumbnailOverlayRenderer", "content", "musicPlayButtonRenderer",
            "playNavigationEndpoint", "watchPlaylistEndpoint", "playlistId")?.jsonPrimitive?.contentOrNull
        if (id == null || !id.startsWith("OLAK5uy_") || !LIST_ID.matches(id)) return@mapNotNull null
        val title = item.runs("title").ifBlank { return@mapNotNull null }
        val cover = (item.path("thumbnailRenderer", "musicThumbnailRenderer", "thumbnail", "thumbnails") as? JsonArray)
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
        MusicCollection(id, CollectionKind.ALBUM, title, listOf(artist, item.runs("subtitle").replace(" • ", " · ")).filter { it.isNotBlank() }.joinToString(" · "), trustedArtworkUrl(cover))
    }.distinctBy { it.id }
}

private fun JsonElement.find(name: String): List<JsonElement> = when (this) {
    is JsonObject -> flatMap { (key, value) -> if (key == name) listOf(value) else value.find(name) }
    is JsonArray -> flatMap { it.find(name) }
    else -> emptyList()
}

private fun JsonObject.path(vararg keys: String): JsonElement? =
    keys.fold<String, JsonElement?>(this) { element, key -> (element as? JsonObject)?.get(key) }

private fun JsonObject.runs(key: String): String =
    (path(key, "runs") as? JsonArray).orEmpty().joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull.orEmpty() }

private fun ChannelInfoItem.toArtist(): Artist? = channelId(url)?.let { Artist(it, name, bestImage(thumbnails)) }

private fun StreamInfoItem.toTrack(album: String?): Track? {
    val id = queryParam(url, "v") ?: return null
    if (!VIDEO_ID.matches(id)) return null
    return Track(id, name, uploaderName.orEmpty().removeSuffix(" - Topic").ifBlank { "Unknown artist" }, album, bestImage(thumbnails), duration.coerceAtLeast(0))
}

private fun PlaylistInfoItem.toCollection(kind: CollectionKind): MusicCollection? {
    val id = queryParam(url, "list") ?: return null
    if (!LIST_ID.matches(id)) return null
    val owner = uploaderName.orEmpty()
    val subtitle = if (streamCount > 0) "$owner · $streamCount ${if (streamCount == 1L) "song" else "songs"}" else owner
    return MusicCollection(id, kind, name, subtitle.trim(' ', '·'), bestImage(thumbnails))
}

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
