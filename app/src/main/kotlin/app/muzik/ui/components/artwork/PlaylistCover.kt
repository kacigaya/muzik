package app.muzik.ui.components.artwork

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Dp
import app.muzik.data.model.Track

@Composable
fun PlaylistCover(tracks: List<Track>, size: Dp) {
    val covers = tracks.mapNotNull { it.thumbnail }.distinct()
    if (covers.size < 4) {
        Artwork(covers.firstOrNull(), size)
        return
    }
    Column(Modifier.size(size).clip(artworkShape(size))) {
        for (row in 0..1) {
            Row {
                for (column in 0..1) Artwork(covers[row * 2 + column], size / 2, shape = RectangleShape)
            }
        }
    }
}
