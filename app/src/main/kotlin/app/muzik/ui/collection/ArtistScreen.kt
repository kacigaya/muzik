@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.collection

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.muzik.R
import app.muzik.data.model.Artist
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.PlaySource
import app.muzik.data.model.toCollection
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.artwork.CollectionCard
import app.muzik.ui.components.artwork.place
import app.muzik.ui.components.layout.Message
import app.muzik.ui.components.layout.PAGE
import app.muzik.ui.components.layout.RecentSkeleton
import app.muzik.ui.components.layout.SongSkeleton
import app.muzik.ui.components.layout.TOP_SONG_BONES
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.listPadding
import app.muzik.ui.components.motion.rememberMotion
import app.muzik.ui.components.tracks.PlayButtons
import app.muzik.ui.components.tracks.PlayExtra
import app.muzik.ui.components.tracks.SongGroup
import app.muzik.ui.components.tracks.TrackActions

private const val TOP_SONGS = 5

@Composable
internal fun ArtistScreen(model: MuzikViewModel, artist: Artist, actions: TrackActions, onBack: (() -> Unit)?, notify: (String) -> Unit, open: (MusicCollection) -> Unit) {
    LaunchedEffect(artist.id) { model.openArtist(artist) }
    val state by model.artist.collectAsStateWithLifecycle()
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val grid = rememberLazyGridState()
    val hero = heroHeight()
    val motion = rememberMotion()
    val covering = remember { SheetEdge() }
    val covered by remember { derivedStateOf { grid.firstVisibleItemIndex > 0 || covering.top < covering.bar } }
    val bar by animateColorAsState(
        if (covered) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "artist bar",
    )
    val follow = @Composable { FollowIconButton(model, artist.toCollection(), "Following ${artist.name}. New releases download on Wi-Fi.", notify) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        HeroBackdrop(grid, hero) { ArtistPhoto(artist) }
        LazyVerticalGrid(PAGE, Modifier.fillMaxSize(), grid, contentPadding = listPadding()) {
            full("header") {
                Column(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.fillMaxWidth().height(hero).onGloballyPositioned { covering.top = it.boundsInWindow().bottom })
                    Text(
                        artist.name,
                        style = MaterialTheme.typography.displayMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp).semantics { heading() },
                    )
                }
            }
            when (val current = state) {
                Loadable.Idle, Loadable.Loading -> artistSkeleton()
                is Loadable.Failed -> {
                    full("actions") { PlayButtons({}, {}, enabled = false, extra = follow) }
                    full("failed") { Message(current.message, "Try again") { model.openArtist(artist) } }
                }
                is Loadable.Ready -> {
                    val page = current.value
                    full("actions") {
                        PlayButtons(
                            onPlay = { model.play(page.songs, source = PlaySource.COLLECTION) },
                            onShuffle = { model.play(page.songs.shuffled(), source = PlaySource.COLLECTION) },
                            enabled = page.songs.isNotEmpty(),
                            extra = follow,
                        )
                    }
                    if (page.songs.isEmpty() && page.albums.isEmpty()) full("empty") { Message("No songs or albums found for this artist.") }
                    if (page.songs.isNotEmpty()) {
                        artistSection("Top songs", top = 8.dp)
                        full("songs") {
                            SongGroup(model, page.songs, liked, downloads, player.current?.id, !player.playing, actions, PlaySource.COLLECTION, limit = TOP_SONGS)
                        }
                    }
                    if (page.albums.isNotEmpty()) {
                        artistSection("Albums")
                        full("row-albums") {
                            val row = rememberLazyListState()
                            LazyRow(state = row, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                itemsIndexed(page.albums, key = { _, album -> album.id }) { index, album -> CollectionCard(album, { if (motion()) row.place(index) else 0f }) { open(album) } }
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().onGloballyPositioned { covering.bar = it.boundsInWindow().bottom }
                .background(bar).windowInsetsPadding(WindowInsets.statusBars).height(64.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) HeroButton(R.drawable.ic_arrow_back, "Back", covered, onClick = onBack)
        }
    }
}

@Composable
private fun ArtistPhoto(artist: Artist) {
    if (artist.thumbnail != null) {
        Artwork(artist.thumbnail, 400.dp, Modifier.fillMaxSize(), shape = RectangleShape)
        return
    }
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer).windowInsetsPadding(WindowInsets.statusBars).padding(bottom = SHEET_CORNER),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(120.dp).background(MaterialTheme.colorScheme.primary, MaterialShapes.Cookie12Sided.toShape()), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_music_note), null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

private fun LazyGridScope.artistSection(title: String, top: Dp = 20.dp) = full("title-$title") {
    Text(
        title,
        style = MaterialTheme.typography.titleLargeEmphasized,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = top, bottom = 8.dp).semantics { heading() },
    )
}

private fun LazyGridScope.artistSkeleton() {
    full("actions-loading") {
        PlayButtons({}, {}, loading = true) { PlayExtra(R.drawable.ic_notifications_outline, "Follow", enabled = false) {} }
    }
    artistSection("Top songs", top = 8.dp)
    full("songs-loading") { SongSkeleton(TOP_SONG_BONES) }
    artistSection("Albums")
    full("albums-loading") { RecentSkeleton() }
}
