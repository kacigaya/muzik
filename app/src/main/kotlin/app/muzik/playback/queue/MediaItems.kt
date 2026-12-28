package app.muzik.playback.queue

import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import app.muzik.data.artwork.mediaArtworkUrl
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track

internal const val SCHEME = "muzik"
private const val SOURCE_KEY = "source"

fun Track.toMediaItem(source: PlaySource? = null): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri("$SCHEME://track/$id")
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(mediaArtworkUrl(thumbnail, 544)?.toUri())
            .setDurationMs(if (durationSeconds > 0) durationSeconds * 1000 else null)
            .setExtras(source?.let { Bundle().apply { putString(SOURCE_KEY, it.name) } })
            .build(),
    )
    .build()

val MediaItem.source: PlaySource?
    get() = mediaMetadata.extras?.getString(SOURCE_KEY)?.let { name -> PlaySource.entries.firstOrNull { it.name == name } }

fun MediaItem.toTrack(): Track = Track(
    id = mediaId,
    title = mediaMetadata.title?.toString().orEmpty(),
    artist = mediaMetadata.artist?.toString().orEmpty(),
    album = mediaMetadata.albumTitle?.toString(),
    thumbnail = mediaMetadata.artworkUri?.toString(),
    durationSeconds = (mediaMetadata.durationMs ?: 0) / 1000,
)
