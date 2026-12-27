@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.components.tracks

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import app.muzik.data.model.DownloadState
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track
import app.muzik.ui.MuzikViewModel

@Composable
internal fun SongGroup(
    model: MuzikViewModel,
    songs: List<Track>,
    liked: Set<String>,
    downloads: Map<String, DownloadState>,
    currentId: String?,
    paused: Boolean,
    actions: TrackActions,
    source: PlaySource,
    skip: Int = 0,
    limit: Int = songs.size,
) {
    val shown = songs.drop(skip).take(limit)
    Column {
        shown.forEachIndexed { index, track ->
            TrackRow(
                track, track.id in liked, downloads[track.id], track.id == currentId, actions,
                onClick = { model.play(songs, skip + index, source = source) },
                paused = paused,
            )
        }
    }
}
