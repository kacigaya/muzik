@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.lerp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.muzik.data.artwork.artworkCandidates
import app.muzik.data.model.Track
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.artworkRequest
import app.muzik.ui.components.motion.ANIMATION_FRAME_MS
import app.muzik.ui.components.motion.RECEDE_CORNER
import app.muzik.ui.components.motion.awaitMotion
import app.muzik.ui.components.motion.barElevation
import app.muzik.ui.components.motion.rememberMotion
import app.muzik.ui.components.motion.stepBack
import app.muzik.ui.components.motion.thresholdHaptics
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.player.transport.playbackFix
import app.muzik.ui.theme.rememberArtworkScheme
import coil3.compose.AsyncImage
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal const val PLAYER_COVER_PX = 544

@Composable
fun PlayerSheet(
    model: MuzikViewModel,
    actions: TrackActions,
    slot: Rect,
    dock: State<Float>,
    progress: Animatable<Float, AnimationVector1D>,
    behindModal: () -> Float,
    open: Boolean,
    openArtist: (Track) -> Unit,
    onOpenChange: (Boolean) -> Unit,
) {
    val state by model.player.collectAsStateWithLifecycle()
    if (state.current == null) return
    val scope = rememberCoroutineScope()
    val spring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val range = slot.top.coerceAtLeast(1f)
    val haptics = LocalHapticFeedback.current
    fun moveBy(delta: Float) {
        val next = (progress.value - delta / range).coerceIn(0f, 1f)
        if ((next == 0f || next == 1f) && next != progress.value) haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
        scope.launch(start = CoroutineStart.UNDISPATCHED) { progress.snapTo(next) }
        if (next == 0f || next == 1f) onOpenChange(next == 1f)
    }
    fun settle(velocity: Float) {
        val target = sheetTarget(progress.value, velocity / range)
        val lands = progress.value != target
        scope.launch {
            val end = progress.animateTo(target, spring, initialVelocity = -velocity / range)
            if (lands && end.endReason == AnimationEndReason.Finished) haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
        }
        onOpenChange(target == 1f)
    }
    LaunchedEffect(open) {
        val target = if (open) 1f else 0f
        if (progress.targetValue != target) progress.animateTo(target, spring)
    }
    val back = rememberNavigationEventState(NavigationEventInfo.None)
    val showFull by remember { derivedStateOf { progress.value > 0f } }
    if (open || showFull) {
        NavigationBackHandler(
            back,
            isBackEnabled = open,
            onBackCancelled = { scope.launch { progress.animateTo(1f, spring) } },
            onBackCompleted = { onOpenChange(false) },
        )
    }
    LaunchedEffect(back) {
        snapshotFlow { (back.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent?.progress }
            .collect { swipe -> if (swipe != null) progress.snapTo(1f - swipe * 0.15f) }
    }
    val scroll = remember(range) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f || progress.value >= 1f) return Offset.Zero
                moveBy(available.y)
                return Offset(0f, available.y)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                moveBy(available.y)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (progress.value <= 0f || progress.value >= 1f) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val tinted = rememberArtworkScheme(state.current?.thumbnail)
    val scheme = if (dark) {
        tinted.copy(onPrimaryContainer = Color.White)
    } else {
        tinted.copy(primaryContainer = tinted.secondaryContainer, onPrimaryContainer = Color(0xFF1D1B20))
    }
    val showMini by remember { derivedStateOf { progress.value < 0.25f } }
    val moving by remember { derivedStateOf { progress.value > 0f && progress.value < 1f } }
    val lineHeight = animateDpAsState(if (state.playing) 4.dp else 2.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "line height")
    val lineAlpha = animateFloatAsState(if (state.playing) 1f else 0.55f, MaterialTheme.motionScheme.slowEffectsSpec(), label = "line alpha")
    val loading = animateFloatAsState(if (state.buffering) 1f else 0f, MaterialTheme.motionScheme.fastEffectsSpec(), label = "line loading")
    val tiltCover by model.tiltCover.collectAsStateWithLifecycle()
    val motion = rememberMotion()
    val leans = tiltCover && open && !moving && motion()
    val tilt = rememberTilt(leans)
    val leaning = animateFloatAsState(if (leans) 1f else 0f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "leaning")
    val morph = remember { SheetMorph({ progress.value.coerceIn(0f, 1f) }, lineHeight, lineAlpha, loading, dock, tilt, leaning) }
    val sweeping by remember { derivedStateOf { loading.value > 0f } }
    val waving = state.playing && showFull
    val sweepRuns = sweeping || state.buffering
    LaunchedEffect(waving, sweepRuns) {
        if (!waving && !sweepRuns) return@LaunchedEffect
        var last = -1L
        while (true) {
            if (awaitMotion()) last = -1L
            withInfiniteAnimationFrameMillis { now ->
                if (last >= 0) {
                    if (waving) morph.phase.floatValue += (now - last) / 1800f
                    if (sweepRuns) morph.sweep.floatValue = (morph.sweep.floatValue + (now - last) / 1100f) % 1f
                }
                last = now
            }
            delay(ANIMATION_FRAME_MS)
        }
    }
    LaunchedEffect(slot) { morph.mini["seek"] = Rect(0f, 0f, slot.width, slot.height) }
    val rest = animateFloatAsState(if (state.playing || state.buffering) 1f else 0.86f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "cover rest")
    MaterialTheme(colorScheme = scheme) {
        BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { stepBack(behindModal()) }) {
            val full = Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            Box(
                Modifier
                    .layout { measurable, _ ->
                        val bounds = lerp(slot, full, progress.value.coerceIn(0f, 1f))
                        val width = bounds.width.roundToInt()
                        val height = bounds.height.roundToInt()
                        val placeable = measurable.measure(Constraints.fixed(width, height))
                        layout(width, height) { placeable.place(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                    }
                    .graphicsLayer {
                        shape = RoundedCornerShape(lerp(lerp(20.dp, 32.dp, morph.docked), RECEDE_CORNER * behindModal(), progress.value.coerceIn(0f, 1f)))
                        clip = true
                        shadowElevation = (1f - progress.value.coerceIn(0f, 1f)) * barElevation(dock.value).toPx()
                    }
                    .drawBehind { drawRect(tinted.primaryContainer) }
                    .thresholdHaptics { sheetTarget(progress.value, 0f) == 1f }
                    .nestedScroll(scroll)
                    .draggable(rememberDraggableState(::moveBy), Orientation.Vertical, onDragStopped = { settle(it) })
                    .onPlaced { morph.sheet = it },
            ) {
                CoverBackdrop(
                    state.current?.thumbnail,
                    if (dark) Color.Black.copy(alpha = 0.55f) else lerp(Color.White, tinted.primaryContainer, 0.5f).copy(alpha = 0.85f),
                    Modifier.matchParentSize().graphicsLayer {
                        alpha = coverFade(progress.value)
                        scaleX = 1f + TILT_BACKDROP_ZOOM * morph.leanAmount
                        scaleY = scaleX
                        translationX = morph.lean.x * TILT_BACKDROP_REACH.toPx()
                        translationY = morph.lean.y * TILT_BACKDROP_REACH.toPx()
                    },
                )
                if (moving) SeekMorphLine(model, morph, state, tinted.onPrimaryContainer)
                if (moving) CoverMorph(morph, state)
                if (showFull) {
                    FullPlayer(
                        model, actions, state, morph, rest, openArtist, open, onClose = { onOpenChange(false) },
                        Modifier
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(Constraints.fixed(full.width.roundToInt(), full.height.roundToInt()))
                                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                            }
                            .graphicsLayer { alpha = ((progress.value - 0.15f) / 0.6f).coerceIn(0f, 1f) },
                    )
                }
                if (showMini) {
                    MiniPlayer(state, model, morph, tinted.onPrimaryContainer, onOpen = { onOpenChange(true) }, Modifier.graphicsLayer { alpha = (1f - progress.value * 4f).coerceIn(0f, 1f) })
                }
                if (moving) SheetMorphOverlay(morph, state, playbackFix(state, model), tinted.onPrimaryContainer)
            }
    }
    }
}

@Composable
private fun CoverBackdrop(url: String?, scrim: Color, modifier: Modifier) {
    val context = LocalContext.current
    Box(modifier) {
        Crossfade(url, Modifier.fillMaxSize(), MaterialTheme.motionScheme.slowEffectsSpec(), label = "backdrop") { cover ->
            if (cover == null) return@Crossfade
            val candidates = remember(cover) { artworkCandidates(cover, 64) }
            var attempt by remember(candidates) { mutableIntStateOf(0) }
            AsyncImage(
                remember(candidates, attempt) { artworkRequest(context, candidates[attempt], size = 64, blur = true) },
                null,
                Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { if (attempt < candidates.lastIndex) attempt++ },
            )
        }
        Box(Modifier.fillMaxSize().background(scrim))
    }
}

fun sheetTarget(progress: Float, velocity: Float): Float = when {
    velocity < -0.4f -> 1f
    velocity > 0.4f -> 0f
    progress > 0.5f -> 1f
    else -> 0f
}

private val TILT_BACKDROP_REACH = 26.dp

private const val TILT_BACKDROP_ZOOM = 0.14f
