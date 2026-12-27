package app.muzik.ui.mockups

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.muzik.R
import app.muzik.data.model.DownloadState
import app.muzik.data.model.Track
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.artwork.PlaylistCover
import app.muzik.ui.components.dialogs.SheetTitle
import app.muzik.ui.components.dialogs.TrackSheetHeader
import app.muzik.ui.components.layout.formatTime
import app.muzik.ui.components.layout.segmentShape
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.components.tracks.TrackRow
import app.muzik.ui.fixtures.MockupCase
import app.muzik.ui.fixtures.coverUrl
import app.muzik.ui.theme.rememberArtworkScheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val BAND = "The Harbor Lights"

private val album = listOf(
    Track("eeeeeeeeee1", "Morning Light", BAND, "Harbor Nights", coverUrl("dawn"), 215),
    Track("eeeeeeeeee2", "Slow Tide", BAND, "Harbor Nights", coverUrl("dawn"), 187),
    Track("eeeeeeeeee3", "Breakwater", BAND, "Harbor Nights", coverUrl("dawn"), 231),
    Track("eeeeeeeeee4", "Ferry Lights", BAND, "Harbor Nights", coverUrl("dawn"), 258),
    Track("eeeeeeeeee5", "Paper Boats", BAND, "Harbor Nights", coverUrl("dawn"), 203),
)

private val mixed = listOf(
    Track("ffffffffff1", "Morning Light", BAND, null, coverUrl("dawn"), 215),
    Track("ffffffffff2", "Slow Tide", BAND, null, coverUrl("tide"), 187),
    Track("ffffffffff3", "Paper Boats", "Mira Vale", null, coverUrl("paper"), 242),
    Track("ffffffffff4", "Lanterns", "Mira Vale", null, coverUrl("lantern"), 199),
    Track("ffffffffff5", "Low Harbor", "Ada Quinn", null, coverUrl("tide"), 176),
)

private val noActions = TrackActions({}, {}, {}, {}, {}, {}, {})

@Composable
private fun TopBar(back: Boolean = true, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (back) IconButton({}) { Icon(painterResource(R.drawable.ic_arrow_back), "Back") }
        Spacer(Modifier.weight(1f))
        actions()
    }
}

@Composable
private fun PlayShuffle(extra: Int? = null, extraLabel: String = "") {
    val height = ButtonDefaults.MediumContainerHeight
    val padding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)
    Row(
        Modifier.fillMaxWidth().padding(16.dp).wrapContentWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.width(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button({}, modifier = Modifier.weight(1f).heightIn(height), shapes = ButtonDefaults.shapes(), contentPadding = padding) {
                Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
                Text("Play", Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)), style = ButtonDefaults.textStyleFor(height))
            }
            FilledTonalButton({}, modifier = Modifier.weight(1f).heightIn(height), shapes = ButtonDefaults.shapes(), contentPadding = padding) {
                Icon(painterResource(R.drawable.ic_shuffle), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
                Text("Shuffle", Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)), style = ButtonDefaults.textStyleFor(height))
            }
        }
        if (extra != null) {
            FilledTonalIconButton({}, modifier = Modifier.size(height), shapes = IconButtonDefaults.shapes()) { Icon(painterResource(extra), extraLabel) }
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String, cover: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        cover()
        Text(
            title,
            style = MaterialTheme.typography.displaySmallEmphasized,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 20.dp).semantics { heading() },
        )
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Section(text: String, action: String? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 20.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
        if (action != null) TextButton({}) { Text(action) }
    }
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState()), content = content)
}

@Composable
private fun Rows(tracks: List<Track>, playing: Int = -1) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        tracks.forEachIndexed { index, track ->
            TrackRow(track, index == 0, if (index == 2) DownloadState.DONE else null, index == playing, noActions, {})
        }
    }
}

@Composable
private fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp, top = 24.dp))
}

@Composable
private fun ButtonsSheet() = Page {
    TopBar(back = false)
    Text("Play buttons", style = MaterialTheme.typography.displaySmallEmphasized, modifier = Modifier.padding(horizontal = 16.dp))
    Caption("Artist, Liked songs, Mix")
    PlayShuffle()
    Caption("Album: Download")
    PlayShuffle(R.drawable.ic_download, "Download album")
    Caption("Playlist: More")
    PlayShuffle(R.drawable.ic_more_vert, "More for this playlist")
    Caption("Search: top result")
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(top = 20.dp)) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Artwork(coverUrl("dawn"), 96.dp)
                Column {
                    Text("Top result · Song", style = MaterialTheme.typography.labelLarge)
                    Text("Morning Light", style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 2)
                    Text(BAND, style = MaterialTheme.typography.bodyMedium)
                }
            }
            PlayShuffle()
        }
    }
}

