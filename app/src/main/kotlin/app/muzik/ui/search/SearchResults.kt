@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import app.muzik.R
import app.muzik.data.discovery.TopResult
import app.muzik.data.discovery.songsBy
import app.muzik.data.discovery.topResult
import app.muzik.data.model.Artist
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.PlaySource
import app.muzik.data.remote.youtube.SearchResults
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.ArtistCard
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.artwork.artworkShape
import app.muzik.ui.components.layout.BoneLine
import app.muzik.ui.components.layout.CarouselSkeleton
import app.muzik.ui.components.layout.GRID
import app.muzik.ui.components.layout.Message
import app.muzik.ui.components.layout.SongSkeleton
import app.muzik.ui.components.layout.TOP_SONG_BONES
import app.muzik.ui.components.layout.WholeWords
import app.muzik.ui.components.layout.boneFace
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.listPadding
import app.muzik.ui.components.layout.sectionTitle
import app.muzik.ui.components.tracks.PlayButton
import app.muzik.ui.components.tracks.SongGroup
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.components.tracks.TrackRow
import app.muzik.ui.components.tracks.tracks
import app.muzik.ui.theme.rowTitle

@Composable
internal fun SearchResultList(
    model: MuzikViewModel,
    search: Loadable<SearchResults>,
    query: String,
    filter: SearchFilter,
    onFilter: (SearchFilter) -> Unit,
    actions: TrackActions,
    open: (MusicCollection) -> Unit,
    openArtist: (Artist) -> Unit,
    modifier: Modifier,
) {
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val downloadMatches by model.search.downloadMatches.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val current = player.current?.id
    val paused = !player.playing
    val grid = rememberSaveable(query, saver = LazyGridState.Saver) { LazyGridState() }
    LazyVerticalGrid(GRID, modifier.fillMaxSize(), grid, contentPadding = listPadding()) {
        when (search) {
            Loadable.Idle -> Unit
            Loadable.Loading -> searchSkeleton()
            is Loadable.Failed -> {
                full("failed") { SearchFailed(search.message) { model.search.submit(query) } }
                if (downloadMatches.isNotEmpty()) {
                    sectionTitle("Downloads that match")
                    itemsIndexed(downloadMatches, key = { _, track -> "download-${track.id}" }, span = { _, _ -> GridItemSpan(maxLineSpan) }) { index, track ->
                        TrackRow(
                            track, track.id in liked, downloads[track.id], track.id == current, actions,
                            onClick = { model.play(downloadMatches, index, source = PlaySource.SEARCH) },
                            paused = paused,
                        )
                    }
                }
            }
            is Loadable.Ready -> {
                val results = search.value
                val counts = mapOf(
                    SearchFilter.Songs to results.songs.size,
                    SearchFilter.Albums to results.albums.size,
                    SearchFilter.Artists to results.artists.size,
                    SearchFilter.Playlists to results.playlists.size,
                )
                if (counts.values.all { it == 0 }) {
                    full("empty") { Message("No results for \"$query\". Check the spelling or try other words.") }
                    return@LazyVerticalGrid
                }
                full("filters") {
                    SearchFilters(SearchFilter.entries.filter { it == SearchFilter.All || (counts[it] ?: 0) > 0 }, filter, onFilter = onFilter)
                }
                when (filter) {
                    SearchFilter.All -> {
                        val top = topResult(query, results)
                        if (top != null) {
                            val songs = when (top) {
                                is TopResult.SongResult -> results.songs
                                is TopResult.ArtistResult -> songsBy(top.artist.name, results.songs)
                                is TopResult.AlbumResult -> emptyList()
                            }
                            full("top") {
                                TopResultCard(
                                    top,
                                    onPlay = if (songs.isEmpty()) null else ({ model.play(songs, 0, source = PlaySource.SEARCH) }),
                                    onSecond = when {
                                        top is TopResult.SongResult -> ({ actions.onPlayNext(top.track) })
                                        songs.isEmpty() -> null
                                        else -> ({ model.play(songs.shuffled(), source = PlaySource.SEARCH) })
                                    },
                                ) {
                                    when (top) {
                                        is TopResult.ArtistResult -> openArtist(top.artist)
                                        is TopResult.AlbumResult -> open(top.album)
                                        is TopResult.SongResult -> model.play(songs, 0, source = PlaySource.SEARCH)
                                    }
                                }
                            }
                        }
                        val skip = if (top is TopResult.SongResult) 1 else 0
                        if (results.songs.size > skip) {
                            searchSection("Songs", results.songs.size > skip + 4) { onFilter(SearchFilter.Songs) }
                            full("songs") { SongGroup(model, results.songs, liked, downloads, current, paused, actions, PlaySource.SEARCH, skip = skip, limit = 4) }
                        }
                        if (results.albums.isNotEmpty()) {
                            searchSection("Albums", results.albums.size > 1) { onFilter(SearchFilter.Albums) }
                            full("row-albums") { CollectionCarousel(results.albums, open) }
                        }
                        if (results.artists.isNotEmpty()) {
                            searchSection("Artists", results.artists.size > 1) { onFilter(SearchFilter.Artists) }
                            full("row-artists") {
                                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    items(results.artists, key = { it.id }) { artist -> ArtistCard(artist) { openArtist(artist) } }
                                }
                            }
                        }
                        if (results.playlists.isNotEmpty()) {
                            searchSection("Playlists", results.playlists.size > 1) { onFilter(SearchFilter.Playlists) }
                            full("row-playlists") { CollectionCarousel(results.playlists, open) }
                        }
                    }
                    SearchFilter.Songs -> {
                        full("songs-actions") {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(count(results.songs.size, "song"), style = MaterialTheme.typography.titleMediumEmphasized, modifier = Modifier.weight(1f))
                                Button({ model.play(results.songs, source = PlaySource.SEARCH) }, shapes = ButtonDefaults.shapes(), contentPadding = ButtonDefaults.SmallContentPadding) {
                                    Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.SmallIconSize))
                                    Text("Play all", Modifier.padding(start = ButtonDefaults.IconSpacing))
                                }
                                FilledTonalButton({ model.play(results.songs.shuffled(), source = PlaySource.SEARCH) }, shapes = ButtonDefaults.shapes(), contentPadding = ButtonDefaults.SmallContentPadding) {
                                    Icon(painterResource(R.drawable.ic_shuffle), null, Modifier.size(ButtonDefaults.SmallIconSize))
                                    Text("Shuffle", Modifier.padding(start = ButtonDefaults.IconSpacing))
                                }
                            }
                        }
                        tracks(model, results.songs, liked, downloads, current, paused, actions, "song", PlaySource.SEARCH)
                    }
                    SearchFilter.Albums, SearchFilter.Playlists -> {
                        val list = if (filter == SearchFilter.Albums) results.albums else results.playlists
                        items(list, key = { "collection-${it.id}" }) { collection ->
                            ResultRow(collection.title, collection.subtitle, collection.thumbnail, round = false) { open(collection) }
                        }
                    }
                    SearchFilter.Artists -> items(results.artists, key = { "artist-${it.id}" }) { artist ->
                        ResultRow(artist.name, "Artist", artist.thumbnail, round = true) { openArtist(artist) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchFilters(options: List<SearchFilter>, selected: SearchFilter, loading: Boolean = false, onFilter: (SearchFilter) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val face = if (loading) Modifier.boneFace(MaterialTheme.colorScheme.surfaceContainerHighest) else Modifier
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            ToggleButton(
                checked = selected == option,
                onCheckedChange = {
                    if (selected != option) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onFilter(option)
                },
                enabled = !loading,
                contentPadding = ButtonDefaults.SmallContentPadding,
                modifier = Modifier.heightIn(40.dp, 40.dp * LocalDensity.current.fontScale).then(face),
            ) { Text(option.label) }
        }
    }
}

private fun LazyGridScope.searchSkeleton() {
    full("filters-loading") {
        Skeleton(stringResource(R.string.loading)) { SearchFilters(SearchFilter.entries, SearchFilter.All, loading = true) {} }
    }
    full("top-loading") { TopResultSkeleton() }
    searchSection("Songs", more = true, enabled = false) {}
    full("songs-loading") { SongSkeleton(TOP_SONG_BONES.take(4)) }
    searchSection("Albums", more = true, enabled = false) {}
    full("albums-loading") { CarouselSkeleton(8, 196.dp, 12.dp, MaterialTheme.typography.titleMediumEmphasized) }
}

@Composable
private fun TopResultSkeleton() {
    Skeleton(stringResource(R.string.loading)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(32.dp))
                .padding(top = 20.dp, bottom = 4.dp),
        ) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Bone(Modifier.size(96.dp), RoundedCornerShape(20.dp))
                Column(Modifier.weight(1f)) {
                    BoneLine(MaterialTheme.typography.labelLarge) { Bone(Modifier.fillMaxWidth(0.5f).height(12.dp)) }
                    BoneLine(MaterialTheme.typography.headlineMediumEmphasized) { Bone(Modifier.fillMaxWidth(0.8f).height(24.dp)) }
                }
            }
            Row(Modifier.align(Alignment.CenterHorizontally).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { Bone(Modifier.weight(1f, fill = false).size(136.dp, ButtonDefaults.MediumContainerHeight)) }
            }
        }
    }
}

