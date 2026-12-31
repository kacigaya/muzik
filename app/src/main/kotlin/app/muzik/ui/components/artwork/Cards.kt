@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.components.artwork

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.muzik.data.model.Artist
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.Track
import app.muzik.ui.components.motion.pan
import app.muzik.ui.theme.cardTitle

@Composable
private fun CardCover(url: String?, pan: () -> Float, playing: Boolean = false, paused: Boolean = false) {
    Box(Modifier.size(144.dp).clip(artworkShape(144.dp))) {
        Artwork(url, 144.dp, Modifier.pan(pan), RectangleShape)
        PlayingBars(playing, paused, Modifier.matchParentSize(), barWidth = 8.dp)
    }
}

internal fun LazyListState.place(index: Int): Float {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return 0f
    return panAmount(item.offset + item.size / 2f, info.viewportStartOffset.toFloat(), info.viewportEndOffset.toFloat())
}

fun panAmount(center: Float, start: Float, end: Float): Float {
    val half = (end - start) / 2f
    return if (half <= 0f) 0f else ((start + half - center) / half).coerceIn(-1f, 1f)
}

@Composable
internal fun TrackCard(track: Track, playing: Boolean, paused: Boolean, pan: () -> Float, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .width(144.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClickLabel = "Play", onClick = onClick)
            .playingState(playing, paused)
            .padding(bottom = 8.dp),
    ) {
        CardCover(track.thumbnail, pan, playing, paused)
        CardText(track.title, track.artist, playing)
    }
}

@Composable
private fun CardText(title: String, subtitle: String, playing: Boolean = false) {
    val color by playingColor(playing)
    Box(Modifier.padding(top = 8.dp)) {
        Column(Modifier.alpha(0f).clearAndSetSemantics {}) {
            Text("", style = MaterialTheme.typography.titleSmall, minLines = 2)
            Text("", style = MaterialTheme.typography.bodySmall)
        }
        Column {
            Text(title, color = color, fontWeight = if (playing) FontWeight.Bold else null, style = MaterialTheme.typography.cardTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun CollectionCard(collection: MusicCollection, pan: () -> Float, onClick: () -> Unit) {
    Column(
        Modifier.width(144.dp).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick).padding(bottom = 8.dp),
    ) {
        CardCover(collection.thumbnail, pan)
        CardText(collection.title, collection.subtitle)
    }
}

@Composable
internal fun ArtistCard(artist: Artist, onClick: () -> Unit) {
    Column(
        Modifier.width(112.dp).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick).padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Artwork(artist.thumbnail, 112.dp, Modifier.clip(CircleShape))
        Text(artist.name, style = MaterialTheme.typography.cardTitle, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
    }
}