@Composable
private fun AlbumRow(index: Int, track: Track, playing: Boolean, count: Int) {
    val scheme = MaterialTheme.colorScheme
    ListItem(
        headlineContent = { Text(track.title, maxLines = 1, style = if (playing) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(formatTime(track.durationSeconds * 1000L)) },
        leadingContent = {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                if (playing) {
                    Icon(painterResource(R.drawable.ic_music_note), "Playing", tint = scheme.primary)
                } else {
                    Text("${index + 1}", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
                }
            }
        },
        trailingContent = { Icon(painterResource(R.drawable.ic_more_vert), "More for ${track.title}") },
        colors = ListItemDefaults.colors(containerColor = if (playing) scheme.secondaryContainer else scheme.surfaceContainer),
        modifier = Modifier.padding(horizontal = 16.dp).clip(segmentShape(index, count)),
    )
}

@Composable
private fun AlbumPage() = Page {
    TopBar { IconButton({}) { Icon(painterResource(R.drawable.ic_notifications_outline), "Follow album") } }
    Header("Harbor Nights", "$BAND · 5 songs · 18 min") { Artwork(coverUrl("dawn"), 240.dp) }
    PlayShuffle(R.drawable.ic_download, "Download album")
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        album.forEachIndexed { index, track -> AlbumRow(index, track, index == 1, album.size) }
    }
}

@Composable
private fun PlaylistPage() = Page {
    TopBar()
    Header("Road trip", "5 songs · 17 min") { PlaylistCover(mixed, 240.dp) }
    PlayShuffle(R.drawable.ic_more_vert, "More for this playlist")
    Rows(mixed)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Badge(shape: Shape, icon: Int, container: Color, content: Color) {
    Box(Modifier.size(160.dp).background(container, shape), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(64.dp), tint = content)
    }
}

@Composable
private fun SortRow(selected: String) {
    val options = listOf("Recently added", "Title", "Artist")
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { index, label ->
            ToggleButton(
                checked = label == selected,
                onCheckedChange = {},
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = ButtonDefaults.SmallContentPadding,
                modifier = Modifier.height(40.dp),
            ) { Text(label, maxLines = 1) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LikedPage() = Page {
    TopBar()
    val scheme = MaterialTheme.colorScheme
    Header("Liked songs", "5 songs · 17 min") { Badge(MaterialShapes.Sunny.toShape(), R.drawable.ic_favorite, scheme.tertiaryContainer, scheme.onTertiaryContainer) }
    PlayShuffle()
    SortRow("Recently added")
    Spacer(Modifier.height(12.dp))
    Rows(mixed)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DownloadsPage() = Page {
    TopBar()
    val scheme = MaterialTheme.colorScheme
    Header("Downloads", "3 songs · 24 MB on this phone") { Badge(MaterialShapes.Cookie4Sided.toShape(), R.drawable.ic_download_done, scheme.secondaryContainer, scheme.onSecondaryContainer) }
    PlayShuffle(R.drawable.ic_more_vert, "More for downloads")
    SortRow("Title")
    Spacer(Modifier.height(12.dp))
    Rows(mixed.take(3))
}

private class MenuItem(val label: String, val icon: Int, val destructive: Boolean = false)

@Composable
private fun BoxScope.SheetOverlay(header: @Composable () -> Unit, items: List<MenuItem>) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)))
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
    ) {
        Column(Modifier.padding(bottom = 16.dp)) {
            Box(Modifier.fillMaxWidth().padding(vertical = 22.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), CircleShape))
            }
            header()
            HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            val (safe, destructive) = items.partition { !it.destructive }
            safe.forEach { SheetRow(it) }
            if (destructive.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                destructive.forEach { SheetRow(it) }
            }
        }
    }
}

