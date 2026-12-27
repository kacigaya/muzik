@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.ui.LoadingPane
import app.muzik.R
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Seed
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.TrackCard
import app.muzik.ui.components.artwork.place
import app.muzik.ui.components.layout.GRID
import app.muzik.ui.components.layout.Message
import app.muzik.ui.components.layout.Screen
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.listPadding
import app.muzik.ui.components.layout.sectionTitle
import app.muzik.ui.components.motion.rememberMotion
import app.muzik.ui.components.motion.thresholdHaptics
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.components.tracks.tracks

@Composable
internal fun HomeScreen(
    model: MuzikViewModel,
    actions: TrackActions,
    selectedMix: String?,
    openMix: (Seed) -> Unit,
    onSearch: () -> Unit,
    onImport: () -> Unit,
    onRestore: () -> Unit,
    openDownloads: () -> Unit,
    openCollection: (MusicCollection) -> Unit,
) {
    val motion = rememberMotion()
    val recent by model.recentlyPlayed.collectAsStateWithLifecycle()
    val online by model.online.collectAsStateWithLifecycle()
    val most by model.mostPlayed.collectAsStateWithLifecycle()
    val suggestions by model.suggestions.collectAsStateWithLifecycle()
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val historyLoaded by model.historyLoaded.collectAsStateWithLifecycle()
    val refreshing by model.refreshing.collectAsStateWithLifecycle()
    val pull = rememberPullToRefreshState()
    val bar = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val recentRow = rememberLazyListState()
    val recentKeys = remember { RecentKeys() }
    val recentCards = remember(recent) { recent.zip(recentKeys.update(recent.map { it.id })) }
    LaunchedEffect(recent.firstOrNull()?.id) { model.loadSuggestions(recent) }
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val move = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    Screen("", null, leading = { Logo() }, contentScroll = bar) { modifier ->
        if (!historyLoaded) {
            Box(modifier.padding(listPadding()), contentAlignment = Alignment.Center) { LoadingPane(stringResource(R.string.loading)) }
            return@Screen
        }
        if (!online) {
            OfflineHome(model, modifier.nestedScroll(bar.nestedScrollConnection), openDownloads, openCollection)
            return@Screen
        }
        PullToRefreshBox(
            refreshing,
            model::refreshSuggestions,
            modifier.thresholdHaptics { !refreshing && pull.distanceFraction >= 1f },
            state = pull,
            enabled = recent.isNotEmpty(),
            indicator = { PullToRefreshDefaults.LoadingIndicator(pull, refreshing, Modifier.align(Alignment.TopCenter)) },
        ) {
            LazyVerticalGrid(GRID, Modifier.fillMaxSize().nestedScroll(bar.nestedScrollConnection), contentPadding = listPadding()) {
                if (recent.isEmpty()) {
                    full("empty") { FirstStart(onSearch, onImport, onRestore) }
                    return@LazyVerticalGrid
                }
                if (suggestions == Loadable.Idle || suggestions == Loadable.Loading) {
                    homeSkeleton()
                    return@LazyVerticalGrid
                }
                when (val state = suggestions) {
                    Loadable.Idle, Loadable.Loading -> Unit
                    is Loadable.Failed -> {
                        sectionTitle("Suggested for you", "title-suggestions-failed")
                        full("suggestions-failed") { Message(state.message, "Try again") { model.loadSuggestions(recent) } }
                    }
                    is Loadable.Ready -> {
                        val mixes = state.value.mixes.filter { it.picks.isNotEmpty() }
                        val picks = state.value.picks
                        val more = state.value.continuation
                        if (mixes.isNotEmpty()) {
                            sectionTitle("Your mixes")
                            full("mixes") {
                                if (mixes.size == 1) MixWideCard(mixes.single(), mixes.single().seed.track.id == selectedMix) { openMix(mixes.single().seed) }
                                else MixCarousel(mixes, selectedMix, openMix)
                            }
                        }
                        full("title-Suggested for you") {
                            LaunchedEffect(state.value) { model.recordShown(state.value) }
                            SuggestedTitle { compact ->
                                if (picks.isNotEmpty()) {
                                    val playAll = { model.play(picks.map { it.track } + more, source = PlaySource.SUGGESTION) }
                                    if (compact) {
                                        WithTooltip("Play all suggestions") {
                                            FilledIconButton(playAll, shapes = IconButtonDefaults.shapes()) {
                                                Icon(painterResource(R.drawable.ic_play_arrow), "Play all suggestions")
                                            }
                                        }
                                    } else {
                                        Button(playAll, shapes = ButtonDefaults.shapes()) {
                                            Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.IconSize))
                                            Text("Play all", Modifier.padding(start = ButtonDefaults.IconSpacing))
                                        }
                                    }
                                }
                            }
                        }
                        if (picks.isEmpty()) full("suggestions-empty") { Message("No suggestions yet.") }
                        else picks(model, picks, null, liked, downloads, player.current?.id, !player.playing, actions, "suggested", PlaySource.SUGGESTION, more = more)
                    }
                }
                sectionTitle("Recently played")
                full("row-recent") {
                    DisposableEffect(recentCards) {
                        if (recentRow.firstVisibleItemIndex == 0) recentRow.requestScrollToItem(0)
                        onDispose {}
                    }
                    LazyRow(state = recentRow, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        itemsIndexed(recentCards, key = { _, (_, key) -> key }) { index, (track) ->
                            TrackCard(track, { if (motion()) recentRow.place(index) else 0f }, Modifier.animateItem(fadeInSpec = fade, placementSpec = move, fadeOutSpec = fade)) { model.play(recentCards.map { it.first }, index, source = PlaySource.LIBRARY) }
                        }
                    }
                }
                if (most.isNotEmpty()) {
                    sectionTitle("Most played")
                    tracks(model, most, liked, downloads, player.current?.id, !player.playing, actions, "most", PlaySource.LIBRARY)
                }
            }
        }
    }
}