private fun LazyGridScope.searchSection(title: String, more: Boolean, enabled: Boolean = true, onMore: () -> Unit) = full("title-$title") {
    val haptics = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 20.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
        if (more) {
            TextButton({
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onMore()
            }, Modifier.semantics { contentDescription = "See all ${title.lowercase()}" }, enabled) { Text("See all") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectionCarousel(collections: List<MusicCollection>, open: (MusicCollection) -> Unit) {
    key(collections) {
        HorizontalMultiBrowseCarousel(
            state = rememberCarouselState { collections.size },
            preferredItemWidth = 196.dp,
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth().height(196.dp),
        ) { index ->
            val collection = collections[index]
            Box(
                Modifier.fillMaxSize().maskClip(MaterialTheme.shapes.extraLarge).clickable(role = Role.Button) { open(collection) },
                contentAlignment = Alignment.Center,
            ) {
                Artwork(collection.thumbnail, 196.dp, shape = RectangleShape)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f))))
                Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                    Text(collection.title, style = MaterialTheme.typography.titleMediumEmphasized, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(collection.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SearchFailed(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(112.dp).background(MaterialTheme.colorScheme.tertiaryContainer, MaterialShapes.Cookie9Sided.toShape()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_music_note), null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
        }
        Text("Search failed", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(top = 20.dp).semantics { heading() })
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        FilledTonalButton(onRetry, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 16.dp)) { Text("Try again") }
    }
}

@Composable
private fun ResultRow(title: String, subtitle: String, thumbnail: String?, round: Boolean, onClick: () -> Unit) {
    ListItem(
        onClick = onClick,
        leadingContent = { Artwork(thumbnail, 56.dp, shape = if (round) CircleShape else artworkShape(56.dp)) },
        supportingContent = { Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) { Text(title, style = MaterialTheme.typography.rowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun TopResultCard(top: TopResult, onPlay: (() -> Unit)?, onSecond: (() -> Unit)?, onClick: () -> Unit) {
    val (kind, title, subtitle, thumbnail) = when (top) {
        is TopResult.ArtistResult -> listOf("Artist", top.artist.name, "", top.artist.thumbnail)
        is TopResult.AlbumResult -> listOf("Album", top.album.title, top.album.subtitle, top.album.thumbnail)
        is TopResult.SongResult -> listOf("Song", top.track.title, top.track.artist, top.track.thumbnail)
    }
    val song = top is TopResult.SongResult
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(
            Modifier.clickable(role = Role.Button, onClickLabel = if (song) "Play" else "Open", onClick = onClick)
                .padding(top = 20.dp, bottom = if (onPlay != null && onSecond != null) 4.dp else 20.dp),
        ) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Artwork(thumbnail, 96.dp, shape = if (top is TopResult.ArtistResult) MaterialShapes.Cookie9Sided.toShape() else RoundedCornerShape(20.dp))
                Column(Modifier.weight(1f)) {
                    Text("Top result · ${kind.orEmpty()}", style = MaterialTheme.typography.labelLarge)
                    Text(title.orEmpty(), style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (!subtitle.isNullOrEmpty()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onPlay != null && onSecond != null) {
                val height = ButtonDefaults.MediumContainerHeight
                val label = ButtonDefaults.textStyleFor(height)
                Row(
                    Modifier.fillMaxWidth().padding(16.dp).wrapContentWidth().width(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PlayButton(onPlay, Modifier.weight(1f))
                    FilledTonalButton(
                        onSecond,
                        modifier = Modifier.weight(1f).heightIn(height),
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
                    ) {
                        Icon(painterResource(if (song) R.drawable.ic_queue_play_next else R.drawable.ic_shuffle), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
                        Text(
                            if (song) "Play next" else "Shuffle",
                            Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)),
                            style = label,
                            autoSize = WholeWords(label.fontSize, 12.sp),
                        )
                    }
                }
            }
        }
    }
}