@Composable
private fun SheetRow(item: MenuItem) {
    val color = if (item.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(painterResource(item.icon), null, tint = if (item.destructive) color else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(item.label, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}

@Composable
private fun DownloadsMenu() = Box(Modifier.fillMaxSize()) {
    DownloadsPage()
    SheetOverlay(
        header = { SheetTitle("Downloads") },
        items = listOf(
            MenuItem("Export all songs", R.drawable.ic_ios_share),
            MenuItem("Remove all downloads", R.drawable.ic_delete, destructive = true),
        ),
    )
}

@Composable
private fun PlayerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = rememberArtworkScheme(coverUrl("dawn")), typography = MaterialTheme.typography, motionScheme = MaterialTheme.motionScheme) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer)) { content() }
        }
    }
}

@Composable
private fun Handle() {
    Box(Modifier.fillMaxWidth().padding(vertical = 22.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(32.dp, 4.dp).background(LocalContentColor.current.copy(alpha = 0.4f), CircleShape))
    }
}

@Composable
private fun PlayerToggle(icon: Int, label: String, on: Boolean) {
    val scheme = MaterialTheme.colorScheme
    FilledIconButton(
        {},
        shape = RoundedCornerShape(if (on) 12.dp else 24.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (on) scheme.primary else Color.Transparent,
            contentColor = if (on) scheme.onPrimary else LocalContentColor.current,
        ),
    ) { Icon(painterResource(icon), label) }
}

@Composable
private fun PlayerTab(label: String, icon: Int, selected: Boolean = false) {
    val accent = MaterialTheme.colorScheme.primary
    val tint = if (selected) accent else LocalContentColor.current.copy(alpha = 0.72f)
    Row(
        Modifier.clip(CircleShape).background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent).heightIn(min = 48.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), tint = tint)
        Text(label, style = if (selected) MaterialTheme.typography.labelLargeEmphasized else MaterialTheme.typography.labelLarge, color = tint)
    }
}

@Composable
private fun PlayerBar(tab: Int = 0) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        PlayerToggle(R.drawable.ic_shuffle, "Shuffle", on = true)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PlayerTab("Lyrics", R.drawable.ic_lyrics, tab == 1)
            PlayerTab("Queue", R.drawable.ic_queue_music, tab == 2)
        }
        PlayerToggle(R.drawable.ic_repeat, "Repeat", on = false)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerPage() = PlayerTheme {
    val scheme = MaterialTheme.colorScheme
    val tint = scheme.primary.copy(alpha = 0.16f)
    val content = LocalContentColor.current
    Column(Modifier.fillMaxSize()) {
        Handle()
        Column(Modifier.weight(1f).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
            Artwork(coverUrl("dawn"), 379.dp, shape = RoundedCornerShape(32.dp))
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Morning Light", style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 1)
                    Text(BAND, style = MaterialTheme.typography.bodyLarge, color = content.copy(alpha = 0.8f))
                }
                FilledIconButton({}, Modifier.size(48.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = tint, contentColor = scheme.primary)) {
                    Icon(painterResource(R.drawable.ic_favorite_outline), "Add to liked songs")
                }
                FilledIconButton({}, Modifier.size(48.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = tint, contentColor = scheme.primary)) {
                    Icon(painterResource(R.drawable.ic_more_vert), "More for Morning Light")
                }
            }
            Column(Modifier.padding(horizontal = 8.dp)) {
                LinearWavyProgressIndicator(progress = { 0.3f }, Modifier.fillMaxWidth().height(24.dp), color = scheme.primary, trackColor = content.copy(alpha = 0.22f))
                Row {
                    Text("1:02", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Text("3:35", style = MaterialTheme.typography.labelMedium)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val side = IconButtonDefaults.filledIconButtonColors(containerColor = tint, contentColor = scheme.primary)
                FilledIconButton({}, Modifier.size(72.dp, 96.dp), colors = side) { Icon(painterResource(R.drawable.ic_skip_previous), "Previous") }
                FilledIconButton({}, Modifier.size(144.dp, 96.dp), shape = RoundedCornerShape(28.dp)) { Icon(painterResource(R.drawable.ic_pause), "Pause", Modifier.size(40.dp)) }
                FilledIconButton({}, Modifier.size(72.dp, 96.dp), colors = side) { Icon(painterResource(R.drawable.ic_skip_next), "Next") }
            }
            Text("Pauses after this song", style = MaterialTheme.typography.labelLarge)
        }
        PlayerBar()
    }
}

