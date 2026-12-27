package app.muzik.ui.mockups

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.muzik.R
import app.muzik.data.model.Track
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.artwork.PlaylistCover
import app.muzik.ui.components.artwork.artworkShape
import app.muzik.ui.components.layout.TrackSkeleton
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.formatTime
import app.muzik.ui.components.layout.lengthLabel
import app.muzik.ui.fixtures.MockupCase
import app.muzik.ui.fixtures.coverUrl
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val BAND = "The Harbor Lights"

private val album = listOf(
    Track("iiiiiiiiii1", "Morning Light", BAND, "Harbor Nights", coverUrl("dawn"), 215),
    Track("iiiiiiiiii2", "Slow Tide", BAND, "Harbor Nights", coverUrl("dawn"), 187),
    Track("iiiiiiiiii3", "Breakwater", BAND, "Harbor Nights", coverUrl("dawn"), 231),
    Track("iiiiiiiiii4", "Ferry Lights", BAND, "Harbor Nights", coverUrl("dawn"), 258),
    Track("iiiiiiiiii5", "Paper Boats", BAND, "Harbor Nights", coverUrl("dawn"), 203),
)

private val mixed = listOf(
    Track("jjjjjjjjjj1", "Morning Light", BAND, null, coverUrl("dawn"), 215),
    Track("jjjjjjjjjj2", "Slow Tide", BAND, null, coverUrl("tide"), 187),
    Track("jjjjjjjjjj3", "Paper Boats", "Mira Vale", null, coverUrl("paper"), 242),
    Track("jjjjjjjjjj4", "Lanterns", "Mira Vale", null, coverUrl("lantern"), 199),
)

@Composable
private fun Page(modifier: Modifier = Modifier.fillMaxSize(), content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState()).padding(bottom = 24.dp), content = content)
}

@Composable
private fun Bar(title: String, close: Boolean = false, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton({}) { Icon(painterResource(if (close) R.drawable.ic_close else R.drawable.ic_arrow_back), if (close) "Cancel" else "Back") }
        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 8.dp))
        action()
    }
}

@Composable
private fun Section(text: String, action: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
        action()
    }
}

@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), content = content)
}

@Composable
private fun rowColors() = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

@Composable
private fun Mark(shape: Shape, icon: Int, container: Color, content: Color, size: Dp = 48.dp) {
    Box(Modifier.size(size).background(container, shape), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(size / 2), tint = content)
    }
}

