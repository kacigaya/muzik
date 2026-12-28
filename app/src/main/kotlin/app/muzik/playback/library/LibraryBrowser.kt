package app.muzik.playback.library

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import app.muzik.data.database.MusicDao
import app.muzik.data.model.LIST_ID
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.playback.queue.toMediaItem
import kotlinx.coroutines.flow.first

internal const val ROOT_ID = "muzik-library"
internal const val AUTO_PACKAGE = "com.google.android.projection.gearhead"
private const val LIKES_ID = "likes"
private const val PLAYLISTS_ID = "playlists"
private const val DOWNLOADS_ID = "downloads"
private const val PLAYLIST_PREFIX = "muzik-playlist-"

@OptIn(UnstableApi::class)
internal class LibraryBrowser(private val dao: MusicDao) {
    val root = folder(ROOT_ID, "Muzik")
    private val sections = listOf(
        folder(LIKES_ID, "Liked songs"),
        folder(PLAYLISTS_ID, "Playlists", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS),
        folder(DOWNLOADS_ID, "Downloads"),
    )

    suspend fun children(id: String, page: Int, pageSize: Int): List<MediaItem>? {
        if (page < 0 || pageSize <= 0) return null
        val entries = when (id) {
            ROOT_ID -> sections
            LIKES_ID -> dao.likes().first().toLibraryItems()
            DOWNLOADS_ID -> dao.downloadedTracks().first().toLibraryItems()
            PLAYLISTS_ID -> dao.playlists().first().map { folder("$PLAYLIST_PREFIX${it.id}", it.name) }
            else -> {
                val playlist = playlistId(id) ?: return null
                if (dao.playlists().first().none { it.id == playlist }) return null
                dao.playlistTracks(playlist).first().toLibraryItems()
            }
        }
        val start = page.toLong() * pageSize
        if (start >= entries.size) return emptyList()
        return entries.subList(start.toInt(), (start + pageSize).coerceAtMost(entries.size.toLong()).toInt())
    }

    suspend fun item(id: String): MediaItem? {
        if (id == ROOT_ID) return root
        sections.firstOrNull { it.mediaId == id }?.let { return it }
        if (VIDEO_ID.matches(id)) return dao.track(id)?.toLibraryItem()
        val playlist = playlistId(id) ?: return null
        return dao.playlists().first().firstOrNull { it.id == playlist }?.let { folder(id, it.name) }
    }

    suspend fun search(query: String): List<MediaItem> {
        val text = query.trim()
        if (text.isEmpty() || text.length > 200) return emptyList()
        val playlist = dao.playlists().first().firstOrNull { it.name.equals(text, ignoreCase = true) }
        val tracks = if (playlist == null) dao.searchLibrary(text) else dao.playlistTracks(playlist.id).first()
        return tracks.toLibraryItems()
    }

    private fun playlistId(id: String): Long? {
        if (!LIST_ID.matches(id) || !id.startsWith(PLAYLIST_PREFIX)) return null
        val suffix = id.removePrefix(PLAYLIST_PREFIX)
        if (suffix.isEmpty() || suffix.length > 19 || suffix.first() == '0' || suffix.any { it !in '0'..'9' }) return null
        return suffix.toLongOrNull()
    }

    private fun List<Track>.toLibraryItems() = filter { VIDEO_ID.matches(it.id) }.map { it.toLibraryItem() }

    private fun Track.toLibraryItem(): MediaItem {
        val item = toMediaItem(PlaySource.LIBRARY)
        return item.buildUpon().setMediaMetadata(
            item.mediaMetadata.buildUpon()
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .build(),
        ).build()
    }

    private fun folder(id: String, title: String, type: Int = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED) = MediaItem.Builder()
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(title).setIsPlayable(false).setIsBrowsable(true).setMediaType(type).build(),
        ).build()
}
