@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.library

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import app.muzik.R
import app.muzik.data.model.CollectionKind
import app.muzik.data.model.toArtist
import app.muzik.download.FollowStatus
import app.muzik.ui.ArtistKey
import app.muzik.ui.CollectionKey
import app.muzik.ui.DownloadsKey
import app.muzik.ui.ImportPlaylistKey
import app.muzik.ui.LikedKey
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.PlaylistKey
import app.muzik.ui.SettingsKey
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.artwork.PlaylistCover
import app.muzik.ui.components.dialogs.NameDialog
import app.muzik.ui.components.layout.Screen
import app.muzik.ui.components.layout.SmallTonalButton
import app.muzik.ui.components.layout.WholeWords
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.lengthLabel
import app.muzik.ui.components.layout.listPadding
import app.muzik.ui.components.layout.sectionTitle
import app.muzik.ui.components.tracks.LocalDownloadInfo
import app.muzik.ui.components.tracks.owner
import app.muzik.ui.theme.rowTitle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LibraryScreen(model: MuzikViewModel, selected: NavKey?, open: (NavKey) -> Unit, onSearch: () -> Unit) {
    val likes by model.likes.collectAsStateWithLifecycle()
    val downloaded by model.downloadedTracks.collectAsStateWithLifecycle()
    val playlists by model.playlists.collectAsStateWithLifecycle()
    val follows by model.follows.collectAsStateWithLifecycle()
    val statuses by model.followStatuses.collectAsStateWithLifecycle()
    var creating by rememberSaveable { mutableStateOf(false) }
    val import = { model.imports.reset(); open(ImportPlaylistKey) }
    Screen("Library", null, large = true, actions = {
        WithTooltip("Settings", below = true) { IconButton({ open(SettingsKey) }) { Icon(painterResource(R.drawable.ic_settings), "Settings") } }
    }) { modifier ->
        LazyVerticalGrid(GridCells.Fixed(1), modifier, contentPadding = listPadding()) {
            full("collections") {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LibraryCard(
                        "Liked songs", count(likes.size, "song"), R.drawable.ic_favorite, MaterialShapes.Sunny.toShape(),
                        MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer,
                        MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.onTertiary, Modifier.weight(1f),
                    ) { open(LikedKey) }
                    LibraryCard(
                        "Downloads", LocalDownloadInfo.current.value.run { batch?.let { if (online) label else "Waiting for a connection" } } ?: count(downloaded.size, "song"), R.drawable.ic_download_done, MaterialShapes.Cookie4Sided.toShape(),
                        MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer,
                        MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.onSecondary, Modifier.weight(1f),
                    ) { open(DownloadsKey) }
                }
            }
            full("title-Playlists") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val title = MaterialTheme.typography.headlineMediumEmphasized
                    Text("Playlists", style = title, autoSize = WholeWords(title.fontSize, 14.sp), modifier = Modifier.weight(1f).semantics { heading() })
                    if (playlists.isNotEmpty()) {
                        SmallTonalButton("Import", R.drawable.ic_upload, "Import playlist", onClick = import)
                        SmallTonalButton("New", R.drawable.ic_add, "New playlist", primary = true) { creating = true }
                    }
                }
            }
            if (playlists.isEmpty()) {
                full("no-playlists") {
                    EmptyState(MaterialShapes.Clover4Leaf.toShape(), R.drawable.ic_playlist_add, "No playlists yet", "Make one, or bring one from YouTube, Spotify, or a CSV file.") {
                        SmallTonalButton("New playlist", R.drawable.ic_add, "New playlist", primary = true) { creating = true }
                        SmallTonalButton("Import", R.drawable.ic_upload, "Import playlist", onClick = import)
                    }
                }
            }
            itemsIndexed(playlists, key = { _, playlist -> "playlist-${playlist.id}" }) { index, playlist ->
                val tracks by remember(playlist.id) { model.playlistTracks(playlist.id) }.collectAsStateWithLifecycle(emptyList())
                SegmentedListItem(
                    selected = selected == PlaylistKey(playlist.id),
                    onClick = { open(PlaylistKey(playlist.id)) },
                    shapes = ListItemDefaults.segmentedShapes(index, playlists.size),
                    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surface),
                    leadingContent = { Box(Modifier.padding(end = 4.dp)) { PlaylistCover(tracks, 56.dp) } },
                    supportingContent = { Text(listOfNotNull(count(playlist.size, "song"), lengthLabel(tracks)).joinToString(" · ")) },
                ) { Text(playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle) }
            }
            sectionTitle("Following")
            if (follows.isEmpty()) {
                full("no-follows") {
                    EmptyState(MaterialShapes.Cookie9Sided.toShape(), R.drawable.ic_notifications_outline, "Nothing followed yet", "Tap Follow on an album, playlist, or artist. Muzik then downloads new songs.") {
                        SmallTonalButton("Find music", R.drawable.ic_search, "Find music", onClick = onSearch)
                    }
                }
            }
            itemsIndexed(follows, key = { _, collection -> "follow-${collection.id}" }) { index, collection ->
                val artist = collection.kind == CollectionKind.ARTIST
                val status = statuses[collection.id] ?: FollowStatus()
                val fresh = !status.checking && status.checkedAt > 0 && status.added > 0
                SegmentedListItem(
                    selected = ((selected as? CollectionKey)?.collection?.id ?: (selected as? ArtistKey)?.artist?.id) == collection.id,
                    onClick = { open(if (artist) ArtistKey(collection.toArtist()) else CollectionKey(collection)) },
                    shapes = ListItemDefaults.segmentedShapes(index, follows.size),
                    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surface),
                    leadingContent = { Box(Modifier.padding(end = 4.dp)) { Artwork(collection.thumbnail, 56.dp, if (artist) Modifier.clip(CircleShape) else Modifier) } },
                    supportingContent = {
                        Column {
                            val kind = when (collection.kind) {
                                CollectionKind.ALBUM -> "Album"
                                CollectionKind.PLAYLIST -> "Playlist"
                                CollectionKind.ARTIST -> "Artist"
                            }
                            Text(listOf(kind, collection.owner).filter { it.isNotEmpty() }.joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            FollowStatusLine(status)
                        }
                    },
                    trailingContent = if (fresh) {
                        {
                            Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                                Text("${status.added} new", Modifier.padding(horizontal = 4.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    } else {
                        null
                    },
                ) { Text(collection.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle) }
            }
        }
    }
    if (creating) NameDialog("New playlist", confirm = "Create", onDismiss = { creating = false }) {
        model.createPlaylist(it)
        creating = false
    }
}