@Composable
private fun SmallButton(label: String, icon: Int, primary: Boolean = false) {
    val height = ButtonDefaults.ExtraSmallContainerHeight
    val padding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)
    val content: @Composable RowScope.() -> Unit = {
        Icon(painterResource(icon), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
        Text(label, Modifier.padding(start = 4.dp), style = ButtonDefaults.textStyleFor(height))
    }
    if (primary) {
        Button({}, Modifier.heightIn(height), contentPadding = padding, content = content)
    } else {
        FilledTonalButton({}, Modifier.heightIn(height), contentPadding = padding, content = content)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LibraryTop(liked: Int, downloaded: Int) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Library", style = MaterialTheme.typography.displaySmallEmphasized, modifier = Modifier.weight(1f))
        IconButton({}) { Icon(painterResource(R.drawable.ic_settings), "Settings") }
    }
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(Modifier.weight(1f), RoundedCornerShape(28.dp), scheme.tertiaryContainer, scheme.onTertiaryContainer) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Mark(MaterialShapes.Sunny.toShape(), R.drawable.ic_favorite, scheme.tertiary, scheme.onTertiary)
                Column {
                    Text("Liked songs", style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1)
                    Text(count(liked, "song"), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Surface(Modifier.weight(1f), RoundedCornerShape(28.dp), scheme.secondaryContainer, scheme.onSecondaryContainer) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Mark(MaterialShapes.Cookie4Sided.toShape(), R.drawable.ic_download_done, scheme.secondary, scheme.onSecondary)
                Column {
                    Text("Downloads", style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1)
                    Text(count(downloaded, "song"), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun PlaylistRow(index: Int, of: Int, name: String, tracks: List<Track>) {
    SegmentedListItem(
        onClick = {},
        shapes = ListItemDefaults.segmentedShapes(index, of),
        colors = rowColors(),
        leadingContent = { PlaylistCover(tracks, 56.dp) },
        supportingContent = { Text(listOfNotNull(count(tracks.size, "song"), lengthLabel(tracks)).joinToString(" · ")) },
    ) { Text(name, maxLines = 1, style = MaterialTheme.typography.titleMedium) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FollowRow(index: Int, of: Int, title: String, subtitle: String, cover: String, status: String, added: Int = 0, checking: Boolean = false, selected: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    SegmentedListItem(
        selected = selected,
        onClick = {},
        shapes = ListItemDefaults.segmentedShapes(index, of),
        colors = rowColors(),
        leadingContent = { Artwork(coverUrl(cover), 56.dp) },
        supportingContent = {
            Column {
                Text(subtitle, maxLines = 1)
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (checking) {
                        LoadingIndicator(Modifier.size(16.dp))
                    } else {
                        Icon(painterResource(R.drawable.ic_download_done), null, Modifier.size(16.dp))
                    }
                    Text(status, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        trailingContent = {
            if (added > 0) {
                Badge(containerColor = scheme.primary, contentColor = scheme.onPrimary) {
                    Text("$added new", Modifier.padding(horizontal = 4.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium)
                }
            }
        },
    ) { Text(title, maxLines = 1, style = MaterialTheme.typography.titleMedium) }
}

@Composable
private fun LibraryLists(selected: Boolean = false) {
    Section("Playlists") {
        SmallButton("Import", R.drawable.ic_upload)
        SmallButton("New", R.drawable.ic_add, primary = true)
    }
    Group {
        PlaylistRow(0, 2, "Road trip", mixed)
        PlaylistRow(1, 2, "Late drive", mixed.reversed().take(3))
    }
    Section("Following")
    Group {
        FollowRow(0, 3, "Harbor Nights", "Album · $BAND", "dawn", "Checked 2 hours ago", added = 1, selected = selected)
        FollowRow(1, 3, "Quiet Evenings", "Playlist · 32 songs", "lantern", "Up to date · checked 2 hours ago")
        FollowRow(2, 3, "Paper Harbor", "Album · Mira Vale", "paper", "Checking for new songs", checking = true)
    }
}

@Composable
private fun LibraryPage() = Page {
    LibraryTop(5, 3)
    LibraryLists()
}

@Composable
private fun EmptyCard(shape: Shape, icon: Int, title: String, text: String, actions: @Composable RowScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(color = scheme.surfaceContainerLow, shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Mark(shape, icon, scheme.primaryContainer, scheme.onPrimaryContainer, 56.dp)
                Column {
                    Text(title, style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyLibraryPage() = Page {
    LibraryTop(0, 0)
    Section("Playlists")
    EmptyCard(MaterialShapes.Clover4Leaf.toShape(), R.drawable.ic_playlist_add, "No playlists yet", "Make one, or bring one from YouTube, Spotify, or a CSV file.") {
        SmallButton("New playlist", R.drawable.ic_add, primary = true)
        SmallButton("Import", R.drawable.ic_upload)
    }
    Section("Following")
    EmptyCard(MaterialShapes.Cookie9Sided.toShape(), R.drawable.ic_notifications_outline, "Nothing followed yet", "Tap the bell on an album or playlist. Muzik then downloads its new songs.") {
        SmallButton("Find music", R.drawable.ic_search)
    }
}

@Composable
private fun SettingRow(index: Int, of: Int, icon: Int, title: String, text: String, trailing: (@Composable () -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    SegmentedListItem(
        onClick = {},
        shapes = ListItemDefaults.segmentedShapes(index, of),
        colors = rowColors(),
        leadingContent = { Mark(CircleShape, icon, scheme.secondaryContainer, scheme.onSecondaryContainer, 40.dp) },
        supportingContent = { Text(text) },
        trailingContent = trailing,
    ) { Text(title, style = MaterialTheme.typography.titleMedium) }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 32.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
    )
}

@Composable
private fun SettingsPage() = Page {
    val scheme = MaterialTheme.colorScheme
    Bar("Settings")
    GroupLabel("Music")
    Group { SettingRow(0, 1, R.drawable.ic_queue_music, "Suggestions", "Learns from skips · 2 hidden") }
    GroupLabel("Your library")
    Group {
        SettingRow(0, 2, R.drawable.ic_upload, "Save backup", "Liked songs, playlists, follows, and play history")
        SettingRow(1, 2, R.drawable.ic_history, "Restore backup", "Adds a backup file to this library")
    }
    Row(Modifier.padding(start = 32.dp, end = 32.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(painterResource(R.drawable.ic_download_done), null, Modifier.size(16.dp), tint = scheme.primary)
        Text("Backup saved: 5 liked songs, 2 playlists, 3 follows.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
    Row(Modifier.padding(start = 32.dp, end = 32.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(painterResource(R.drawable.ic_info), null, Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
        Text("A backup does not hold downloads. Restored follows download again.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
    GroupLabel("About")
    Group {
        SettingRow(0, 2, R.drawable.ic_music_note, "Muzik 1.1.0", "Up to date · checked today") { SmallButton("Check", R.drawable.ic_download) }
        SettingRow(1, 2, R.drawable.ic_ios_share, "Source code and licenses", "GPL-3.0 · github.com/kacigaya/muzik")
    }
}

@Composable
private fun SourceCard(shape: Shape, icon: Int, title: String, text: String, content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(color = scheme.surfaceContainer, shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Mark(shape, icon, scheme.primaryContainer, scheme.onPrimaryContainer, 56.dp)
                Column {
                    Text(title, style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.semantics { heading() })
                    Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ImportSourcePage() = Page {
    val scheme = MaterialTheme.colorScheme
    Bar("Import playlist")
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SourceCard(MaterialShapes.Clover4Leaf.toShape(), R.drawable.ic_playlist_add, "From a link", "YouTube or a public Spotify playlist") {
            OutlinedTextField(
                "",
                {},
                label = { Text("Playlist link") },
                trailingIcon = { TextButton({}, Modifier.padding(end = 4.dp)) { Text("Paste") } },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Button({}, modifier = Modifier.fillMaxWidth().heightIn(ButtonDefaults.MediumContainerHeight), enabled = false, shapes = ButtonDefaults.shapes()) {
                Text("Load playlist", style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight))
            }
        }
        SourceCard(MaterialShapes.Cookie4Sided.toShape(), R.drawable.ic_upload, "From a CSV file", "The file needs title and artist columns") {
            FilledTonalButton({}, modifier = Modifier.fillMaxWidth().heightIn(ButtonDefaults.MediumContainerHeight), shapes = ButtonDefaults.shapes()) {
                Text("Choose file", style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight))
            }
        }
        Row(Modifier.padding(horizontal = 32.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
            Text("For Spotify and CSV playlists, Muzik sends each song title and artist to YouTube to find a match.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MatchRow(index: Int, of: Int, track: Track, checked: Boolean = true, note: String? = null, toggle: Boolean = true) {
    SegmentedListItem(
        onClick = {},
        shapes = ListItemDefaults.segmentedShapes(index, of),
        colors = rowColors(),
        leadingContent = { Artwork(track.thumbnail, 56.dp) },
        supportingContent = {
            Column {
                Text(track.artist, maxLines = 1)
                if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        trailingContent = if (toggle) ({ Checkbox(checked, null) }) else null,
    ) { Text(track.title, maxLines = 1, style = MaterialTheme.typography.titleMedium) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ImportLoadingPage() = Page {
    val scheme = MaterialTheme.colorScheme
    Bar("Import playlist")
    Surface(color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer, shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LoadingIndicator(Modifier.size(56.dp))
                Column {
                    Text("Finding songs", style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.semantics { heading() })
                    Text("3 of 12 · Summer evenings", style = MaterialTheme.typography.bodyMedium)
                }
            }
            LinearWavyProgressIndicator(progress = { 0.25f }, Modifier.fillMaxWidth(), color = scheme.primary, trackColor = scheme.primary.copy(alpha = 0.24f))
            TextButton({}, Modifier.align(Alignment.End)) { Text("Cancel") }
        }
    }
    Section("Found so far")
    Group { mixed.take(3).forEachIndexed { index, track -> MatchRow(index, 3, track, toggle = false) } }
    TrackSkeleton(3, Modifier.padding(top = 8.dp))
}

@Composable
private fun ImportReviewPage() = Page {
    val scheme = MaterialTheme.colorScheme
    Bar("Import playlist", close = true) {
        Button({}, modifier = Modifier.padding(end = 12.dp), shapes = ButtonDefaults.shapes()) { Text("Save 3 songs") }
    }
    Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Summer evenings", style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 2, modifier = Modifier.semantics { heading() })
            Text("4 of 5 songs found", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
        }
        IconButton({}) { Icon(painterResource(R.drawable.ic_edit), "Rename playlist") }
    }
    Section("No match · 1")
    Group {
        SegmentedListItem(
            onClick = {},
            shapes = ListItemDefaults.segmentedShapes(0, 1),
            colors = rowColors(),
            leadingContent = {
                Box(Modifier.size(56.dp).border(2.dp, scheme.outlineVariant, artworkShape(56.dp)), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_music_note), null, tint = scheme.outline)
                }
            },
            supportingContent = { Text("Mira Vale") },
            trailingContent = { SmallButton("Find", R.drawable.ic_search, primary = true) },
        ) { Text("After Dark", maxLines = 1, style = MaterialTheme.typography.titleMedium) }
    }
    Text(
        "Find it yourself, or save the playlist without it.",
        style = MaterialTheme.typography.bodyMedium,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 8.dp),
    )
    Section("Found · 4") { TextButton({}) { Text("Start over") } }
    Group {
        MatchRow(0, 4, mixed[0])
        MatchRow(1, 4, mixed[1], note = "Matched to Slow Tide (Live) · $BAND")
        MatchRow(2, 4, mixed[2])
        MatchRow(3, 4, mixed[3], checked = false)
    }
}

@Composable
private fun RailItem(icon: Int, label: String, selected: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(56.dp, 32.dp).background(if (selected) scheme.secondaryContainer else Color.Transparent, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant)
        }
        Text(label, style = if (selected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium, color = if (selected) scheme.onSurface else scheme.onSurfaceVariant)
    }
}

@Composable
private fun AlbumRow(index: Int, of: Int, track: Track) {
    SegmentedListItem(
        onClick = {},
        shapes = ListItemDefaults.segmentedShapes(index, of),
        colors = rowColors(),
        leadingContent = {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { Text("${index + 1}", style = MaterialTheme.typography.titleMedium) }
        },
        supportingContent = { Text(formatTime(track.durationSeconds * 1000L)) },
        trailingContent = { Icon(painterResource(R.drawable.ic_more_vert), "More for ${track.title}") },
    ) { Text(track.title, maxLines = 1, style = MaterialTheme.typography.titleMedium) }
}

@Composable
private fun LargePane() {
    val scheme = MaterialTheme.colorScheme
    val pane = RoundedCornerShape(28.dp)
    Row(Modifier.fillMaxSize().background(scheme.surfaceContainer).padding(vertical = 16.dp)) {
        Column(Modifier.width(96.dp).padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            RailItem(R.drawable.ic_home, "Home")
            RailItem(R.drawable.ic_search, "Search")
            RailItem(R.drawable.ic_library_music, "Library", selected = true)
        }
        Page(Modifier.width(420.dp).fillMaxHeight().clip(pane)) {
            LibraryTop(5, 3)
            LibraryLists(selected = true)
        }
        Page(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 16.dp).clip(pane)) {
            Row(Modifier.padding(32.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                Artwork(coverUrl("dawn"), 232.dp)
                Column {
                    Text("Album", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    Text("Harbor Nights", style = MaterialTheme.typography.displaySmallEmphasized, maxLines = 2, modifier = Modifier.semantics { heading() })
                    Text("$BAND · 5 songs · 18 min", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    val height = ButtonDefaults.MediumContainerHeight
                    val padding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)
                    Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button({}, modifier = Modifier.heightIn(height), shapes = ButtonDefaults.shapes(), contentPadding = padding) {
                            Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
                            Text("Play", Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)), style = ButtonDefaults.textStyleFor(height))
                        }
                        FilledTonalButton({}, modifier = Modifier.heightIn(height), shapes = ButtonDefaults.shapes(), contentPadding = padding) {
                            Icon(painterResource(R.drawable.ic_shuffle), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
                            Text("Shuffle", Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)), style = ButtonDefaults.textStyleFor(height))
                        }
                        FilledTonalIconButton({}, modifier = Modifier.size(height), shapes = IconButtonDefaults.shapes()) { Icon(painterResource(R.drawable.ic_download), "Download album") }
                        FilledTonalIconButton({}, modifier = Modifier.size(height), shapes = IconButtonDefaults.shapes()) { Icon(painterResource(R.drawable.ic_notifications_active), "Stop following album") }
                    }
                }
            }
            Group { album.forEachIndexed { index, track -> AlbumRow(index, album.size, track) } }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w822dp-h891dp-xxhdpi")
class LibraryMockups : MockupCase() {
    override val folder = "library-mockups"

    private fun phone(name: String, content: @Composable () -> Unit) = render(name, 411.dp, 891.dp, horizontal = true, content)

    @Test fun library() = phone("1_library") { LibraryPage() }

    @Test fun emptyLibrary() = phone("2_library_empty") { EmptyLibraryPage() }

    @Test fun settings() = phone("3_settings") { SettingsPage() }

    @Test fun importSource() = phone("4_import_source") { ImportSourcePage() }

    @Test fun importLoading() = phone("5_import_loading") { ImportLoadingPage() }

    @Test fun importReview() = phone("6_import_review") { ImportReviewPage() }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w1280dp-h1600dp-xhdpi")
class LargeLibraryMockups : MockupCase() {
    override val folder = "library-mockups"

    @Test fun pane() = render("7_large_pane", 1280.dp, 800.dp, horizontal = false) { LargePane() }
}
