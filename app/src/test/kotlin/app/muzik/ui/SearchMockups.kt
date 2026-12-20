package app.muzik.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import app.muzik.MuzikApp
import app.kit.theme.KitTheme
import app.kit.theme.ThemeMode
import app.muzik.MuzikBrand
import app.muzik.R
import app.muzik.data.DownloadState
import app.muzik.data.Track
import java.io.File
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val mockTracks = listOf(
    Track("aaaaaaaaaa1", "Morning Light", "The Harbor Lights", "Harbor Nights", coverUrl("dawn"), 215),
    Track("aaaaaaaaaa2", "Slow Tide", "The Harbor Lights", "Harbor Nights", coverUrl("tide"), 187),
    Track("aaaaaaaaaa3", "Harbor Song", "Mira Vale", null, coverUrl("paper"), 242),
    Track("aaaaaaaaaa4", "Lanterns on the Harbor", "Mira Vale", null, coverUrl("lantern"), 199),
    Track("aaaaaaaaaa5", "Breakwater", "The Harbor Lights", null, coverUrl("tide"), 231),
    Track("aaaaaaaaaa6", "Salt and Static", "Northbound", null, coverUrl("dawn"), 204),
    Track("aaaaaaaaaa7", "Low Harbor", "Ada Quinn", null, coverUrl("paper"), 176),
    Track("aaaaaaaaaa8", "Ferry Lights", "The Harbor Lights", null, coverUrl("lantern"), 258),
)
private val mockActions = TrackActions({}, {}, {}, {}, {}, {}, {})

private class Mock(val label: String, val cover: String, val subtitle: String)

private val mockAlbums = listOf(
    Mock("Harbor Nights", "dawn", "Album · The Harbor Lights"),
    Mock("Low Tide", "tide", "EP · The Harbor Lights"),
    Mock("Paper Harbor", "paper", "Album · Mira Vale"),
    Mock("Ferry Lights", "lantern", "Single · The Harbor Lights"),
)
private val mockArtists = listOf(
    Mock("The Harbor Lights", "portrait", "Artist"),
    Mock("Mira Vale", "paper", "Artist"),
    Mock("Harbor Kid", "tide", "Artist"),
    Mock("Ada Quinn", "lantern", "Artist"),
)

private enum class Tab(val label: String, val icon: Int) { Home("Home", R.drawable.ic_home), Search("Search", R.drawable.ic_search), Library("Library", R.drawable.ic_library_music) }

@Composable
private fun PhoneFrame(content: @Composable BoxScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Box(Modifier.weight(1f).fillMaxWidth(), content = content)
        ShortNavigationBar {
            Tab.entries.forEach { tab ->
                ShortNavigationBarItem(
                    selected = tab == Tab.Search,
                    onClick = {},
                    icon = { Icon(painterResource(tab.icon), null) },
                    label = { Text(tab.label) },
                )
            }
        }
    }
}

@Composable
private fun QueryPill(query: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = CircleShape,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(56.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp)) {
            Icon(painterResource(R.drawable.ic_search), null)
            Text(
                query.ifEmpty { "Songs, artists, albums" },
                style = MaterialTheme.typography.bodyLarge,
                color = if (query.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            )
            if (query.isNotEmpty()) IconButton({}) { Icon(painterResource(R.drawable.ic_close), "Clear search") }
        }
    }
}

