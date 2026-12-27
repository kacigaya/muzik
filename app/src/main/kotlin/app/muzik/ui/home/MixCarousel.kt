@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.muzik.data.model.DownloadState
import app.muzik.data.model.Mix
import app.muzik.data.model.Pick
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Seed
import app.muzik.data.model.Track
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.layout.WholeWords
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.motion.pan
import app.muzik.ui.components.motion.rememberMotion
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.components.tracks.TrackRow

internal fun LazyGridScope.picks(
    model: MuzikViewModel,
    picks: List<Pick>,
    mix: Track?,
    liked: Set<String>,
    downloads: Map<String, DownloadState>,
    currentId: String?,
    paused: Boolean,
    actions: TrackActions,
    keyPrefix: String,
    source: PlaySource,
    more: List<Track> = emptyList(),
) {
    val tracks = picks.map { it.track } + more
    itemsIndexed(picks, key = { _, pick -> "$keyPrefix-${pick.track.id}" }) { index, pick ->
        TrackRow(
            pick.track, pick.track.id in liked, downloads[pick.track.id], pick.track.id == currentId, actions,
            onClick = { model.play(tracks, index, source = source) },
            paused = paused,
            pick = pick,
            mix = mix,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MixCarousel(mixes: List<Mix>, selected: String?, open: (Seed) -> Unit) {
    val motion = rememberMotion()
    key(mixes.map { it.seed.track.id }) {
        HorizontalMultiBrowseCarousel(
            state = rememberCarouselState { mixes.size },
            preferredItemWidth = 220.dp,
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth().height(220.dp + STACK_PEEK),
        ) { index ->
            val mix = mixes[index]
            val front = mix.seed.track.thumbnail
            val rear = mix.picks.firstNotNullOfOrNull { pick -> pick.track.thumbnail.takeIf { it != front } }
            if (rear != null) {
                Box(Modifier.fillMaxWidth().height(60.dp).maskClip(StackEdge)) {
                    Artwork(rear, 220.dp, Modifier.fillMaxSize(), shape = RectangleShape)
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)))
                }
            }
            Box(
                Modifier.padding(top = STACK_PEEK).fillMaxSize().maskClip(MaterialTheme.shapes.extraLarge)
                    .clickable(role = Role.Button) { open(mix.seed) }
                    .semantics { if (mix.seed.track.id == selected) stateDescription = "Open" },
            ) {
                Artwork(
                    front,
                    220.dp,
                    Modifier.fillMaxSize().pan { carouselItemDrawInfo.run { if (motion() && maxSize > 0f) 2f * size / maxSize - 1f else 0f } },
                    shape = RectangleShape,
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.75f))))
                if (mix.seed.track.id == selected) Box(Modifier.fillMaxSize().border(4.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraLarge))
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(mix.seed.track.title, style = MaterialTheme.typography.titleLargeEmphasized, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, autoSize = WholeWords(MaterialTheme.typography.titleLargeEmphasized.fontSize, 14.sp))
                    Text("Mix · ${mix.seed.reason.label}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

internal val STACK_PEEK = 6.dp

private object StackEdge : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(size.width * 0.04f, 0f, size.width * 0.96f, size.height, CornerRadius(with(density) { 24.dp.toPx() })))
}

@Composable
internal fun MixWideCard(mix: Mix, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick,
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 160.dp).semantics { if (selected) stateDescription = "Open" },
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) BorderStroke(4.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(mix.seed.track.thumbnail, 160.dp, shape = MaterialTheme.shapes.extraLarge)
            Column(Modifier.padding(16.dp)) {
                Text(mix.seed.track.title, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "Mix · ${mix.seed.reason.label} · ${count(mix.picks.size, "song")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
