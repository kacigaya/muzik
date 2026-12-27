package app.muzik.ui.mockups

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import app.muzik.R
import app.muzik.data.model.Track
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.artwork.artworkShape
import app.muzik.ui.components.layout.TrackSkeleton
import app.muzik.ui.fixtures.MockupCase
import app.muzik.ui.fixtures.coverUrl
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
            PlayAll.Bone -> Skeleton(stringResource(R.string.loading), Modifier.padding(4.dp).size(40.dp)) { Bone(Modifier.fillMaxSize()) }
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
    Skeleton(stringResource(R.string.loading)) {
        Box {
            MixRow(4) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest))
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Bone(Modifier.fillMaxWidth(0.7f).height(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow)
                    Bone(Modifier.fillMaxWidth(0.45f).height(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow)
                }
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
    Skeleton(stringResource(R.string.loading), Modifier.padding(horizontal = 16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            listOf(0.72f, 0.56f, 0.64f).forEachIndexed { index, width ->
                SegmentedListItem(
                    onClick = {},
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = 3),
                    leadingContent = { Box(Modifier.size(56.dp).background(bone, artworkShape(56.dp))) },
                    supportingContent = {
                        Column {
                            Line { Bone(Modifier.fillMaxWidth(0.5f).height(12.dp), color = bone) }
                            Line(MaterialTheme.typography.bodySmall) { Bone(Modifier.fillMaxWidth(0.4f).height(10.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)) }
                        }
                    },
                    trailingContent = { Box(Modifier.size(24.dp)) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) { Line(MaterialTheme.typography.titleMedium) { Bone(Modifier.fillMaxWidth(width).height(16.dp), color = bone) } }
            }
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
    Skeleton(stringResource(R.string.loading), Modifier.padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(3) {
                Column(Modifier.width(144.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(144.dp).background(bone, artworkShape(144.dp)))
                    Bone(Modifier.fillMaxWidth(0.8f).height(14.dp), color = bone)
                    Bone(Modifier.fillMaxWidth(0.55f).height(10.dp), color = bone)
                }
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
        Skeleton(stringResource(R.string.loading), Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(220.dp)) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(0.62f).fillMaxSize().background(color, MaterialTheme.shapes.extraLarge))
                Box(Modifier.weight(0.38f).fillMaxSize().background(color, MaterialTheme.shapes.extraLarge))
            }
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

private class MockPick(val track: Track, val mixes: List<Track>, val newArtist: Boolean = false) {
    val reason get() = when {
        newArtist -> "New artist"
        mixes.size >= 2 -> "On ${mixes.size} of your mixes"
        else -> "${mixes.single().title} mix"
    }
}

private val mockPicks = listOf(
    MockPick(Track("cccccccccc1", "Cold Water", "Ada Quinn", null, coverUrl("tide"), 201), listOf(homeTracks[0], homeTracks[1])),
    MockPick(Track("cccccccccc2", "Paper Boats", "Mira Vale", null, coverUrl("paper"), 188), listOf(homeTracks[0])),
    MockPick(Track("cccccccccc3", "Northbound", "Juno Park", null, coverUrl("portrait"), 230), listOf(homeTracks[2]), newArtist = true),
)

@Composable
private fun SuggestedHeader(subtitle: String?, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Suggested for you", style = MaterialTheme.typography.headlineMediumEmphasized)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        action()
    }
}

@Composable
private fun PlayAllButton(label: String = "Play") {
    Button({}, shapes = ButtonDefaults.shapes()) {
        Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.IconSize))
        Text(label, Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
}

@Composable
private fun MiniCovers(mixes: List<Track>, size: androidx.compose.ui.unit.Dp, ring: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(-size / 3)) {
        mixes.forEach { Artwork(it.thumbnail, size, Modifier.border(2.dp, ring, CircleShape), shape = CircleShape) }
    }
}

@Composable
private fun BadgedArtwork(pick: MockPick, size: androidx.compose.ui.unit.Dp, ring: Color) {
    Box {
        Artwork(pick.track.thumbnail, size)
        Box(Modifier.align(Alignment.BottomEnd).offset(6.dp, 6.dp)) { MiniCovers(pick.mixes, 24.dp, ring) }
    }
}

@Composable
private fun NewTag() {
    Text(
        "New",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun CompactPickRow(pick: MockPick, ring: Color) {
    ListItem(
        onClick = {},
        leadingContent = { BadgedArtwork(pick, 56.dp, ring) },
        supportingContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pick.newArtist) NewTag()
                Text(
                    if (pick.newArtist) pick.track.artist else "${pick.track.artist} · ${pick.reason}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = { IconButton({}) { Icon(painterResource(R.drawable.ic_more_vert), "More for ${pick.track.title}") } },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) { Text(pick.track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun GroupedPicks() {
    SuggestedHeader("From your 4 mixes") { PlayAllButton() }
    val container = MaterialTheme.colorScheme.surfaceContainerLow
    Column(Modifier.padding(horizontal = 16.dp).background(container, MaterialTheme.shapes.extraLarge).padding(vertical = 8.dp)) {
        mockPicks.forEach { CompactPickRow(it, container) }
    }
}

@Composable
private fun FeaturedPicks() {
    SuggestedHeader(null)
    val lead = mockPicks.first()
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Artwork(lead.track.thumbnail, 112.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniCovers(lead.mixes, 20.dp, MaterialTheme.colorScheme.secondaryContainer)
                        Text(lead.reason, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(lead.track.title, style = MaterialTheme.typography.headlineSmallEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(lead.track.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button({}, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f)) {
                    Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.IconSize))
                    Text("Play all 3", Modifier.padding(start = ButtonDefaults.IconSpacing))
                }
                IconButton({}) { Icon(painterResource(R.drawable.ic_more_vert), "More for ${lead.track.title}") }
            }
        }
    }
    Column(Modifier.padding(top = 8.dp)) { mockPicks.drop(1).forEach { CompactPickRow(it, MaterialTheme.colorScheme.surface) } }
}

@Composable
private fun ReasonChip(pick: MockPick) {
    val tertiary = pick.newArtist
    val container = if (tertiary) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
    Row(
        Modifier.padding(top = 6.dp).background(container, CircleShape).padding(start = if (tertiary) 10.dp else 3.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (!tertiary) MiniCovers(pick.mixes, 18.dp, container)
        Text(
            pick.reason,
            style = MaterialTheme.typography.labelMedium,
            color = if (tertiary) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
        )
    }
}

@Composable
private fun ChipPicks() {
    SuggestedHeader(null) { PlayAllButton("Play all") }
    mockPicks.forEach { pick ->
        ListItem(
            onClick = {},
            leadingContent = { Artwork(pick.track.thumbnail, 64.dp) },
            supportingContent = {
                Column {
                    Text(pick.track.artist, maxLines = 1)
                    ReasonChip(pick)
                }
            },
            trailingContent = { IconButton({}) { Icon(painterResource(R.drawable.ic_more_vert), "More for ${pick.track.title}") } },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        ) { Text(pick.track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w822dp-h891dp-xxhdpi")
class SuggestedMockups : MockupCase() {
    override val folder = "suggested-mockups"

    private fun home(name: String, suggestions: @Composable () -> Unit) = render(name, 411.dp, 891.dp, horizontal = true) {
        Page {
            Title("Your mixes")
            MixCards()
            suggestions()
            Title("Recently played")
            RecentCards()
        }
    }

    @Test fun current() = home("0_current") {
        Title("Suggested for you", PlayAll.Ready)
        PickRows()
    }

    @Test fun grouped() = home("1_grouped") { GroupedPicks() }

    @Test fun featured() = home("2_featured") { FeaturedPicks() }

    @Test fun chips() = home("3_chips") { ChipPicks() }
}