@Composable
private fun PlayerMenu() = Box(Modifier.fillMaxSize()) {
    PlayerPage()
    SheetOverlay(
        header = { TrackSheetHeader(Track("gggggggggg1", "Morning Light", BAND, "Harbor Nights", coverUrl("dawn"), 215)) },
        items = listOf(
            MenuItem("Go to album", R.drawable.ic_library_music),
            MenuItem("Go to artist", R.drawable.ic_music_note),
            MenuItem("Add to playlist", R.drawable.ic_playlist_add),
            MenuItem("Download", R.drawable.ic_download),
            MenuItem("Sleep timer · after this song", R.drawable.ic_bedtime),
        ),
    )
}

@Composable
private fun QueueRow(track: Track, modifier: Modifier = Modifier, playing: Boolean = false, played: Boolean = false) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    ListItem(
        headlineContent = { Text(track.title, maxLines = 1, style = if (playing) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(track.artist, maxLines = 1) },
        leadingContent = { Artwork(track.thumbnail, 48.dp) },
        trailingContent = { if (!playing) Icon(painterResource(R.drawable.ic_drag_handle), "Move ${track.title}") },
        colors = ListItemDefaults.colors(
            containerColor = if (playing) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
            headlineColor = content,
            supportingColor = content.copy(alpha = 0.8f),
            trailingIconColor = content,
        ),
        modifier = modifier.padding(horizontal = 8.dp).clip(RoundedCornerShape(16.dp)).alpha(if (played) 0.5f else 1f),
    )
}

