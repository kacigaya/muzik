package app.muzik.ui.mockups

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kit.ui.Skeleton
import app.muzik.R
import app.muzik.data.model.DownloadState
import app.muzik.data.model.Track
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.layout.TrackSkeleton
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.components.tracks.TrackRow
import app.muzik.ui.fixtures.MockupCase
import app.muzik.ui.fixtures.coverUrl
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val ARTIST = "The Harbor Lights"

private val artistSongs = listOf(
    Track("cccccccccc1", "Morning Light", ARTIST, "Harbor Nights", coverUrl("dawn"), 215),
    Track("cccccccccc2", "Slow Tide", ARTIST, "Harbor Nights", coverUrl("tide"), 187),
    Track("cccccccccc3", "Breakwater", ARTIST, null, coverUrl("tide"), 231),
    Track("cccccccccc4", "Ferry Lights", ARTIST, null, coverUrl("lantern"), 258),
    Track("cccccccccc5", "Paper Boats", ARTIST, null, coverUrl("paper"), 203),
)

private val artistAlbums = listOf(
    Triple("Harbor Nights", "dawn", "Album · 2024"),
    Triple("Low Tide", "tide", "EP · 2023"),
    Triple("Ferry Lights", "lantern", "Single · 2022"),
)

private val artistActions = TrackActions({}, {}, {}, {}, {}, {}, {})

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Hero(url: String?, height: Dp) {
    val surface = MaterialTheme.colorScheme.surface
    Box(Modifier.fillMaxWidth().height(height)) {
        if (url != null) {
            Artwork(url, 411.dp, Modifier.fillMaxSize(), shape = RectangleShape)
        } else {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer).padding(top = 56.dp), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.size(120.dp).background(MaterialTheme.colorScheme.primary, MaterialShapes.Cookie12Sided.toShape()), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_music_note), null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to surface.copy(alpha = 0f), 0.75f to surface.copy(alpha = 0.6f), 1f to surface)))
        Text(
            ARTIST,
            style = MaterialTheme.typography.displayMediumEmphasized,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp).semantics { heading() },
        )
    }
}

@Composable
private fun BackButton(modifier: Modifier = Modifier) {
    FilledTonalIconButton({}, modifier.padding(8.dp)) { Icon(painterResource(R.drawable.ic_arrow_back), "Back") }
}

@Composable
private fun CenteredPlayButtons() {
    val height = ButtonDefaults.MediumContainerHeight
    Row(
        Modifier.fillMaxWidth().padding(16.dp).wrapContentWidth().width(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button({}, modifier = Modifier.weight(1f).heightIn(height), shapes = ButtonDefaults.shapes(), contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)) {
            Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
            Text("Play", Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)), style = ButtonDefaults.textStyleFor(height))
        }
        FilledTonalButton({}, modifier = Modifier.weight(1f).heightIn(height), shapes = ButtonDefaults.shapes(), contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)) {
            Icon(painterResource(R.drawable.ic_shuffle), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
            Text("Shuffle", Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)), style = ButtonDefaults.textStyleFor(height))
        }
    }
}

@Composable
private fun ButtonBones() {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    Skeleton(stringResource(R.string.loading), Modifier.fillMaxWidth().padding(16.dp)) {
        Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
            Box(Modifier.size(136.dp, ButtonDefaults.MediumContainerHeight).background(bone, CircleShape))
            Box(Modifier.size(136.dp, ButtonDefaults.MediumContainerHeight).background(bone, CircleShape))
        }
    }
}

@Composable
private fun SectionHeading(text: String, action: String? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 20.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
        if (action != null) TextButton({}) { Text(action) }
    }
}

@Composable
private fun TopSongs(from: Int = 0) {
    SectionHeading("Top songs", "See all")
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        artistSongs.forEachIndexed { index, track ->
            if (index >= from) {
                TrackRow(
                    track,
                    liked = index == 0,
                    download = if (index == 2) DownloadState.DONE else null,
                    playing = false,
                    actions = artistActions,
                    onClick = {},
                )
            }
        }
    }
}

@Composable
private fun Albums() {
    SectionHeading("Albums")
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        artistAlbums.forEach { (title, cover, subtitle) ->
            Column(Modifier.width(144.dp)) {
                Artwork(coverUrl(cover), 144.dp)
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, modifier = Modifier.padding(top = 8.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ArtistPage(url: String?, heroHeight: Dp, loading: Boolean = false) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Hero(url, heroHeight)
            if (loading) {
                ButtonBones()
                TrackSkeleton(5, Modifier.padding(top = 8.dp))
            } else {
                CenteredPlayButtons()
                TopSongs()
                Albums()
            }
        }
        BackButton()
    }
}

@Composable
private fun ScrolledPage() {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().height(64.dp).background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({}) { Icon(painterResource(R.drawable.ic_arrow_back), "Back") }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 2.dp)) {
                artistSongs.forEachIndexed { index, track ->
                    if (index >= 2) {
                        TrackRow(track, false, if (index == 2) DownloadState.DONE else null, index == 3, artistActions, {})
                    }
                }
            }
            Albums()
            SectionHeading("Singles")
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(artistSongs[3], artistSongs[0]).forEachIndexed { index, track ->
                    TrackRow(track.copy(id = "dddddddddd$index"), false, null, false, artistActions, {})
                }
            }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w822dp-h891dp-xxhdpi")
class ArtistMockups : MockupCase() {
    override val folder = "artist-mockups"

    private fun phone(name: String, content: @Composable () -> Unit) = render(name, 411.dp, 891.dp, horizontal = true, content)

    @Test fun loaded() = phone("1_loaded") { ArtistPage(coverUrl("portrait"), 400.dp) }

    @Test fun scrolled() = phone("2_scrolled") { ScrolledPage() }

    @Test fun loading() = phone("3_loading") { ArtistPage(coverUrl("portrait"), 400.dp, loading = true) }

    @Test fun noPhoto() = phone("4_no_photo") { ArtistPage(null, 320.dp) }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w1280dp-h1600dp-xhdpi")
class LargeArtistMockups : MockupCase() {
    override val folder = "artist-mockups"

    @Test fun pane() = render("5_large_pane", 640.dp, 800.dp, horizontal = true) { ArtistPage(coverUrl("portrait"), 360.dp) }
}