@Composable
private fun Heading(text: String, action: String? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 20.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
        if (action != null) TextButton({}) { Text(action) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BrowseContent() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            "Search",
            style = MaterialTheme.typography.displaySmallEmphasized,
            modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
        )
        QueryPill("")
        Heading("Recent", "Clear")
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("mira vale", "harbor nights", "paper boats", "lofi").forEach { term ->
                InputChip(
                    selected = false,
                    onClick = {},
                    label = { Text(term) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_history), null, Modifier.size(18.dp)) },
                    trailingIcon = { Icon(painterResource(R.drawable.ic_close), "Remove $term", Modifier.size(18.dp)) },
                )
            }
        }
        Heading("Artists you play")
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            mockArtists.forEachIndexed { index, artist ->
                Column(Modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Artwork(coverUrl(artist.cover), 88.dp, shape = (if (index == 0) MaterialShapes.Cookie9Sided else MaterialShapes.Circle).toShape())
                    Text(artist.label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        Heading("Moods and genres")
        val tiles = listOf(
            "Chill" to MaterialShapes.Cookie9Sided,
            "Focus" to MaterialShapes.Clover4Leaf,
            "Workout" to MaterialShapes.Burst,
            "Party" to MaterialShapes.Sunny,
            "Sleep" to MaterialShapes.Pill,
            "Throwbacks" to MaterialShapes.Flower,
        )
        val scheme = MaterialTheme.colorScheme
        val palettes = listOf(
            scheme.primaryContainer to scheme.onPrimaryContainer,
            scheme.tertiaryContainer to scheme.onTertiaryContainer,
            scheme.secondaryContainer to scheme.onSecondaryContainer,
        )
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEachIndexed { column, (label, shape) ->
                        val (container, content) = palettes[(row * 2 + column) % palettes.size]
                        Surface(
                            onClick = {},
                            color = container,
                            contentColor = content,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f).height(88.dp),
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                Box(Modifier.align(Alignment.TopEnd).offset(x = 18.dp, y = (-14).dp).size(76.dp).rotate(-12f).background(content.copy(alpha = 0.14f), shape.toShape()))
                                Text(label, style = MaterialTheme.typography.titleMediumEmphasized, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Completion(typed: String, full: String) = buildAnnotatedString {
    val match = full.startsWith(typed, ignoreCase = true)
    if (match) {
        append(full.take(typed.length))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(full.drop(typed.length)) }
    } else {
        append(full)
    }
}

@Composable
private fun TypingContent() {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxSize()) {
        Column {
            Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton({}) { Icon(painterResource(R.drawable.ic_arrow_back), "Close search") }
                Text("harb", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(start = 8.dp))
                IconButton({}) { Icon(painterResource(R.drawable.ic_close), "Clear search") }
            }
            HorizontalDivider()
            Heading("In your library")
            listOf(mockTracks[0] to "Liked", mockTracks[3] to "Downloaded").forEach { (track, where) ->
                ListItem(
                    onClick = {},
                    leadingContent = { Artwork(track.thumbnail, 48.dp) },
                    supportingContent = { Text("$where · ${track.artist}", maxLines = 1) },
                    trailingContent = {
                        IconButton({}) { Icon(painterResource(R.drawable.ic_play_arrow), "Play ${track.title}") }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                ) { Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1) }
            }
            Heading("Suggestions")
            listOf(
                "harbor nights" to true,
                "harbor lights" to false,
                "harbor lights morning light" to false,
                "harbor song mira vale" to false,
                "harbour" to false,
            ).forEach { (term, past) ->
                ListItem(
                    onClick = {},
                    leadingContent = { Icon(painterResource(if (past) R.drawable.ic_history else R.drawable.ic_search), null) },
                    trailingContent = {
                        IconButton({}) { Icon(painterResource(R.drawable.ic_arrow_back), "Edit $term", Modifier.rotate(45f)) }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                ) { Text(Completion("harb", term), style = MaterialTheme.typography.bodyLarge, maxLines = 1) }
            }
        }
    }
}

@Composable
private fun FilterRow(selected: String) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("All", "Songs", "Albums", "Artists", "Playlists").forEach { label ->
            ToggleButton(
                checked = label == selected,
                onCheckedChange = {},
                contentPadding = ButtonDefaults.SmallContentPadding,
                modifier = Modifier.height(40.dp),
            ) { Text(label) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TopResultHero() {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = {},
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Artwork(coverUrl("portrait"), 96.dp, shape = MaterialShapes.Cookie9Sided.toShape())
                Column {
                    Text("Top result · Artist", style = MaterialTheme.typography.labelLarge)
                    Text("The Harbor Lights", style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 2)
                    Text("24 songs · 3 albums", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({}, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(painterResource(R.drawable.ic_play_arrow), null)
                    Text("Play", Modifier.padding(start = 8.dp))
                }
                androidx.compose.material3.OutlinedButton(
                    {},
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_shuffle), null)
                    Text("Shuffle", Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun SongGroup(tracks: List<Track>, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        tracks.forEachIndexed { index, track ->
            SegmentedListItem(
                onClick = {},
                shapes = ListItemDefaults.segmentedShapes(index = index, count = tracks.size),
                leadingContent = { Artwork(track.thumbnail, 48.dp) },
                supportingContent = { Text(listOfNotNull(track.artist, track.durationSeconds.takeIf { it > 0 }?.let { formatTime(it * 1000) }).joinToString(" · "), maxLines = 1) },
                trailingContent = { Icon(painterResource(R.drawable.ic_more_vert), "More for ${track.title}") },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) { Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlbumCarousel() {
    HorizontalMultiBrowseCarousel(
        state = rememberCarouselState { mockAlbums.size },
        preferredItemWidth = 196.dp,
        itemSpacing = 8.dp,
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier.height(196.dp),
    ) { index ->
        val album = mockAlbums[index]
        Box(Modifier.fillMaxSize().maskClip(MaterialTheme.shapes.extraLarge)) {
            Artwork(coverUrl(album.cover), 196.dp, Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp))
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.7f))))
            Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(album.label, style = MaterialTheme.typography.titleMediumEmphasized, color = Color.White, maxLines = 1)
                Text(album.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun ArtistRow() {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        mockArtists.forEach { artist ->
            Column(Modifier.width(96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Artwork(coverUrl(artist.cover), 96.dp, shape = CircleShape)
                Text(artist.label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun ResultsContent() {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        QueryPill("harbor")
        FilterRow("All")
        Column(Modifier.verticalScroll(rememberScrollState())) {
            TopResultHero()
            Heading("Songs", "See all")
            SongGroup(mockTracks.take(4))
            Heading("Albums", "See all")
            AlbumCarousel()
            Heading("Artists")
            ArtistRow()
        }
    }
}

@Composable
private fun SongsContent() {
    Column(Modifier.fillMaxSize()) {
        QueryPill("harbor")
        FilterRow("Songs")
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("24 songs", style = MaterialTheme.typography.titleMediumEmphasized, modifier = Modifier.weight(1f))
            Button({}, shapes = ButtonDefaults.shapes(), contentPadding = ButtonDefaults.SmallContentPadding, modifier = Modifier.height(40.dp)) {
                Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(18.dp))
                Text("Play all", Modifier.padding(start = 8.dp))
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton({}, shapes = ButtonDefaults.shapes(), contentPadding = ButtonDefaults.SmallContentPadding, modifier = Modifier.height(40.dp)) {
                Icon(painterResource(R.drawable.ic_shuffle), null, Modifier.size(18.dp))
                Text("Shuffle", Modifier.padding(start = 8.dp))
            }
        }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            mockTracks.forEachIndexed { index, track ->
                TrackRow(
                    track,
                    liked = index == 0,
                    download = if (index == 3) DownloadState.DONE else null,
                    playing = index == 1,
                    actions = mockActions,
                    onClick = {},
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OfflineContent() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        QueryPill("harbor")
        Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(112.dp).background(MaterialTheme.colorScheme.tertiaryContainer, MaterialShapes.Cookie9Sided.toShape()), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_music_note), null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Text("You're offline", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(top = 20.dp))
            Text(
                "Search needs a connection. Your downloads still play.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            FilledTonalButton({}, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 16.dp)) { Text("Try again") }
        }
        Heading("Downloads that match")
        SongGroup(listOf(mockTracks[3], mockTracks[6]))
    }
}

@Composable
private fun BackPreviewContent(progress: Float) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        BrowseContent()
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)))
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val scale = 1f - 0.1f * progress
                scaleX = scale
                scaleY = scale
                translationX = 24.dp.toPx() * progress
                shape = RoundedCornerShape(32.dp * progress)
                clip = true
            },
        ) { ResultsContent() }
    }
}

@Composable
private fun LargeResults() {
    Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        WideNavigationRail {
            Tab.entries.forEach { tab ->
                WideNavigationRailItem(
                    selected = tab == Tab.Search,
                    onClick = {},
                    icon = { Icon(painterResource(tab.icon), null) },
                    label = { Text(tab.label) },
                    railExpanded = false,
                )
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                QueryPill("harbor", Modifier.width(560.dp))
                FilterRow("All")
            }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    TopResultHero()
                    Heading("Songs", "See all")
                    SongGroup(mockTracks.take(5))
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Heading("Albums", "See all")
                    AlbumCarousel()
                    Heading("Artists")
                    ArtistRow()
                    Heading("Playlists", "See all")
                    SongGroup(listOf(Track("PLmock0000001", "Quiet Evenings", "Playlist · 32 songs", null, coverUrl("lantern"), 0), Track("PLmock0000002", "Harbor Radio", "Playlist · 50 songs", null, coverUrl("tide"), 0)))
                }
            }
        }
    }
}

abstract class MockupCase {
    protected open val folder = "search-mockups"

    @get:Rule val compose = createComposeRule()

    @Before
    fun setUp() = prepareTestImages(ApplicationProvider.getApplicationContext<MuzikApp>())

    protected fun render(name: String, width: Dp, height: Dp, horizontal: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalRippleConfiguration provides null) {
                val pane: @Composable (Boolean) -> Unit = { dark ->
                    Box(Modifier.size(width, height)) { KitTheme(MuzikBrand, if (dark) ThemeMode.Dark else ThemeMode.Light, dynamicColor = false) { Surface(content = content) } }
                }
                if (horizontal) Row { pane(false); pane(true) } else Column { pane(false); pane(true) }
            }
        }
        compose.waitForIdle()
        val file = File("build/outputs/$folder/$name.png").apply { parentFile.mkdirs() }
        file.outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w822dp-h891dp-xxhdpi")
class SearchMockups : MockupCase() {
    private fun phone(name: String, content: @Composable BoxScope.() -> Unit) = render(name, 411.dp, 891.dp, horizontal = true) { PhoneFrame(content) }

    @Test fun browse() = phone("1_browse") { BrowseContent() }

    @Test fun typing() = render("2_typing", 411.dp, 891.dp, horizontal = true) { TypingContent() }

    @Test fun results() = phone("3_results") { ResultsContent() }

    @Test fun songs() = phone("4_songs") { SongsContent() }

    @Test fun offline() = phone("5_offline") { OfflineContent() }

    @Test fun backPreview() = phone("6_back_preview") { BackPreviewContent(0.6f) }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w1280dp-h1600dp-xhdpi")
class LargeSearchMockups : MockupCase() {
    @Test fun largeResults() = render("7_large_results", 1280.dp, 800.dp, horizontal = false) { LargeResults() }
}
