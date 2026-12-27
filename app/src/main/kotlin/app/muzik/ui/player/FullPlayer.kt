@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.kit.theme.KitEasing
import app.muzik.R
import app.muzik.data.model.Track
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.PlayerState
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.player.lyrics.LyricsClock
import app.muzik.ui.player.lyrics.LyricsView
import app.muzik.ui.player.queue.QueueView
import app.muzik.ui.player.transport.PlayPause
import app.muzik.ui.player.transport.RepeatButton
import app.muzik.ui.player.transport.ShuffleButton
import app.muzik.ui.player.transport.popScale
import kotlinx.coroutines.launch

private const val VIEW_BACK_PREVIEW = 0.35f

@Composable
internal fun FullPlayer(
    model: MuzikViewModel,
    actions: TrackActions,
    state: PlayerState,
    morph: SheetMorph,
    rest: State<Float>,
    openArtist: (Track) -> Unit,
    open: Boolean,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    val track = state.current ?: return
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val views = remember { SeekableTransitionState(tab) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(tab) { views.animateTo(tab) }
    val back = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        back,
        isBackEnabled = open && tab != 0,
        onBackCancelled = { scope.launch { views.animateTo(tab) } },
        onBackCompleted = { tab = 0 },
    )
    LaunchedEffect(back) {
        snapshotFlow { (back.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent?.progress }
            .collect { swipe -> if (swipe != null && tab != 0) views.seekTo(KitEasing.BackGesture.transform(swipe) * VIEW_BACK_PREVIEW, 0) }
    }
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocus.requestFocus() }
    CompositionLocalProvider(LocalContentColor provides onContainer) {
        Box(modifier.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                Box(Modifier.fillMaxWidth().zIndex(1f).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(64.dp, 48.dp)
                            .focusRequester(closeFocus)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onClose)
                            .semantics { contentDescription = "Close player" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(32.dp, 4.dp).background(onContainer.copy(alpha = 0.4f), CircleShape))
                    }
                }
                val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
                SharedTransitionLayout(Modifier.fillMaxWidth().weight(1f)) {
                    rememberTransition(views, label = "player view").AnimatedContent(
                        transitionSpec = {
                            val down = targetState == 0
                            fadeIn(effects) + slideInVertically(slide) { if (down) -it / 12 else it / 12 } togetherWith
                                fadeOut(effects) + slideOutVertically(slide) { if (down) it / 12 else -it / 12 }
                        },
                    ) { shown ->
                        val active = shown == tab
                        val artwork: @Composable (Track) -> Modifier = { song ->
                            Modifier.sharedElement(rememberSharedContentState("artwork-${song.id}"), this@AnimatedContent)
                        }
                        val play = Modifier.sharedElement(rememberSharedContentState("play"), this@AnimatedContent)
                            .morphSlot(morph, "play", mini = false, active = active)
                        var timing by rememberSaveable { mutableStateOf(false) }
                        Column(Modifier.fillMaxSize()) {
                            if (shown != 0) {
                                NowPlayingHeader(state, model, artwork(track).morphSlot(morph, "cover", mini = false, active = active), play) {
                                    if (shown == 1) LyricsClock(model, timing) { timing = !timing }
                                }
                            }
                            when (shown) {
                                0 -> Playing(model, state, actions, morph, rest, active, artwork, play, openArtist)
                                1 -> LyricsView(model, state, timing)
                                else -> QueueView(model, state)
                            }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ShuffleButton(state.shuffled, model::toggleShuffle)
                    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                        PlayerTab("Lyrics", R.drawable.ic_lyrics, tab == 1, ButtonGroupDefaults.connectedLeadingButtonShapes()) { tab = if (it) 1 else 0 }
                        PlayerTab("Queue", R.drawable.ic_queue_music, tab == 2, ButtonGroupDefaults.connectedTrailingButtonShapes()) { tab = if (it) 2 else 0 }
                    }
                    RepeatButton(state.repeatMode, model::cycleRepeat)
                }
            }
        }
    }
    LaunchedEffect(track.id, tab) { if (tab == 1) model.loadLyrics(track) }
}

@Composable
private fun PlayerTab(label: String, icon: Int, selected: Boolean, shapes: ToggleButtonShapes, onCheckedChange: (Boolean) -> Unit) {
    val content = LocalContentColor.current
    val haptics = LocalHapticFeedback.current
    ToggleButton(
        selected,
        {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onCheckedChange(it)
        },
        shapes = shapes,
        colors = ToggleButtonDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = content.copy(alpha = 0.72f),
            checkedContainerColor = content.copy(alpha = 0.12f),
            checkedContentColor = content,
        ),
    ) {
        val pop by popScale(selected)
        Icon(painterResource(icon), null, Modifier.size(ToggleButtonDefaults.IconSize).graphicsLayer { scaleX = pop; scaleY = pop })
        Text(
            label,
            Modifier.padding(start = ToggleButtonDefaults.IconSpacing),
            style = if (selected) MaterialTheme.typography.labelLargeEmphasized else MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun NowPlayingHeader(state: PlayerState, model: MuzikViewModel, artwork: Modifier, play: Modifier, extra: @Composable () -> Unit = {}) {
    val track = state.current ?: return
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Artwork(track.thumbnail, 48.dp, artwork, shape = PlayerArtworkShape)
        Column(Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        extra()
        PlayPause(state, model, play.size(48.dp), playingCorner = 14.dp)
    }
}