@Composable
private fun EmptyState(shape: Shape, icon: Int, title: String, text: String, actions: @Composable RowScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(56.dp).background(scheme.primaryContainer, shape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = scheme.onPrimaryContainer)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.rowTitle)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FollowStatusLine(status: FollowStatus) {
    val scheme = MaterialTheme.colorScheme
    val now = System.currentTimeMillis()
    val checked = if (now - status.checkedAt < 60_000) "checked just now" else "checked ${DateUtils.getRelativeTimeSpanString(status.checkedAt, now, DateUtils.MINUTE_IN_MILLIS)}"
    val fresh = !status.checking && status.checkedAt > 0 && status.added > 0
    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        when {
            status.checking -> LoadingIndicator(Modifier.size(16.dp))
            status.checkedAt > 0 -> Icon(painterResource(R.drawable.ic_download_done), null, Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
        }
        Text(
            when {
                status.checking -> "Checking for new songs"
                fresh -> checked.replaceFirstChar { it.uppercase() }
                status.checkedAt > 0 -> "Up to date · $checked"
                else -> "Not checked yet"
            },
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LibraryCard(
    title: String,
    subtitle: String,
    icon: Int,
    iconShape: Shape,
    container: Color,
    content: Color,
    iconContainer: Color,
    iconContent: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Surface(onClick, modifier, shape = RoundedCornerShape(28.dp), color = container, contentColor = content) {
        Row(Modifier.padding(start = 14.dp, end = 8.dp, top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(48.dp).background(iconContainer, iconShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, tint = iconContent)
            }
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmallEmphasized.copy(fontSize = 18.sp, lineHeight = 24.sp),
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 18.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
