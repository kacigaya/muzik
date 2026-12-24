package app.muzik.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import okio.buffer
import okio.source
import java.io.InputStream

internal const val BACKUP_VERSION = 3
private const val MAX_ARTIST_KEY = 200
private const val MAX_BACKUP_BYTES = 4L * 1024 * 1024
private const val MAX_JSON_ITEMS = 250_000

@OptIn(ExperimentalSerializationApi::class)
private val backupJson = Json {
    ignoreUnknownKeys = true
    maxNestingDepth = 16
}

@Serializable
data class LibraryBackup(
    val version: Int,
    val tracks: List<Track>,
    val likes: List<Like>,
    val playlists: List<BackupPlaylist>,
    val follows: List<MusicCollection>,
    val plays: List<BackupPlay>,
    val hidden: List<Hidden> = emptyList(),
)

@Serializable
data class BackupPlaylist(val name: String, val trackIds: List<String>)

@Serializable
data class BackupPlay(val trackId: String, val playedAt: Long, val skipped: Boolean = false, val source: PlaySource? = null)

internal data class DecodedBackup(val library: LibraryBackup, val skipped: Int)

internal fun LibraryBackup.encode(): ByteArray = backupJson.encodeToString(this).let { text ->
    requireBoundedJson(text)
    text.encodeToByteArray().also { require(it.size <= MAX_BACKUP_BYTES) }
}

internal fun InputStream.decodeBackup(): DecodedBackup = source().buffer().use { input ->
    require(!input.request(MAX_BACKUP_BYTES + 1))
    decodeBackup(input.readUtf8())
}

internal fun decodeBackup(text: String): DecodedBackup {
    requireBoundedJson(text)
    val root = backupJson.parseToJsonElement(text) as? JsonObject ?: throw IllegalArgumentException()
    val version = root["version"] as? JsonPrimitive
    require(version != null && !version.isString && version.intOrNull in 1..BACKUP_VERSION)
    val sections = listOfNotNull("tracks", "likes", "playlists", "follows", "plays", "hidden".takeIf { it in root })
    val tracks = root.readRows<Track>("tracks")
        .filter { VIDEO_ID.matches(it.id) && it.title.isNotBlank() && it.durationSeconds in 0..Long.MAX_VALUE / 1000 }
        .distinctBy { it.id }
        .map { it.copy(thumbnail = trustedArtworkUrl(it.thumbnail)) }
    val ids = tracks.mapTo(HashSet()) { it.id }
    val likes = root.readRows<Like>("likes").filter { it.trackId in ids && it.likedAt >= 0 }.distinctBy { it.trackId }
    val playlistRows = root.readRows<BackupPlaylist>("playlists").filter { it.name.isNotBlank() }
    val playlists = playlistRows.map {
        it.copy(trackIds = it.trackIds.filter(ids::contains).distinct())
    }
    val follows = root.readRows<MusicCollection>("follows")
        .filter { (if (it.kind == CollectionKind.ARTIST) CHANNEL_ID else LIST_ID).matches(it.id) && it.title.isNotBlank() }
        .distinctBy { it.id }
        .map { it.copy(thumbnail = trustedArtworkUrl(it.thumbnail)) }
    val plays = root.readRows<BackupPlay>("plays").filter { it.trackId in ids && it.playedAt >= 0 }
    val hidden = (if ("hidden" in sections) root.readRows<Hidden>("hidden") else emptyList())
        .filter { it.title.isNotBlank() && it.hiddenAt >= 0 && it.validKey() }
        .distinctBy { it.kind to it.key }
        .map { it.copy(thumbnail = trustedArtworkUrl(it.thumbnail)) }
    val library = LibraryBackup(BACKUP_VERSION, tracks, likes, playlists, follows, plays, hidden)
    val totalRows = sections.sumOf { (root.getValue(it) as JsonArray).size }
    val skippedSongs = playlistRows.sumOf { it.trackIds.size } - playlists.sumOf { it.trackIds.size }
    return DecodedBackup(library, totalRows - tracks.size - likes.size - playlists.size - follows.size - plays.size - hidden.size + skippedSongs)
}

private fun Hidden.validKey() = when (kind) {
    HiddenKind.TRACK -> VIDEO_ID.matches(key)
    HiddenKind.ARTIST -> key.isNotBlank() && key.length <= MAX_ARTIST_KEY && key == key.trim().lowercase()
}

private fun requireBoundedJson(text: String) {
    var inString = false
    var escaped = false
    var items = 0
    for (character in text) {
        when {
            escaped -> escaped = false
            inString && character == '\\' -> escaped = true
            character == '"' -> inString = !inString
            !inString && (character == ',' || character == '[' || character == '{') -> {
                items++
                require(items <= MAX_JSON_ITEMS)
            }
        }
    }
}

private inline fun <reified T> JsonObject.readRows(key: String): List<T> {
    val rows = this[key] as? JsonArray ?: throw IllegalArgumentException()
    return rows.mapNotNull {
        try {
            backupJson.decodeFromJsonElement<T>(it)
        } catch (_: SerializationException) {
            null
        }
    }
}

internal fun <T> List<T>.missingFrom(existing: List<T>, key: (T) -> Any? = { it }): List<T> {
    val copies = existing.groupingBy(key).eachCount().toMutableMap()
    return filter { item ->
        val count = copies[key(item)] ?: return@filter true
        if (count == 1) copies.remove(key(item)) else copies[key(item)] = count - 1
        false
    }
}
