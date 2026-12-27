package app.muzik.data.transfer

import app.muzik.data.model.ImportMatch
import app.muzik.data.model.ImportReview
import app.muzik.data.model.LIST_ID
import app.muzik.data.model.SongQuery
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.model.matches
import app.muzik.data.remote.youtube.YouTube
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.buffer
import okio.source
import java.io.InputStream

internal const val MAX_IMPORT_TRACKS = 1000
private const val SPOTIFY_PUBLIC_TRACKS = 100
private val SPOTIFY_ID = Regex("^[A-Za-z0-9]{22}$")
private val words = Regex("[^\\p{L}\\p{N}]+")
private val spotifyDataScript = Regex("""<script\b[^>]*\sid=["']__NEXT_DATA__["'][^>]*>""")

internal sealed interface PlaylistLink {
    data class YouTube(val id: String) : PlaylistLink
    data class Spotify(val id: String) : PlaylistLink
}

internal data class ImportSource(val name: String, val songs: List<SongQuery>, val notice: String? = null)

internal data class ImportProgress(val name: String, val done: Int, val total: Int, val found: List<Track>)

internal fun parsePlaylistLink(text: String): PlaylistLink? {
    if (text.length > 2048) return null
    val url = text.trim().toHttpUrlOrNull() ?: return null
    if (!url.isHttps || url.port != 443 || url.username.isNotEmpty() || url.password.isNotEmpty()) return null
    return when (url.host) {
        "youtube.com", "www.youtube.com", "music.youtube.com", "m.youtube.com" -> {
            if (url.encodedPath !in setOf("/playlist", "/watch")) return null
            url.queryParameter("list")?.takeIf(LIST_ID::matches)?.let { PlaylistLink.YouTube(it) }
        }
        "youtu.be" -> url.queryParameter("list")?.takeIf(LIST_ID::matches)?.let { PlaylistLink.YouTube(it) }
        "open.spotify.com" -> {
            val path = url.pathSegments.dropWhile { it.startsWith("intl-") }
            if (path.size != 2 || path.first() != "playlist") return null
            path.last().takeIf(SPOTIFY_ID::matches)?.let { PlaylistLink.Spotify(it) }
        }
        else -> null
    }
}

internal fun InputStream.readPlaylistCsv(): ImportSource = source().buffer().use { input ->
    require(!input.request(1024 * 1024L + 1))
    parsePlaylistCsv(input.readUtf8().removePrefix("\uFEFF"))
}

internal fun parsePlaylistCsv(text: String): ImportSource {
    val rows = csvRows(text)
    val headers = rows.firstOrNull()?.map { it.trim().lowercase() }.orEmpty()
    val title = headers.indexOf("title")
    val artist = headers.indexOf("artist")
    require(title >= 0 && artist >= 0)
    val songs = rows.drop(1).map { row ->
        SongQuery(row.getOrNull(title).orEmpty().trim().take(500), row.getOrNull(artist).orEmpty().trim().take(500))
    }
    require(songs.isNotEmpty())
    return ImportSource("Imported playlist", songs)
}

private fun csvRows(text: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    val fields = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var quoteEnded = false
    var index = 0

    fun endField() {
        require(fields.size < 100)
        fields += field.toString()
        field.clear()
        quoteEnded = false
    }

    fun endRow() {
        endField()
        if (fields.any(String::isNotBlank)) {
            require(rows.size <= MAX_IMPORT_TRACKS)
            rows += fields.toList()
        }
        fields.clear()
    }

    while (index < text.length) {
        val char = text[index++]
        when {
            quoted && char == '"' && text.getOrNull(index) == '"' -> {
                field.append('"')
                index++
            }
            quoted && char == '"' -> {
                quoted = false
                quoteEnded = true
            }
            quoted -> field.append(char)
            char == ',' -> endField()
            char == '\n' || char == '\r' -> {
                if (char == '\r' && text.getOrNull(index) == '\n') index++
                endRow()
            }
            char == '"' && field.isEmpty() && !quoteEnded -> quoted = true
            else -> {
                require(!quoteEnded && char != '"')
                field.append(char)
            }
        }
    }
    require(!quoted)
    if (field.isNotEmpty() || fields.isNotEmpty() || quoteEnded) endRow()
    return rows
}