@Composable
private fun QueueLabel(text: String, action: String? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f).semantics { heading() })
        if (action != null) TextButton({}) { Text(action, color = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun QueuePage() = PlayerTheme {
    Column(Modifier.fillMaxSize()) {
        Handle()
        QueueLabel("Played")
        QueueRow(mixed[4], played = true)
        QueueLabel("Now playing")
        QueueRow(mixed[0], playing = true)
        QueueLabel("Up next · 4 songs · 14 min", "Clear")
        QueueRow(mixed[1])
        Box(Modifier.padding(horizontal = 8.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.errorContainer)) {
            Row(Modifier.matchParentSize().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                Icon(painterResource(R.drawable.ic_delete), null, tint = MaterialTheme.colorScheme.onErrorContainer)
            }
            QueueRow(mixed[2], modifier = Modifier.offset(x = (-96).dp).padding(start = 0.dp))
        }
        QueueRow(mixed[3])
        QueueRow(mixed[1].copy(id = "hhhhhhhhhh1", title = "Harbor Song"))
        Spacer(Modifier.weight(1f))
        PlayerBar(tab = 2)
    }
}

@Composable
private fun SwipePage() = Box(Modifier.fillMaxSize()) {
    Page {
        TopBar()
        Header("Harbor Nights", "$BAND · 5 songs · 18 min") { Artwork(coverUrl("dawn"), 160.dp) }
        PlayShuffle(R.drawable.ic_download, "Download album")
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            album.forEachIndexed { index, track ->
                if (index == 2) {
                    Box(Modifier.padding(horizontal = 16.dp).clip(segmentShape(index, album.size)).background(MaterialTheme.colorScheme.primary)) {
                        Row(Modifier.matchParentSize().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(painterResource(R.drawable.ic_add_to_queue), null, tint = MaterialTheme.colorScheme.onPrimary)
                            Text("Add to queue", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
                        }
                        Box(Modifier.offset(x = 168.dp)) { AlbumRowBare(index, track) }
                    }
                } else {
                    AlbumRow(index, track, false, album.size)
                }
            }
        }
    }
    Snackbar(Modifier.align(Alignment.BottomCenter).padding(16.dp)) { Text("Added Breakwater to the queue") }
}

@Composable
private fun AlbumRowBare(index: Int, track: Track) {
    ListItem(
        headlineContent = { Text(track.title, maxLines = 1, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(formatTime(track.durationSeconds * 1000L)) },
        leadingContent = { Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { Text("${index + 1}", style = MaterialTheme.typography.titleMedium) } },
        trailingContent = { Icon(painterResource(R.drawable.ic_more_vert), "More for ${track.title}") },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}

@Composable
private fun EditRow(track: Track, index: Int, lifted: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    ListItem(
        headlineContent = { Text(track.title, maxLines = 1, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(track.artist, maxLines = 1) },
        leadingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton({}) { Icon(painterResource(R.drawable.ic_remove), "Remove ${track.title}", tint = scheme.error) }
                Artwork(track.thumbnail, 48.dp)
            }
        },
        trailingContent = { Icon(painterResource(R.drawable.ic_drag_handle), "Move ${track.title}") },
        colors = ListItemDefaults.colors(containerColor = if (lifted) scheme.surfaceContainerHighest else scheme.surfaceContainer),
        modifier = Modifier.padding(horizontal = 16.dp)
            .then(if (lifted) Modifier.shadow(8.dp, RoundedCornerShape(24.dp)) else Modifier)
            .clip(if (lifted) RoundedCornerShape(24.dp) else segmentShape(index, 5)),
    )
}

@Composable
private fun EditPage() = Page {
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton({}) { Icon(painterResource(R.drawable.ic_close), "Cancel") }
        Text("Edit playlist", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(start = 8.dp))
        Button({}, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(end = 8.dp)) { Text("Done") }
    }
    OutlinedTextField("Road trip", {}, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
    Section("5 songs")
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        EditRow(mixed[0], 0)
        EditRow(mixed[2], 1, lifted = true)
        EditRow(mixed[1], 2)
        EditRow(mixed[3], 3)
        EditRow(mixed[4], 4)
    }
    Text(
        "Hold a song and drag it to a new place.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(24.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FollowRow(title: String, subtitle: String, cover: String, status: String, fresh: Boolean = false, checking: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    ListItem(
        headlineContent = { Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1) },
        supportingContent = {
            Column {
                Text(subtitle, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                    when {
                        checking -> LoadingIndicator(Modifier.size(16.dp))
                        fresh -> Box(Modifier.size(8.dp).background(scheme.primary, CircleShape))
                        else -> Icon(painterResource(R.drawable.ic_download_done), null, Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
                    }
                    Text(status, style = MaterialTheme.typography.bodySmall, color = if (fresh) scheme.primary else scheme.onSurfaceVariant, maxLines = 1)
                }
            }
        },
        leadingContent = { Artwork(coverUrl(cover), 56.dp) },
        trailingContent = { Icon(painterResource(R.drawable.ic_more_vert), "More for $title") },
        colors = ListItemDefaults.colors(containerColor = scheme.surface),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LibraryPage() = Page {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Library", style = MaterialTheme.typography.displaySmallEmphasized, modifier = Modifier.weight(1f))
        IconButton({}) { Icon(painterResource(R.drawable.ic_settings), "Library settings") }
    }
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Triple("Liked songs", "5 songs", Triple(MaterialShapes.Sunny, R.drawable.ic_favorite, scheme.tertiaryContainer to scheme.tertiary)),
            Triple("Downloads", "3 songs", Triple(MaterialShapes.Cookie4Sided, R.drawable.ic_download_done, scheme.secondaryContainer to scheme.secondary)),
        ).forEach { (title, count, look) ->
            val (shape, icon, colors) = look
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(28.dp)).background(colors.first).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(48.dp).background(colors.second, shape.toShape()), contentAlignment = Alignment.Center) {
                    Icon(painterResource(icon), null, Modifier.size(24.dp), tint = scheme.surface)
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1)
                    Text(count, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    Section("Following")
    FollowRow("Harbor Nights", "Album · $BAND", "dawn", "1 new song · checked 2 h ago", fresh = true)
    FollowRow("Quiet Evenings", "Playlist · 32 songs", "lantern", "Up to date · checked 2 h ago")
    FollowRow("Paper Harbor", "Album · Mira Vale", "paper", "Checking for new songs", checking = true)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w822dp-h891dp-xxhdpi")
class PageMockups : MockupCase() {
    override val folder = "page-mockups"

    private fun phone(name: String, height: Dp = 891.dp, content: @Composable () -> Unit) = render(name, 411.dp, height, horizontal = true, content)

    @Test fun buttons() = phone("1_play_buttons") { ButtonsSheet() }

    @Test fun albumPage() = phone("2_album") { AlbumPage() }

    @Test fun playlistPage() = phone("2_playlist") { PlaylistPage() }

    @Test fun likedPage() = phone("3_liked") { LikedPage() }

    @Test fun downloadsMenu() = phone("3_downloads_menu") { DownloadsMenu() }

    @Test fun player() = phone("4_player") { PlayerPage() }

    @Test fun playerMenu() = phone("4_player_menu") { PlayerMenu() }

    @Test fun queue() = phone("5_queue") { QueuePage() }

    @Test fun swipe() = phone("6_swipe_to_queue") { SwipePage() }

    @Test fun editPlaylist() = phone("7_edit_playlist") { EditPage() }

    @Test fun library() = phone("8_library_following") { LibraryPage() }
}
