package app.muzik.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.muzik.R
import app.muzik.data.Track
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val homeTracks = listOf(
    Track("bbbbbbbbbb1", "Morning Light", "The Harbor Lights", null, coverUrl("dawn"), 215),
    Track("bbbbbbbbbb2", "Lanterns on the Harbor", "Mira Vale", null, coverUrl("lantern"), 199),
    Track("bbbbbbbbbb3", "Slow Tide", "The Harbor Lights", null, coverUrl("tide"), 187),
    Track("bbbbbbbbbb4", "Harbor Song", "Mira Vale", null, coverUrl("paper"), 242),
)
private val reasons = listOf("Your last song", "You liked it", "You play it often", "You play it often")
private val pickReasons = listOf("On 2 of your mixes", "You play Mira Vale often", "From your Slow Tide mix")

@Composable
private fun HomeTop() {
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_logo), "Muzik", Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun Title(text: String, playAll: PlayAll = PlayAll.None) {
    Row(Modifier.fillMaxWidth().height(72.dp).padding(start = 16.dp, end = 8.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.headlineMediumEmphasized, modifier = Modifier.weight(1f))
        when (playAll) {
            PlayAll.Ready -> FilledIconButton({}, shapes = IconButtonDefaults.shapes()) { Icon(painterResource(R.drawable.ic_play_arrow), "Play all suggestions") }
            PlayAll.Bone -> Box(Modifier.padding(4.dp).size(40.dp).skeleton().background(MaterialTheme.colorScheme.surfaceContainerHighest, androidx.compose.foundation.shape.CircleShape))
            PlayAll.None -> Unit
        }
    }
}

private enum class PlayAll { None, Bone, Ready }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MixRow(count: Int, item: @Composable androidx.compose.foundation.layout.BoxScope.(Int) -> Unit) {
    HorizontalMultiBrowseCarousel(
        state = rememberCarouselState { count },
        preferredItemWidth = 220.dp,
        itemSpacing = 8.dp,
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier.fillMaxWidth().height(220.dp),
    ) { index -> Box(Modifier.fillMaxSize().maskClip(MaterialTheme.shapes.extraLarge)) { item(index) } }
}

@Composable
private fun MixCards() = MixRow(homeTracks.size) { index ->
    Artwork(homeTracks[index].thumbnail, 220.dp, Modifier.fillMaxSize(), shape = RectangleShape)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.75f))))
    Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
        Text("${homeTracks[index].title} mix", style = MaterialTheme.typography.titleLargeEmphasized, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(reasons[index], style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
    }
}

@Composable
private fun MixBones() {
    Box(Modifier.skeleton()) {
        MixRow(4) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest))
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Bone(0.7f, 18.dp, MaterialTheme.colorScheme.surfaceContainerLow)
                Bone(0.45f, 10.dp, MaterialTheme.colorScheme.surfaceContainerLow)
            }
        }
    }
}

@Composable
private fun PickRows() {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        pickReasons.forEachIndexed { index, reason ->
            val track = homeTracks[index + 1]
            SegmentedListItem(
                onClick = {},
                shapes = ListItemDefaults.segmentedShapes(index = index, count = pickReasons.size),
                leadingContent = { Artwork(track.thumbnail, 56.dp) },
                supportingContent = {
                    Column {
                        Text(track.artist, maxLines = 1)
                        Text(reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                    }
                },
                trailingContent = { Icon(painterResource(R.drawable.ic_more_vert), "More for ${track.title}") },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) { Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
private fun PickBones() {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(Modifier.padding(horizontal = 16.dp).skeleton(), verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        listOf(0.72f, 0.56f, 0.64f).forEachIndexed { index, width ->
            SegmentedListItem(
                onClick = {},
                shapes = ListItemDefaults.segmentedShapes(index = index, count = 3),
                leadingContent = { Box(Modifier.size(56.dp).background(bone, artworkShape(56.dp))) },
                supportingContent = {
                    Column {
                        Line { Bone(0.5f, 12.dp, bone) }
                        Line(MaterialTheme.typography.bodySmall) { Bone(0.4f, 10.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)) }
                    }
                },
                trailingContent = { Box(Modifier.size(24.dp)) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) { Line(MaterialTheme.typography.titleMedium) { Bone(width, 16.dp, bone) } }
        }
    }
}

@Composable
private fun Line(style: androidx.compose.ui.text.TextStyle? = null, bone: @Composable () -> Unit) =
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        Text(" ", style = style ?: androidx.compose.material3.LocalTextStyle.current, modifier = Modifier.alpha(0f))
        bone()
    }

@Composable
private fun RecentCards() {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        homeTracks.forEach { track ->
            Column(Modifier.width(144.dp)) {
                Artwork(track.thumbnail, 144.dp)
                Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, minLines = 2, modifier = Modifier.padding(top = 8.dp))
                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun RecentBones() {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(Modifier.padding(horizontal = 16.dp).skeleton(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(3) {
            Column(Modifier.width(144.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(144.dp).background(bone, artworkShape(144.dp)))
                Bone(0.8f, 14.dp, bone)
                Bone(0.55f, 10.dp, bone)
            }
        }
    }
}

@Composable
private fun Page(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState())) {
        HomeTop()
        content()
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w822dp-h891dp-xxhdpi")
class HomeMockups : MockupCase() {
    override val folder = "home-mockups"

    private fun phone(name: String, content: @Composable () -> Unit) = render(name, 411.dp, 891.dp, horizontal = true) { Page(content) }

    @Test fun now() = phone("1_now_loading") {
        Title("Your mixes")
        val color = MaterialTheme.colorScheme.surfaceContainerHighest
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(220.dp).skeleton(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(0.62f).fillMaxSize().background(color, MaterialTheme.shapes.extraLarge))
            Box(Modifier.weight(0.38f).fillMaxSize().background(color, MaterialTheme.shapes.extraLarge))
        }
        Title("Suggested for you")
        TrackSkeleton(3)
        Title("Recently played")
        RecentCards()
    }

    @Test fun coldStart() = phone("2_cold_start") {
        Title("Your mixes")
        MixBones()
        Title("Suggested for you", PlayAll.Bone)
        PickBones()
        Title("Recently played")
        RecentBones()
    }

    @Test fun mixesLoading() = phone("3_mixes_loading") {
        Title("Your mixes")
        MixBones()
        Title("Suggested for you", PlayAll.Bone)
        PickBones()
        Title("Recently played")
        RecentBones()
    }

    @Test fun loaded() = phone("4_loaded") {
        Title("Your mixes")
        MixCards()
        Title("Suggested for you", PlayAll.Ready)
        PickRows()
        Title("Recently played")
        RecentCards()
    }
}
