package app.muzik.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import app.muzik.R
import app.muzik.data.discovery.mergeSearchSuggestions
import app.muzik.data.model.Artist
import app.muzik.data.model.DownloadState
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.artwork.artworkShape
import app.muzik.ui.theme.rowTitle

internal data class SearchPreviewState(
    val query: String = "",
    val library: Loadable<List<Track>> = Loadable.Idle,
    val songs: Loadable<List<Track>> = Loadable.Idle,
    val albums: Loadable<List<MusicCollection>> = Loadable.Idle,
    val artists: Loadable<List<Artist>> = Loadable.Idle,
    val terms: Loadable<List<String>> = Loadable.Idle,
) {
    fun suggestions(recent: List<String>): List<String> =
        mergeSearchSuggestions(query, recent, (terms as? Loadable.Ready)?.value.orEmpty())
}

internal val SearchPreviewWidth = 600.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SearchPreview(
    model: MuzikViewModel,
    query: String,
    typed: String,
    recent: List<String>,
    bottomInset: Dp,
    submit: (String) -> Unit,
    open: (MusicCollection) -> Unit,
    openArtist: (Artist) -> Unit,
    edit: (String) -> Unit,
    hideKeyboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loaded by model.search.preview.collectAsStateWithLifecycle()
    val preview = loaded.takeIf { it.query == query } ?: SearchPreviewState(
        query, library = Loadable.Loading, songs = Loadable.Loading, albums = Loadable.Loading, artists = Loadable.Loading,
    )
    LaunchedEffect(loaded.query) { if (loaded.query != query) model.search.suggest(query) }
    val library = (preview.library as? Loadable.Ready)?.value.orEmpty()
    val online = (preview.songs as? Loadable.Ready)?.value.orEmpty()
    val songs = online.distinctBy { it.id }.filter { song -> library.none { it.id == song.id } }.take(3)
    val albums = (preview.albums as? Loadable.Ready)?.value.orEmpty().distinctBy { it.id }
    val artist = (preview.artists as? Loadable.Ready)?.value?.firstOrNull()
    val artistPending = preview.artists == Loadable.Loading
    val terms = preview.suggestions(recent)
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val pending = preview.library == Loadable.Loading || preview.songs == Loadable.Loading || preview.albums == Loadable.Loading
    val firstLibrary = library.firstOrNull()
    val firstSong = songs.firstOrNull()?.takeIf { firstLibrary == null && preview.library != Loadable.Loading }
    val firstAlbum = albums.firstOrNull()?.takeIf { firstLibrary == null && firstSong == null && !pending }
    val secondAlbum = albums.getOrNull(if (firstAlbum == null) 0 else 1)
    val secondSong = songs.getOrNull(if (firstSong == null) 0 else 1)?.takeUnless { pending || secondAlbum != null }
    val hasPreview = firstLibrary != null || firstSong != null || firstAlbum != null || artist != null || pending || artistPending
    val status = when {
        pending || artistPending -> null
        online.isEmpty() && albums.isEmpty() && artist == null &&
            (preview.songs is Loadable.Failed || preview.albums is Loadable.Failed || preview.artists is Loadable.Failed) ->
            "Online matches unavailable"
        !hasPreview && preview.library is Loadable.Failed -> "Library matches unavailable"
        !hasPreview -> "No songs, albums, or artists found"
        else -> null
    }
    val play: (List<Track>, Int) -> Unit = { tracks, index ->
        hideKeyboard()
        model.play(tracks, index, PlaySource.SEARCH)
    }
    val lines = if (LocalDensity.current.fontScale > 1.3f) 2 else 1
    val typography = MaterialTheme.typography
    val rowHeight = with(LocalDensity.current) {
        maxOf(64.dp, (typography.titleMedium.lineHeight.toDp() + typography.bodyMedium.lineHeight.toDp()) * lines + 16.dp)
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = SearchPreviewWidth).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp + bottomInset),
        ) {
            item("music-heading") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Songs, albums, and artists",
                        Modifier.weight(1f).semantics {
                            heading()
                            liveRegion = LiveRegionMode.Polite
                            if (pending || artistPending) stateDescription = "Loading music matches"
                        },
                        style = typography.titleMediumEmphasized,
                    )
                    TextButton(onClick = { submit(typed) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("See all") }
                }
            }
            if (hasPreview) {
                item("music-preview") {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            when {
                                firstLibrary != null -> LibraryPreviewRow(firstLibrary, liked, downloads, rowHeight, lines) {
                                    play(library, 0)
                                }
                                firstSong != null -> MusicPreviewRow(firstSong.title, "Song · ${firstSong.artist}", firstSong.thumbnail, true, rowHeight, lines) {
                                    play(songs, 0)
                                }
                                firstAlbum != null -> AlbumPreviewRow(firstAlbum, rowHeight, lines, open)
                                pending -> PreviewSkeleton(rowHeight)
                            }
                            when {
                                secondAlbum != null -> AlbumPreviewRow(secondAlbum, rowHeight, lines, open)
                                secondSong != null -> MusicPreviewRow(secondSong.title, "Song · ${secondSong.artist}", secondSong.thumbnail, true, rowHeight, lines) {
                                    play(songs, if (firstSong == null) 0 else 1)
                                }
                                pending -> PreviewSkeleton(rowHeight)
                            }
                            if (artist != null) {
                                MusicPreviewRow(
                                    artist.name, "Artist", artist.thumbnail, false, rowHeight, lines,
                                    coverShape = CircleShape, actionLabel = "Open artist",
                                ) { openArtist(artist) }
                            } else if (artistPending) {
                                PreviewSkeleton(rowHeight, CircleShape)
                            }
                        }
                    }
                }
            }
            if (status != null) {
                item("music-status") {
                    Text(
                        status,
                        Modifier.padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = typography.bodyMedium,
                    )
                }
            }
            if (terms.isNotEmpty()) item("terms-heading") { PreviewHeading("Suggestions") }
            items(terms, key = { "term-$it" }) { term ->
                val past = recent.any { it.equals(term, ignoreCase = true) }
                SearchTermRow(
                    term, typed, past,
                    onClick = { submit(term) },
                    onRemove = if (past) ({ model.search.removeRecent(term) }) else null,
                    onEdit = if (past) null else ({ edit(term) }),
                    compact = true,
                )
            }
            if (library.size > 1) {
                item("library-heading") { PreviewHeading("In your library") }
                itemsIndexed(library.drop(1), key = { _, track -> "library-${track.id}" }) { index, track ->
                    LibraryPreviewRow(track, liked, downloads, rowHeight, lines) {
                        play(library, index + 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PreviewHeading(title: String) {
    Text(
        title, Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMediumEmphasized,
    )
}

@Composable
private fun LibraryPreviewRow(track: Track, liked: Set<String>, downloads: Map<String, DownloadState>, height: Dp, lines: Int, play: () -> Unit) {
    val where = when {
        downloads[track.id] == DownloadState.DONE -> "Downloaded"
        track.id in liked -> "Liked"
        else -> "In a playlist"
    }
    MusicPreviewRow(track.title, "$where · ${track.artist}", track.thumbnail, true, height, lines, click = play)
}

@Composable
private fun AlbumPreviewRow(album: MusicCollection, height: Dp, lines: Int, open: (MusicCollection) -> Unit) {
    MusicPreviewRow(album.title, "Album · ${album.subtitle}", album.thumbnail, false, height, lines) { open(album) }
}

@Composable
private fun MusicPreviewRow(
    title: String,
    subtitle: String,
    thumbnail: String?,
    playable: Boolean,
    height: Dp,
    lines: Int,
    coverShape: Shape = artworkShape(40.dp),
    actionLabel: String = if (playable) "Play" else "Open album",
    click: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = height)
            .clickable(role = Role.Button, onClickLabel = actionLabel, onClick = click)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(thumbnail, 40.dp, shape = coverShape)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.rowTitle, maxLines = lines, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = lines, overflow = TextOverflow.Ellipsis,
            )
        }
        if (playable) Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.padding(4.dp))
    }
}

@Composable
private fun PreviewSkeleton(height: Dp, coverShape: Shape = artworkShape(40.dp)) {
    Box(Modifier.clearAndSetSemantics {}) {
        Skeleton(stringResource(R.string.loading)) {
            Row(
                Modifier.fillMaxWidth().height(height).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Bone(Modifier.size(40.dp), coverShape)
                Column(Modifier.widthIn(max = 136.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Bone(Modifier.fillMaxWidth().height(14.dp))
                    Bone(Modifier.fillMaxWidth(0.7f).height(10.dp))
                }
            }
        }
    }
}