@Serializable
private data class SpotifyPage(val props: Props) {
    @Serializable data class Props(val pageProps: PageProps)
    @Serializable data class PageProps(val state: State)
    @Serializable data class State(val data: Data)
    @Serializable data class Data(val entity: Entity)
    @Serializable data class Entity(val uri: String, val title: String, val trackList: List<Song>)
    @Serializable data class Song(val title: String = "", val subtitle: String = "")
}

@OptIn(ExperimentalSerializationApi::class)
private val spotifyJson = Json {
    ignoreUnknownKeys = true
    maxNestingDepth = 32
}

internal fun parseSpotifyPlaylist(html: String, id: String): ImportSource {
    val start = requireNotNull(spotifyDataScript.find(html)).range.last + 1
    val end = html.indexOf("</script>", start)
    require(end >= start)
    val script = html.substring(start, end)
    val playlist = spotifyJson.decodeFromString<SpotifyPage>(script).props.pageProps.state.data.entity
    require(playlist.uri == "spotify:playlist:$id" && playlist.trackList.isNotEmpty())
    val tracks = playlist.trackList.take(SPOTIFY_PUBLIC_TRACKS).map {
        SongQuery(it.title.trim().take(500), it.subtitle.trim().take(500))
    }
    val notice = if (tracks.size == SPOTIFY_PUBLIC_TRACKS) "Spotify’s public preview can show at most 100 songs." else null
    return ImportSource(playlist.title, tracks, notice)
}

internal suspend fun readSpotifyPlaylist(http: OkHttpClient, id: String): ImportSource = withContext(Dispatchers.IO) {
    require(SPOTIFY_ID.matches(id))
    val request = Request.Builder()
        .url("https://open.spotify.com/embed/playlist/$id")
        .header("User-Agent", YouTube.USER_AGENT)
        .build()
    http.newBuilder().followRedirects(false).build().newCall(request).execute().use { response ->
        check(response.isSuccessful)
        val body = response.body.source()
        require(!body.request(2 * 1024 * 1024L + 1))
        parseSpotifyPlaylist(body.readUtf8(), id)
    }
}

private fun String.normalized() = lowercase().replace(words, " ").trim()

internal fun matchImportSong(song: SongQuery, candidates: List<Track>): Track? {
    val title = song.title.normalized()
    val artist = song.artist.substringBefore(',').normalized()
    if (title.isEmpty() || artist.isEmpty()) return null
    return candidates.asSequence().filter { VIDEO_ID.matches(it.id) }.mapNotNull { track ->
        val candidate = track.title.normalized()
        val sameArtist = " ${track.artist.normalized()} ".contains(" $artist ")
        val score = when {
            candidate == title && sameArtist -> 2
            sameArtist && " $candidate ".contains(" $title ") -> 1
            else -> return@mapNotNull null
        }
        track to score
    }.maxByOrNull { it.second }?.first
}

internal suspend fun matchImport(
    source: ImportSource,
    progress: (ImportProgress) -> Unit = {},
    search: suspend (String) -> List<Track>,
): ImportReview {
    val matches = linkedMapOf<SongQuery, ImportMatch>()
    val songs = source.songs.distinct()
    progress(ImportProgress(source.name, 0, songs.size, emptyList()))
    for (batch in songs.chunked(4)) {
        val results = coroutineScope {
            batch.map { song ->
                async {
                    val match = try {
                        val track = if (song.title.isBlank() || song.artist.isBlank()) null
                        else matchImportSong(song, search("${song.title} ${song.artist}"))
                        ImportMatch(song, track)
                    } catch (cause: CancellationException) {
                        throw cause
                    } catch (_: Exception) {
                        ImportMatch(song, null, searchFailed = true)
                    }
                    song to match
                }
            }.awaitAll()
        }
        matches.putAll(results)
        progress(ImportProgress(source.name, matches.size, songs.size, matches.values.mapNotNull { it.track }))
    }
    return ImportReview(source.name, source.songs.map(matches::getValue), source.notice)
}