internal class RecentKeys {
    private var ids = emptyList<String>()
    private val replays = mutableMapOf<String, Int>()

    fun update(next: List<String>): List<String> {
        var limit = Int.MAX_VALUE
        for (id in next.asReversed()) {
            val old = ids.indexOf(id)
            if (old in 0 until limit) limit = old else if (old >= 0) replays.merge(id, 1, Int::plus)
        }
        ids = next
        return next.map { "$it-${replays[it] ?: 0}" }
    }
}

@Composable
internal fun SuggestedTitle(action: @Composable (compact: Boolean) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 400.dp
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = if (compact) 8.dp else 16.dp, top = 24.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Suggested for you", style = MaterialTheme.typography.headlineMediumEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
            action(compact)
        }
    }
}

@Composable
private fun FirstStart(onSearch: () -> Unit, onImport: () -> Unit, onRestore: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(120.dp).background(MaterialTheme.colorScheme.primaryContainer, MaterialShapes.Sunny.toShape()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_music_note), null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(
            "Start your library",
            style = MaterialTheme.typography.headlineMediumEmphasized,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 32.dp).semantics { heading() },
        )
        Text(
            "Search for a song, or bring in the music you already have.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp).widthIn(max = 320.dp),
        )
        Button(
            onClick = onSearch,
            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
            modifier = Modifier.padding(top = 32.dp).heightIn(ButtonDefaults.MediumContainerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, hasStartIcon = true),
        ) {
            Icon(painterResource(R.drawable.ic_search), null, Modifier.size(ButtonDefaults.iconSizeFor(ButtonDefaults.MediumContainerHeight)))
            Text("Search music", Modifier.padding(start = 8.dp), style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight))
        }
        FlowRow(
            Modifier.padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onImport) {
                Icon(painterResource(R.drawable.ic_upload), null, Modifier.size(ButtonDefaults.IconSize))
                Text("Import playlist", Modifier.padding(start = 8.dp))
            }
            FilledTonalButton(onRestore) {
                Icon(painterResource(R.drawable.ic_history), null, Modifier.size(ButtonDefaults.IconSize))
                Text("Restore backup", Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun Logo() {
    Icon(painterResource(R.drawable.ic_logo), "Muzik", Modifier.size(36.dp).semantics { heading() }, tint = MaterialTheme.colorScheme.primary)
}
