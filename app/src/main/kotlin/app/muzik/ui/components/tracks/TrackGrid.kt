@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.components.tracks

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.key
import app.muzik.data.model.DownloadState
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track
import app.muzik.ui.MuzikViewModel

internal fun LazyGridScope.tracks(
    model: MuzikViewModel,
    tracks: List<Track>,
    liked: Set<String>,
    downloads: Map<String, DownloadState>,
    currentId: String?,
    paused: Boolean,
    actions: TrackActions,
    keyPrefix: String,
    source: PlaySource,
    onRemove: ((Track) -> Unit)? = null,
    removeLabel: String = "Remove",
    limit: Int = tracks.size,
    numbered: Boolean = false,
    owner: String? = null,
) {
    val shown = tracks.take(limit)
    itemsIndexed(shown, key = { index, track -> "$keyPrefix-$index-${track.id}" }) { index, track ->
        TrackRow(
            track, track.id in liked, downloads[track.id], track.id == currentId, actions,
            onClick = { model.play(tracks, index, source = source) },
            paused = paused,
            onRemove = onRemove?.let { { it(track) } },
            removeLabel = removeLabel,
            number = if (numbered) index + 1 else null,
            showArtist = !numbered || track.artist != owner,
        )
    }
}

internal val MusicCollection.owner get() = subtitle.substringBefore(" · ")
