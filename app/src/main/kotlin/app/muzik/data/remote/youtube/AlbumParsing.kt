package app.muzik.data.remote.youtube

import androidx.core.net.toUri
import app.muzik.data.artwork.trustedArtworkUrl
import app.muzik.data.model.Artist
import app.muzik.data.model.CollectionKind
import app.muzik.data.model.LIST_ID
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.model.matches
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.text.Normalizer

private val YEAR = Regex("\\d{4}")

internal data class AlbumHit(val album: MusicCollection, val premium: Boolean)

internal fun normalizedWords(value: String): Set<String> = Normalizer.normalize(value, Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "").lowercase().split(Regex("[^\\p{L}\\p{N}]+"))
    .filter { it.isNotBlank() }.toSet()

private fun bestImage(images: List<Image>): String? =
    images.maxByOrNull { it.width * it.height }?.url?.takeIf { it.startsWith("https://") }

private fun queryParam(url: String, name: String): String? = url.toUri().getQueryParameter(name)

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

internal fun ChannelInfoItem.toArtist(): Artist? = channelId(url)?.let { Artist(it, name, bestImage(thumbnails)) }

internal fun StreamInfoItem.toTrack(album: String?): Track? {
    val id = queryParam(url, "v") ?: return null
    if (!VIDEO_ID.matches(id)) return null
    return Track(id, name, uploaderName.orEmpty().removeSuffix(" - Topic").ifBlank { "Unknown artist" }, album, bestImage(thumbnails), duration.coerceAtLeast(0))
}

internal fun PlaylistInfoItem.toCollection(kind: CollectionKind): MusicCollection? {
    val id = queryParam(url, "list") ?: return null
    if (!LIST_ID.matches(id)) return null
    val owner = uploaderName.orEmpty()
    val subtitle = if (streamCount > 0) "$owner · $streamCount ${if (streamCount == 1L) "song" else "songs"}" else owner
    return MusicCollection(id, kind, name, subtitle.trim(' ', '·'), bestImage(thumbnails))
}
