package app.muzik.data.model

import kotlinx.serialization.Serializable
import okio.source

internal const val BACKUP_VERSION = 3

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

internal fun <T> List<T>.missingFrom(existing: List<T>, key: (T) -> Any? = { it }): List<T> {
    val copies = existing.groupingBy(key).eachCount().toMutableMap()
    return filter { item ->
        val count = copies[key(item)] ?: return@filter true
        if (count == 1) copies.remove(key(item)) else copies[key(item)] = count - 1
        false
    }
}
