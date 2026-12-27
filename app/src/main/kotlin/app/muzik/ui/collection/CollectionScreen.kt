@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.collection

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.muzik.R
import app.muzik.data.model.CollectionKind
import app.muzik.data.model.DownloadState
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.layout.Message
import app.muzik.ui.components.layout.PAGE
import app.muzik.ui.components.layout.PageHeader
import app.muzik.ui.components.layout.SongSkeleton
import app.muzik.ui.components.layout.TOP_SONG_BONES
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.lengthLabel
import app.muzik.ui.components.layout.listPadding
import app.muzik.ui.components.tracks.DownloadBar
import app.muzik.ui.components.tracks.DownloadBatch
import app.muzik.ui.components.tracks.LocalDownloadInfo
import app.muzik.ui.components.tracks.PlayButtons
import app.muzik.ui.components.tracks.PlayExtra
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.components.tracks.owner
import app.muzik.ui.components.tracks.tracks
import app.muzik.ui.theme.rememberArtworkScheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CollectionScreen(
    model: MuzikViewModel,
    collection: MusicCollection,
    actions: TrackActions,
    onBack: (() -> Unit)?,
    notify: (String) -> Unit,
    onAddAll: (List<Track>) -> Unit,
) {
    LaunchedEffect(collection.id) { model.openCollection(collection) }
    val state by model.collection.collectAsStateWithLifecycle()
    val follows by model.follows.collectAsStateWithLifecycle()
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val following = follows.any { it.id == collection.id }
    val online by model.online.collectAsStateWithLifecycle()
    val tracks = (state as? Loadable.Ready)?.value.orEmpty()
    val haptics = LocalHapticFeedback.current
    MaterialTheme(colorScheme = rememberArtworkScheme(collection.thumbnail)) {
        val scheme = MaterialTheme.colorScheme
        val grid = rememberLazyGridState()
        val hero = heroHeight()
        val edge = remember { SheetEdge() }
        var titleBottom by remember { mutableFloatStateOf(Float.MAX_VALUE) }
        var playBottom by remember { mutableFloatStateOf(Float.MAX_VALUE) }
        val covered by remember { derivedStateOf { grid.firstVisibleItemIndex > 0 || edge.top < edge.bar } }
        val titled by remember { derivedStateOf { titleBottom < edge.bar } }
        val played by remember { derivedStateOf { playBottom < edge.bar } }
        val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val pop = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val barColor by animateColorAsState(
            if (covered) scheme.primaryContainer else scheme.primaryContainer.copy(alpha = 0f),
            MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "bar color",
        )
        val barTitle = animateFloatAsState(if (titled) 1f else 0f, pop, label = "bar title")
        Box(Modifier.fillMaxSize().background(scheme.background)) {
            HeroBackdrop(grid, hero) { Artwork(collection.thumbnail, 400.dp, Modifier.fillMaxSize(), shape = RectangleShape) }
            LazyVerticalGrid(PAGE, Modifier.fillMaxSize(), state = grid, contentPadding = listPadding()) {
                full("header") {
                    val length = if (online) lengthLabel(tracks) else "${tracks.count { downloads[it.id] == DownloadState.DONE }} downloaded"
                    val songs = if (state is Loadable.Ready) listOfNotNull(count(tracks.size, "song"), length) else emptyList()
                    Column(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.fillMaxWidth().height(hero).onGloballyPositioned { edge.top = it.boundsInWindow().bottom })
                        PageHeader(
                            collection.title,
                            (listOf(collection.owner).filter { it.isNotEmpty() } + songs).joinToString(" · "),
                            Modifier.onGloballyPositioned { titleBottom = it.boundsInWindow().bottom },
                        )
                    }
                }
                when (val current = state) {
                    Loadable.Idle, Loadable.Loading -> {
                        full("actions-loading") {
                            PlayButtons({}, {}, loading = true) {
                                PlayExtra(R.drawable.ic_download, "Download all", enabled = false) {}
                            }
                        }
                        full("songs-loading") { SongSkeleton(TOP_SONG_BONES, numbered = collection.kind == CollectionKind.ALBUM) }
                    }
                    is Loadable.Failed -> full("failed") { Message(current.message, "Try again") { model.openCollection(collection) } }
                    is Loadable.Ready -> {
                        full("actions") {
                            Box(Modifier.onGloballyPositioned { playBottom = it.boundsInWindow().bottom }) {
                                PlayButtons(
                                    onPlay = { model.play(tracks, source = PlaySource.COLLECTION) },
                                    onShuffle = { model.play(tracks.shuffled(), source = PlaySource.COLLECTION) },
                                    enabled = tracks.isNotEmpty(),
                                ) {
                                    PlayExtra(R.drawable.ic_download, "Download all", enabled = tracks.isNotEmpty()) {
                                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                        model.download(tracks)
                                    }
                                }
                            }
                        }
                        if (following) {
                            full("follow-progress") {
                                val info by LocalDownloadInfo.current
                                val ids = tracks.mapTo(mutableSetOf()) { it.id }
                                val batch = info.batch
                                val active = batch?.active.orEmpty().intersect(ids)
                                if (batch != null && active.isNotEmpty()) {
                                    DownloadBar(info.copy(batch = DownloadBatch(batch.ids.intersect(ids), active)), collection.title)
                                }
                            }
                        }
                        if (tracks.isEmpty()) full("empty") { Message("This collection has no playable tracks.") }
                        tracks(
                            model, tracks, liked, downloads, player.current?.id, !player.playing, actions, "collection", PlaySource.COLLECTION,
                            numbered = collection.kind == CollectionKind.ALBUM, owner = collection.owner,
                        )
                    }
                }
            }
            TopAppBar(
                title = {
                    Text(
                        collection.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            alpha = barTitle.value.coerceIn(0f, 1f)
                            translationY = (1f - barTitle.value) * 10.dp.toPx()
                        }.clearAndSetSemantics {},
                    )
                },
                navigationIcon = {
                    if (onBack != null) HeroButton(R.drawable.ic_arrow_back, "Back", covered, onClick = onBack)
                },
                actions = {
                    AnimatedVisibility(!titled, enter = fadeIn(effects), exit = fadeOut(effects)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HeroButton(R.drawable.ic_playlist_add, "Add all to a playlist", covered, enabled = tracks.isNotEmpty()) { onAddAll(tracks) }
                            FollowButton(
                                model,
                                collection,
                                "Following ${collection.title}. Its songs download now, and new songs download on Wi-Fi.",
                                notify,
                            )
                        }
                    }
                    AnimatedVisibility(played && tracks.isNotEmpty(), enter = scaleIn(pop) + fadeIn(effects), exit = scaleOut(pop) + fadeOut(effects)) {
                        WithTooltip("Play", below = true) {
                            FilledIconButton({ model.play(tracks, source = PlaySource.COLLECTION) }, modifier = Modifier.padding(end = 8.dp), shapes = IconButtonDefaults.shapes()) {
                                Icon(painterResource(R.drawable.ic_play_arrow), "Play ${collection.title}")
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = barColor,
                    navigationIconContentColor = scheme.onPrimaryContainer,
                    titleContentColor = scheme.onPrimaryContainer,
                    actionIconContentColor = scheme.onPrimaryContainer,
                ),
                modifier = Modifier.onGloballyPositioned { edge.bar = it.boundsInWindow().bottom },
            )
        }
    }
}
