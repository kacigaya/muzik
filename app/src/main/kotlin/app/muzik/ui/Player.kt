@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui

import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.AnimationVector1D
import app.kit.ui.ActionSheet
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.SeekableTransitionState
import app.muzik.data.artworkCandidates
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.lerp
import coil3.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.Crossfade
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.draw.alpha
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import android.os.SystemClock
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.key
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.IconButtonColors
import androidx.compose.runtime.State
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.unit.DpSize
import androidx.compose.animation.AnimatedVisibility
import app.muzik.data.DownloadState
import app.muzik.data.PlaySource
import app.muzik.data.Track
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.luminance
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrain
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.lerp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.zIndex
import androidx.media3.common.Player
import kotlin.math.roundToInt
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Switch
import app.muzik.playback.PlaybackFailure
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.Morph
import app.kit.ui.Skeleton
import app.kit.ui.TextBone
import androidx.compose.ui.res.stringResource
import app.kit.theme.KitEasing
import app.muzik.R
import app.muzik.data.currentLine
import app.muzik.data.formatOffset
import app.muzik.data.romanize
import app.muzik.playback.Sleep
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.findRootCoordinates

val MINI_PLAYER_HEIGHT = 64.dp
val DOCKED_MINI_WIDTH = 216.dp
private val MINI_SWIPE_FADE = 24.dp
private val MINI_SWIPE_REACH = 120.dp
private const val VIEW_BACK_PREVIEW = 0.35f
private const val PLAYER_COVER_PX = 544
private const val MORPH_TEXT_STEPS = 32

@Composable
private fun positionOf(model: MuzikViewModel, state: PlayerState): Long {
    val tick by model.position.collectAsStateWithLifecycle()
    return if (tick.trackId.isNotEmpty() && tick.trackId == state.current?.id) tick.ms else state.positionMs
}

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

fun coverFade(progress: Float): Float = (progress / 0.5f).coerceIn(0f, 1f)

private class SheetMorph(val progress: () -> Float, val lineHeight: State<Dp>, val lineAlpha: State<Float>, val loading: State<Float>, private val dock: State<Float>, private val tilt: State<Offset>, private val leaning: State<Float>) {
    val docked: Float get() = dock.value.coerceIn(0f, 1f)
    val coverCorner: Dp get() = lerp(12.dp, 24.dp, docked)
    val lean: Offset get() = tilt.value * leaning.value
    val leanAmount: Float get() = leaning.value
    var sheet: LayoutCoordinates? = null
    val phase = mutableFloatStateOf(0f)
    val sweep = mutableFloatStateOf(0f)
    val mini = mutableStateMapOf<String, Rect>()
    val full = mutableStateMapOf<String, Rect>()
    val scales = HashMap<String, () -> Float>()
    val bleeds = HashMap<String, (Size) -> Float>()
    val drawn = mutableStateSetOf<String>()

    fun hidden(key: String): Boolean {
        val p = progress()
        return p > 0f && p < 1f && key in drawn
    }
}

@Composable
private fun MorphDrawn(morph: SheetMorph, key: String) {
    DisposableEffect(morph, key) {
        morph.drawn += key
        onDispose { morph.drawn -= key }
    }
}

private val MORPH_PLAYING_KEYS = listOf("seek", "prev", "next", "title")

private fun Modifier.morphSlot(morph: SheetMorph, key: String, mini: Boolean, active: Boolean = true, scale: () -> Float = { 1f }, bleed: (Size) -> Float = { 0f }) =
    onGloballyPositioned { coordinates ->
        val sheet = morph.sheet?.takeIf { it.isAttached } ?: return@onGloballyPositioned
        if (!active) return@onGloballyPositioned
        val bounds = sheet.localBoundingBoxOf(coordinates, clipBounds = false)
        val rects = if (mini) morph.mini else morph.full
        if (rects[key] != bounds) rects[key] = bounds
        if (!mini) {
            morph.scales[key] = scale
            morph.bleeds[key] = bleed
        }
    }.graphicsLayer { alpha = if (morph.hidden(key)) 0f else 1f }

private fun smoothMin(a: Float, b: Float, k: Float): Float = minOf(a, b) - k * ln(1f + exp(-abs(a - b) / k))

private fun DrawScope.drawSongLine(
    start: Float,
    end: Float,
    center: Float,
    fraction: Float,
    stroke: Float,
    gap: Float,
    wave: Float,
    phase: Float,
    dot: Float,
    color: Color,
    trackColor: Color,
    sweep: Float,
    sweepAlpha: Float,
) {
    val x = start + (end - start) * fraction.coerceIn(0f, 1f)
    if (end > x + gap) drawLine(trackColor, Offset(x + gap, center), Offset(end, center), stroke, StrokeCap.Round)
    val band = 56.dp.toPx()
    val room = end - x - gap - band
    if (sweepAlpha > 0f && room > 0f) {
        val left = x + gap + sweep * room
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color.Transparent, color, Color.Transparent), left, left + band),
            Offset(left, center - stroke / 2),
            Size(band, stroke),
            CornerRadius(stroke / 2),
            alpha = 0.9f * sweepAlpha,
        )
    }
    if (dot > 0f) drawCircle(color, dot, Offset(end, center))
    if (x <= start) {
        drawCircle(color, stroke / 2, Offset(start, center))
        return
    }
    val wavelength = 36.dp.toPx()
    val path = Path()
    var px = start
    while (true) {
        val taper = minOf(1f, (px - start) / (wavelength / 2), (x - px) / (wavelength / 2))
        val py = center + wave * taper * sin(((px - start) / wavelength - phase) * 2f * PI.toFloat())
        if (px == start) path.moveTo(px, py) else path.lineTo(px, py)
        if (px >= x) break
        px = minOf(px + 2f, x)
    }
    drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
private fun SeekMorphLine(model: MuzikViewModel, morph: SheetMorph, state: PlayerState, miniContent: Color) {
    val from = morph.mini["seek"] ?: return
    val to = morph.full["seek"] ?: return
    MorphDrawn(morph, "seek")
    val positionMs = positionOf(model, state)
    val colors = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fraction = if (state.durationMs > 0) positionMs.toFloat() / state.durationMs else 0f
    val waving = if (state.playing) 1f else 0f
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val p = morph.progress()
            val seekStroke = 10.dp.toPx()
            val stroke = lerp(morph.lineHeight.value.toPx().coerceAtLeast(0f), seekStroke, p)
            val start = lerp(from.left, to.left + seekStroke / 2, p)
            val end = lerp(from.right, to.right - seekStroke / 2, p)
            val center = smoothMin(to.center.y, size.height - stroke / 2, 24.dp.toPx())
            val x = start + (end - start) * fraction.coerceIn(0f, 1f)
            val thumbX = lerp(x, to.left + to.width * fraction.coerceIn(0f, 1f), p)
            val thumbWidth = lerp(0f, 10.dp.toPx(), p)
            val thumbHeight = lerp(stroke, 44.dp.toPx(), p)
            scale(if (rtl) -1f else 1f, 1f, Offset((start + end) / 2, center)) {
                drawSongLine(
                    start, end, center, fraction, stroke,
                    gap = lerp(0f, 8.dp.toPx(), p),
                    wave = lerp(0f, 3.5.dp.toPx() * waving, p),
                    phase = morph.phase.floatValue,
                    dot = lerp(0f, 2.dp.toPx(), p),
                    color = colors.primary.copy(alpha = lerp(morph.lineAlpha.value, 1f, p)),
                    trackColor = lerp(miniContent, colors.onPrimaryContainer, coverFade(p)).copy(alpha = lerp(0.16f, 0.22f, p)),
                    sweep = morph.sweep.floatValue,
                    sweepAlpha = morph.loading.value,
                )
                drawRoundRect(colors.primary, Offset(thumbX - thumbWidth / 2, center - thumbHeight / 2), Size(thumbWidth, thumbHeight), CornerRadius(thumbWidth / 2))
            }
        },
    )
}

@Composable
private fun CoverMorph(morph: SheetMorph, state: PlayerState) {
    val track = state.current ?: return
    val from = morph.mini["cover"] ?: return
    val to = morph.full["cover"] ?: return
    MorphDrawn(morph, "cover")
    val side = to.width.roundToInt().coerceAtLeast(1)
    val bleed = morph.bleeds["cover"]?.invoke(to.size) ?: 0f
    Artwork(
        track.thumbnail,
        with(LocalDensity.current) { side.toDp() },
        Modifier
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints.fixed(side, side))
                layout(0, 0) {
                    placeable.placeWithLayer(0, 0) {
                        val p = morph.progress()
                        val bounds = lerp(from, to, p)
                        val rest = morph.scales["cover"]?.invoke() ?: 1f
                        val visible = bounds.width * lerp(1f, rest, p)
                        val scale = visible / side
                        val corner = lerp(morph.coverCorner.toPx(), minOf(to.width / 4f, 32.dp.toPx()) * rest * (1f - bleed), p)
                        scaleX = scale
                        scaleY = scale
                        translationX = bounds.center.x - side / 2f
                        translationY = bounds.center.y - side / 2f
                        leanCover(morph, bleed, p)
                        shape = RoundedCornerShape(corner / scale)
                        clip = true
                        compositingStrategy = if (bleed > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                    }
                }
            }
            .drawWithContent {
                drawContent()
                fadeLowerEdge(bleed * morph.progress())
            },
        shape = RectangleShape,
        maxPx = PLAYER_COVER_PX,
    )
}

private fun DrawScope.fadeLowerEdge(amount: Float) {
    if (amount > 0f) drawRect(Brush.verticalGradient(0.45f to Color.Black, 1f to Color.Black.copy(alpha = 1f - amount)), blendMode = BlendMode.DstIn)
}

@Composable
private fun SheetMorphOverlay(morph: SheetMorph, state: PlayerState, fix: PlaybackFix?, miniContent: Color) {
    val track = state.current ?: return
    val colors = MaterialTheme.colorScheme
    val content = { lerp(miniContent, colors.onPrimaryContainer, coverFade(morph.progress())) }
    for ((slot, next) in listOf("prev" to false, "next" to true)) {
        val from = morph.mini[slot] ?: continue
        val to = morph.full[slot] ?: continue
        val icon = painterResource(if (next) R.drawable.ic_skip_next else R.drawable.ic_skip_previous)
        val enabled = !next || state.hasNext
        val container = if (enabled) colors.primaryContainer else IconButtonDefaults.filledIconButtonColors().disabledContainerColor
        key(slot) {
            MorphDrawn(morph, slot)
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val p = morph.progress()
                    val bounds = lerp(from, to, p)
                    val corner = lerp(bounds.height / 2f, 36.dp.toPx(), p)
                    drawRoundRect(container.copy(alpha = container.alpha * p), bounds.topLeft, bounds.size, CornerRadius(corner))
                    val side = lerp(24.dp.toPx(), 32.dp.toPx(), p)
                    translate(bounds.center.x - side / 2f, bounds.center.y - side / 2f) {
                        with(icon) { draw(Size(side, side), alpha = if (enabled) 1f else 0.38f, colorFilter = ColorFilter.tint(content())) }
                    }
                },
            )
        }
    }
    val titleFrom = morph.mini["title"].takeIf { state.error == null && morph.docked < 0.5f }
    val titleTo = morph.full["title"]
    if (titleFrom != null && titleTo != null) {
        MorphDrawn(morph, "title")
        val miniArtist = miniFitsTwoLines()
        val measurer = rememberTextMeasurer(cacheSize = 2 * (MORPH_TEXT_STEPS + 1))
        val type = MaterialTheme.typography
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val p = morph.progress()
                val step = (p * MORPH_TEXT_STEPS).roundToInt() / MORPH_TEXT_STEPS.toFloat()
                val bounds = lerp(titleFrom, titleTo, p)
                val width = Constraints.fixedWidth(lerp(titleFrom, titleTo, step).width.roundToInt().coerceAtLeast(0))
                val color = content()
                val title = measurer.measure(track.title, lerp(type.titleSmallEmphasized, type.headlineMediumEmphasized, step), TextOverflow.Ellipsis, maxLines = 1, constraints = width)
                val artist = measurer.measure(track.artist, lerp(type.bodyMedium, type.bodyLarge, step), TextOverflow.Ellipsis, maxLines = 1, constraints = width)
                drawText(title, color, bounds.topLeft)
                drawText(artist, color.copy(alpha = lerp(0.75f, 0.8f, p) * if (miniArtist) 1f else p), bounds.topLeft + Offset(0f, title.size.height.toFloat()))
            },
        )
    }
    val playFrom = morph.mini["play"]
    val playTo = morph.full["play"]
    if (playFrom != null && playTo != null) {
        MorphDrawn(morph, "play")
        val bounds = { lerp(playFrom, playTo, morph.progress()) }
        Box(
            Modifier
                .layout { measurable, _ ->
                    val now = bounds()
                    val placeable = measurable.measure(Constraints.fixed(now.width.roundToInt(), now.height.roundToInt()))
                    layout(0, 0) { placeable.place(now.left.roundToInt(), now.top.roundToInt()) }
                }
                .graphicsLayer {
                    val height = bounds().height
                    shape = RoundedCornerShape(if (state.playing) height * 0.29f else height / 2f)
                    clip = true
                }
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimary) {
                PlayGlyph(
                    state.playing,
                    fix,
                    Modifier.layout { measurable, _ ->
                        val end = if (playTo.height > 60.dp.toPx()) 40.dp.toPx() else 22.dp.toPx()
                        val glyph = lerp(22.dp.toPx(), end, morph.progress()).roundToInt()
                        val placeable = measurable.measure(Constraints.fixed(glyph, glyph))
                        layout(glyph, glyph) { placeable.place(0, 0) }
                    },
                )
            }
        }
    }
}

fun sheetTarget(progress: Float, velocity: Float): Float = when {
    velocity < -0.4f -> 1f
    velocity > 0.4f -> 0f
    progress > 0.5f -> 1f
    else -> 0f
}

private class HeardPosition {
    var id = ""
    var position = 0L
    var fraction = 0f
}

private data class MiniPage(val index: Int, val track: Track, val step: Int = 0)

fun neighborIndex(index: Int, step: Int, size: Int, repeatAll: Boolean): Int? {
    val next = index + step
    val target = when {
        next in 0 until size -> next
        repeatAll && size > 1 -> next.mod(size)
        else -> return null
    }
    return target.takeIf { it != index }
}

fun skipDirection(from: Int, to: Int, size: Int, step: Int = 0): Int = when {
    step != 0 && size > 0 && to == (from + step).mod(size) -> step
    from == size - 1 && to == 0 && size > 2 -> 1
    from == 0 && to == size - 1 && size > 2 -> -1
    to < from -> -1
    else -> 1
}

@Composable
private fun MiniPlayer(state: PlayerState, model: MuzikViewModel, morph: SheetMorph, content: Color, onOpen: () -> Unit, modifier: Modifier) {
    val track = state.current ?: return
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val spring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val latest by rememberUpdatedState(state)
    var shown by remember { mutableStateOf(MiniPage(state.index, track)) }
    var incoming by remember { mutableStateOf<MiniPage?>(null) }
    var direction by remember { mutableIntStateOf(1) }
    val page = remember { Animatable(0f) }
    val pull = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(1) }
    var dragged by remember { mutableFloatStateOf(0f) }
    var swiping by remember { mutableStateOf(false) }
    val fling = with(LocalDensity.current) { 500.dp.toPx() }
    val reach = with(LocalDensity.current) { MINI_SWIPE_REACH.toPx() }
    val haptics = LocalHapticFeedback.current
    val positionMs = positionOf(model, state)
    val fraction = if (state.durationMs > 0) (positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    val rewind = remember { Animatable(0f) }
    val heard = remember { HeardPosition() }
    SideEffect {
        if (shown.track.id != track.id) return@SideEffect
        if (heard.id == track.id && incoming == null && positionMs < heard.position - 500) {
            val from = maxOf(heard.fraction, rewind.value)
            scope.launch {
                rewind.snapTo(from)
                rewind.animateTo(0f, spring)
            }
        }
        heard.id = track.id
        heard.position = positionMs
        heard.fraction = fraction
    }
    val lineColor = colors.primary
    val lineTrack = content.copy(alpha = 0.16f)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    LaunchedEffect(state.index, track.id) {
        val target = MiniPage(state.index, track)
        if (track.id == shown.track.id) {
            shown = target
            incoming = null
            page.snapTo(0f)
            return@LaunchedEffect
        }
        try {
            val pending = incoming
            if (pending?.track?.id != track.id) {
                if (pending != null) shown = pending
                direction = skipDirection(shown.index, state.index, state.queue.size, state.step)
                incoming = target
                page.snapTo(0f)
            }
            page.animateTo(1f, spring)
        } finally {
            shown = target
        }
        incoming = null
        page.snapTo(0f)
    }
    suspend fun settle() {
        incoming?.takeIf { it.track.id == latest.current?.id }?.let { shown = it }
        incoming = null
        page.snapTo(0f)
    }
    val drag = rememberDraggableState { delta ->
        dragged += delta
        val now = latest
        val step = if (dragged < 0f) 1 else -1
        val target = neighborIndex(now.index, step, now.queue.size, now.repeatMode == Player.REPEAT_MODE_ALL)
        val song = if (target != null) now.queue[target] else now.nextSuggestion.takeIf { step == 1 }
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (song == null) {
                incoming = null
                page.snapTo(0f)
                pull.snapTo(dragged * 0.25f)
            } else {
                direction = step
                incoming = MiniPage(target ?: now.queue.size, song)
                pull.snapTo(0f)
                page.snapTo((abs(dragged) / maxOf(width.toFloat(), reach)).coerceAtMost(1f))
            }
        }
    }
    CompositionLocalProvider(LocalContentColor provides content) {
        Row(
            modifier.fillMaxWidth().height(MINI_PLAYER_HEIGHT)
                .thresholdHaptics { swiping && incoming != null && page.value > MINI_SWIPE_COMMIT }
                .draggable(
                    drag,
                    Orientation.Horizontal,
                    onDragStarted = {
                        dragged = 0f
                        settle()
                        swiping = true
                    },
                    onDragStopped = { velocity ->
                        swiping = false
                        launch { pull.animateTo(0f, spring) }
                        val target = incoming
                        if (target != null && (page.value > MINI_SWIPE_COMMIT || -velocity * direction > fling)) {
                            haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                            if (direction == 1) model.next() else model.previousSong()
                            delay(1_000)
                            if (incoming == target && latest.current?.id != target.track.id) {
                                page.animateTo(0f, spring)
                                incoming = null
                            }
                        } else if (target != null) {
                            page.animateTo(0f, spring)
                            incoming = null
                        }
                    },
                )
                .clickable(role = Role.Button, onClickLabel = "Open player", onClick = onOpen)
                .drawWithContent {
                    drawContent()
                    if (morph.hidden("seek")) return@drawWithContent
                    val stroke = morph.lineHeight.value.toPx().coerceAtLeast(0f)
                    val center = size.height - stroke / 2
                    val leaving = incoming != null || shown.track.id != track.id
                    val shownFraction = if (leaving) heard.fraction * (1f - page.value) else maxOf(fraction, rewind.value)
                    scale(if (rtl) -1f else 1f, 1f, Offset(size.width / 2, center)) {
                        drawSongLine(
                            0f, size.width, center, shownFraction, stroke,
                            gap = 0f, wave = 0f, phase = 0f, dot = 0f,
                            color = lineColor.copy(alpha = morph.lineAlpha.value),
                            trackColor = lineTrack,
                            sweep = morph.sweep.floatValue,
                            sweepAlpha = morph.loading.value,
                        )
                    }
                }
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.weight(1f).fillMaxHeight().clipToBounds().swipeFade { swipeFadeAmount(page.value, abs(pull.value) / MINI_SWIPE_FADE.toPx()) }.onSizeChanged { width = it.width.coerceAtLeast(1) }) {
                val next = incoming
                MiniInfo(
                    shown.track,
                    state.error.takeIf { shown.track.id == track.id },
                    morph,
                    Modifier.graphicsLayer {
                        translationX = -direction * page.value * width + pull.value
                        alpha = if (next == null) 1f else 1f - 0.7f * page.value.coerceIn(0f, 1f)
                    }.padding(start = 8.dp),
                    Modifier.morphSlot(morph, "cover", mini = true, active = next == null),
                    Modifier.morphSlot(morph, "title", mini = true, active = next == null && state.error == null),
                )
                if (next != null) {
                    MiniInfo(
                        next.track,
                        state.error.takeIf { next.track.id == track.id },
                        morph,
                        Modifier.graphicsLayer {
                            translationX = direction * (1f - page.value) * width
                            alpha = 0.3f + 0.7f * page.value.coerceIn(0f, 1f)
                        }.padding(start = 8.dp),
                    )
                }
            }
            val skip = IconButtonDefaults.iconButtonColors(contentColor = content)
            WithTooltip("Previous track") {
                IconButton({ skipWith(haptics, model::previous) }, Modifier.morphSlot(morph, "prev", mini = true), colors = skip) {
                    Icon(painterResource(R.drawable.ic_skip_previous), "Previous track")
                }
            }
            PlayPause(state, model, Modifier.size(48.dp).morphSlot(morph, "play", mini = true), playingCorner = 14.dp)
            WithTooltip("Next track") {
                IconButton({ skipWith(haptics, model::next) }, Modifier.morphSlot(morph, "next", mini = true), enabled = state.hasNext, colors = skip) {
                    Icon(painterResource(R.drawable.ic_skip_next), "Next track")
                }
            }
        }
    }
}

internal fun swipeFadeAmount(page: Float, pull: Float): Float = maxOf(minOf(page, 1f - page) / 0.12f, pull).coerceIn(0f, 1f)

private fun Modifier.swipeFade(amount: Density.() -> Float) =
    graphicsLayer { compositingStrategy = if (amount() > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
        .drawWithContent {
            drawContent()
            val edge = minOf(MINI_SWIPE_FADE.toPx() / size.width, 0.25f) * amount()
            if (edge > 0f) {
                drawRect(
                    Brush.horizontalGradient(0f to Color.Transparent, edge to Color.Black, 1f - edge to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn,
                )
            }
        }

@Composable
private fun MiniInfo(track: Track, error: String?, morph: SheetMorph, modifier: Modifier, cover: Modifier = Modifier, titles: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Artwork(
            track.thumbnail,
            48.dp,
            cover.graphicsLayer {
                shape = RoundedCornerShape(morph.coverCorner)
                clip = true
            },
            shape = RectangleShape,
        )
        Column(Modifier.weight(1f).padding(start = 12.dp).then(titles).graphicsLayer { alpha = (1f - 2f * morph.docked).coerceAtLeast(0f) }) {
            if (!miniFitsTwoLines()) {
                Text(error ?: track.title, style = MaterialTheme.typography.titleSmallEmphasized, color = if (error != null) colors.error else Color.Unspecified, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else if (error != null) {
                Text(track.title, style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(error, style = MaterialTheme.typography.bodyMedium, color = colors.error, maxLines = 2, overflow = TextOverflow.Ellipsis)
            } else {
                Text(track.title, style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun miniFitsTwoLines(): Boolean {
    val type = MaterialTheme.typography
    return with(LocalDensity.current) { type.titleSmallEmphasized.lineHeight.toDp() + type.bodyMedium.lineHeight.toDp() <= MINI_PLAYER_HEIGHT }
}

@Composable
private fun PlayPause(
    state: PlayerState,
    model: MuzikViewModel,
    modifier: Modifier,
    playingCorner: Dp,
    interaction: MutableInteractionSource? = null,
    press: State<Float>? = null,
) {
    val corner by animateDpAsState(if (state.playing) playingCorner else 48.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "play shape")
    val haptics = LocalHapticFeedback.current
    val fix = playbackFix(state, model)
    WithTooltip(fix?.label ?: if (state.playing) "Pause" else "Play") {
        FilledIconButton(
            {
                if (fix != null) {
                    haptics.performHapticFeedback(fix.haptic)
                    fix.action()
                } else {
                    haptics.performHapticFeedback(if (state.playing) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                    model.toggle()
                }
            },
            modifier.semantics {
                contentDescription = fix?.let { "${it.label}. ${state.error}" } ?: if (state.playing) "Pause" else "Play"
                if (state.buffering) stateDescription = "Loading"
            },
            shape = RoundedCornerShape(corner - 10.dp * (press?.value ?: 0f)),
            interactionSource = interaction,
        ) {
            val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
            AnimatedContent(
                state.buffering to fix?.icon,
                transitionSpec = { fadeIn(effects) + scaleIn(spatial, initialScale = 0.6f) togetherWith fadeOut(effects) + scaleOut(spatial, targetScale = 0.6f) },
                contentAlignment = Alignment.Center,
                label = "play loading",
            ) { (loading, _) ->
                if (loading) LoadingIndicator(Modifier.playIconSize(1.6f), color = LocalContentColor.current) else PlayGlyph(state.playing, fix, Modifier.playIconSize())
            }
        }
    }
}

private class PlaybackFix(@param:DrawableRes val icon: Int, val label: String, val haptic: HapticFeedbackType, val action: () -> Unit)

@Composable
private fun playbackFix(state: PlayerState, model: MuzikViewModel): PlaybackFix? {
    val saved by model.downloadedTracks.collectAsStateWithLifecycle()
    val failure = state.failure?.takeIf { it != PlaybackFailure.RETRYING } ?: return null
    return when {
        failure == PlaybackFailure.UNAVAILABLE && state.hasNext -> PlaybackFix(R.drawable.ic_skip_next, "Play next song", HapticFeedbackType.SegmentTick) {
            model.next()
            model.retry()
        }
        failure == PlaybackFailure.BLOCKED && saved.isNotEmpty() -> PlaybackFix(R.drawable.ic_download_done, "Play downloads", HapticFeedbackType.Confirm) { model.play(saved, source = PlaySource.LIBRARY) }
        else -> PlaybackFix(R.drawable.ic_refresh, "Try again", HapticFeedbackType.Confirm, model::retry)
    }
}

@Composable
private fun PlayGlyph(playing: Boolean, fix: PlaybackFix?, modifier: Modifier) {
    if (fix != null) Icon(painterResource(fix.icon), null, modifier) else PlayPauseGlyph(playing, modifier)
}

@Composable
private fun PlayPauseGlyph(playing: Boolean, modifier: Modifier) {
    val morph = animateFloatAsState(if (playing) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "play pause")
    val color = LocalContentColor.current
    Canvas(modifier) {
        val unit = this.size.minDimension / 24f
        val t = morph.value.coerceIn(-0.1f, 1.1f)
        fun mix(play: Float, pause: Float) = (play + (pause - play) * t) * unit
        val left = Path().apply {
            moveTo(mix(8f, 6f), mix(5f, 5f))
            lineTo(mix(13.5f, 10f), mix(8.5f, 5f))
            lineTo(mix(13.5f, 10f), mix(15.5f, 19f))
            lineTo(mix(8f, 6f), mix(19f, 19f))
            close()
        }
        val right = Path().apply {
            moveTo(mix(13.5f, 14f), mix(8.5f, 5f))
            lineTo(mix(19f, 18f), mix(12f, 5f))
            lineTo(mix(19f, 18f), mix(12f, 19f))
            lineTo(mix(13.5f, 14f), mix(15.5f, 19f))
            close()
        }
        val round = Stroke(width = 2f * unit, join = StrokeJoin.Round)
        for (path in listOf(left, right)) {
            drawPath(path, color)
            drawPath(path, color, style = round)
        }
    }
}

@Composable
private fun popScale(key: Any?): State<Float> {
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(key) {
        if (first) {
            first = false
        } else {
            scale.snapTo(0.72f)
            scale.animateTo(1f, spring)
        }
    }
    return scale.asState()
}

@Composable
private fun SkipButton(next: Boolean, enabled: Boolean, onClick: () -> Unit, colors: IconButtonColors, interaction: MutableInteractionSource, press: State<Float>, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    WithTooltip(if (next) "Next track" else "Previous track") {
        FilledIconButton(
            { skipWith(haptics, onClick) },
            modifier,
            enabled = enabled,
            shape = RoundedCornerShape(36.dp - 16.dp * press.value),
            colors = colors,
            interactionSource = interaction,
        ) {
            Icon(
                painterResource(if (next) R.drawable.ic_skip_next else R.drawable.ic_skip_previous),
                if (next) "Next track" else "Previous track",
                Modifier.size(32.dp).graphicsLayer { translationX = (if (next) 6.dp else (-6).dp).toPx() * press.value },
            )
        }
    }
}

private fun Modifier.pressWidth(height: Dp, width: () -> Float) = layout { measurable, constraints ->
    val size = Constraints.fixed(width().dp.roundToPx(), height.roundToPx())
    val placeable = measurable.measure(constraints.constrain(size))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

private fun Modifier.playIconSize(scale: Float = 1f) = layout { measurable, constraints ->
    val side = ((constraints.maxHeight.toDp() * 0.375f + 4.dp) * scale).roundToPx()
    val placeable = measurable.measure(Constraints.fixed(side, side))
    layout(side, side) { placeable.place(0, 0) }
}

@Composable
private fun pressState(interaction: MutableInteractionSource): State<Float> {
    val pressed by interaction.collectIsPressedAsState()
    return animateFloatAsState(if (pressed) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "press")
}

@Composable
private fun FullPlayer(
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

private class BleedShape(private val card: Float, private val full: Float) : Shape {
    fun grown(size: Size): Float = if (full > card) ((size.width - card) / (full - card)).coerceIn(0f, 1f) else 0f

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        RoundedCornerShape(minOf(size.minDimension / 4, with(density) { 32.dp.toPx() }) * (1f - grown(size))).createOutline(size, layoutDirection, density)
}

private val TILT_REACH = 11.dp
private val TILT_BACKDROP_REACH = 26.dp
private const val TILT_ZOOM = 0.07f
private const val TILT_BACKDROP_ZOOM = 0.14f
private const val TILT_DEGREES = 9f

private fun GraphicsLayerScope.leanCover(morph: SheetMorph, bleed: Float, amount: Float = 1f) {
    val lean = morph.lean * amount
    translationX -= lean.x * TILT_REACH.toPx() * bleed
    translationY -= lean.y * TILT_REACH.toPx() * bleed
    rotationY = lean.x * TILT_DEGREES * (1f - bleed)
    rotationX = -lean.y * TILT_DEGREES * (1f - bleed)
}

private fun DrawScope.drawSheen(lean: Offset, amount: Float) {
    if (amount <= 0f) return
    drawRect(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.32f * amount), Color.Transparent),
            center = Offset(size.width * (0.5f + 0.45f * lean.x), size.height * (0.35f + 0.45f * lean.y)),
            radius = size.width * 0.6f,
        ),
        blendMode = BlendMode.SrcAtop,
    )
}

private object PlayerArtworkShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        RoundedCornerShape(minOf(size.minDimension / 4, with(density) { 32.dp.toPx() })).createOutline(size, layoutDirection, density)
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

@Composable
private fun WavySeekTrack(fraction: () -> Float, playing: Boolean, color: Color, trackColor: Color, morph: SheetMorph, modifier: Modifier) {
    val amplitude = animateFloatAsState(if (playing) 1f else 0f, MaterialTheme.motionScheme.slowEffectsSpec(), label = "wave height")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.fillMaxWidth().height(28.dp).graphicsLayer { scaleX = if (rtl) -1f else 1f }) {
        val stroke = 10.dp.toPx()
        drawSongLine(
            stroke / 2, size.width - stroke / 2, size.height / 2, fraction(), stroke,
            gap = 8.dp.toPx(),
            wave = 3.5.dp.toPx() * amplitude.value,
            phase = morph.phase.floatValue,
            dot = 2.dp.toPx(),
            color = color,
            trackColor = trackColor,
            sweep = morph.sweep.floatValue,
            sweepAlpha = morph.loading.value,
        )
    }
}

@Composable
private fun Playing(
    model: MuzikViewModel,
    state: PlayerState,
    actions: TrackActions,
    morph: SheetMorph,
    rest: State<Float>,
    active: Boolean,
    artwork: @Composable (Track) -> Modifier,
    play: Modifier,
    openArtist: (Track) -> Unit,
) {
    val track = state.current ?: return
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    var menu by rememberSaveable { mutableStateOf(false) }
    var sleeping by rememberSaveable { mutableStateOf(false) }
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val accent = MaterialTheme.colorScheme.primary
    val tint = onContainer.copy(alpha = 0.16f)
    val scope = rememberCoroutineScope()
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val grow = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val textShift = with(LocalDensity.current) { 48.dp.roundToPx() }
    fun AnimatedContentTransitionScope<MiniPage>.trackSlide(cover: Boolean): ContentTransform {
        val step = skipDirection(initialState.index, targetState.index, state.queue.size, targetState.step)
        val enter = slideInHorizontally(slide) { step * if (cover) it else textShift } + fadeIn(fade)
        val exit = slideOutHorizontally(slide) { -step * if (cover) it else textShift } + fadeOut(fade)
        return (if (cover) enter + scaleIn(grow, 0.88f) togetherWith exit + scaleOut(grow, 0.88f) else enter togetherWith exit)
            .using(SizeTransform(clip = false))
    }
    val current = MiniPage(state.index, track, state.step)
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        val bleed = animateFloatAsState(if (state.playing || state.buffering) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "cover bleed")
        var origin by remember { mutableStateOf(Offset.Unspecified) }
        var screen by remember { mutableIntStateOf(0) }
        BoxWithConstraints(
            Modifier.weight(1f, fill = false).onGloballyPositioned { box ->
                val sheet = morph.sheet?.takeIf { it.isAttached } ?: return@onGloballyPositioned
                origin = sheet.localPositionOf(box, Offset.Zero)
                screen = box.findRootCoordinates().size.width
            },
        ) {
            val side = minOf(480.dp, maxWidth, maxHeight)
            val card = with(LocalDensity.current) { side.toPx() }
            val edges = 24.dp
            val shape = remember(card, screen) { BleedShape(card, screen.toFloat()) }
            AnimatedContent(current, transitionSpec = { trackSlide(cover = true) }, contentKey = { it.track.id }, label = "cover") { page ->
                Artwork(
                    page.track.thumbnail,
                    side,
                    Modifier
                        .layout { measurable, constraints ->
                            val cardPx = card.roundToInt()
                            val start = origin
                            val fits = start.isSpecified && screen > cardPx && start.x < edges.toPx() && abs(screen - (2 * start.x + cardPx)) < 2f
                            val amount = if (fits) bleed.value.coerceAtLeast(0f) else 0f
                            val size = (cardPx + (screen - cardPx) * amount).roundToInt().coerceAtLeast(cardPx)
                            val placeable = measurable.measure(Constraints.fixed(size, size))
                            layout(cardPx, cardPx) {
                                if (fits) placeable.place((-start.x * amount).roundToInt(), (-start.y * amount).roundToInt()) else placeable.place(0, 0)
                            }
                        }
                        .then(artwork(page.track))
                        .morphSlot(morph, "cover", mini = false, active = active && page.track.id == track.id, scale = { rest.value * (1f + TILT_ZOOM * morph.leanAmount * bleed.value.coerceIn(0f, 1f)) }, bleed = shape::grown)
                        .graphicsLayer {
                            val grown = shape.grown(size)
                            scaleX = rest.value * (1f + TILT_ZOOM * morph.leanAmount * grown)
                            scaleY = scaleX
                            leanCover(morph, grown)
                            compositingStrategy = if (grown > 0f || morph.leanAmount > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                        }
                        .drawWithContent {
                            drawContent()
                            drawSheen(morph.lean, morph.leanAmount * (1f - shape.grown(size)))
                            fadeLowerEdge(shape.grown(size))
                        },
                    maxPx = PLAYER_COVER_PX,
                    shape = shape,
                )
            }
        }
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnimatedContent(current, Modifier.weight(1f), transitionSpec = { trackSlide(cover = false) }, contentKey = { it.track.id }, label = "title") { page ->
                Column(Modifier.fillMaxWidth().morphSlot(morph, "title", mini = false, active = active && page.track.id == track.id)) {
                    MarqueeText(page.track.title, MaterialTheme.typography.headlineMediumEmphasized)
                    Box(Modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClickLabel = "Open artist") { openArtist(page.track) }) {
                        MarqueeText(page.track.artist, MaterialTheme.typography.bodyLarge, onContainer.copy(alpha = 0.8f))
                    }
                }
            }
            val isLiked = track.id in liked
            val haptics = LocalHapticFeedback.current
            val likeCorner by animateDpAsState(if (isLiked) 16.dp else 24.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "like shape")
            val burst = remember(track.id) { Animatable(0f) }
            val ring = remember(track.id) { Animatable(1f) }
            val burstSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
            val ringSpec = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
            val cookie = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie7Sided) }
            val cookiePath = remember { Path() }
            WithTooltip(if (isLiked) "Remove from liked songs" else "Add to liked songs") {
                FilledIconButton(
                    {
                        haptics.performHapticFeedback(if (isLiked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                        if (!isLiked) {
                            scope.launch {
                                burst.snapTo(0f)
                                burst.animateTo(0f, burstSpec, initialVelocity = 57f)
                            }
                            scope.launch {
                                ring.snapTo(0f)
                                ring.animateTo(1f, ringSpec)
                            }
                        }
                        actions.onLike(track)
                    },
                    Modifier.size(48.dp).drawBehind {
                        val amount = burst.value
                        if (amount > 0f) {
                            cookiePath.rewind()
                            cookie.toPath(amount.coerceAtMost(1f), cookiePath)
                            val side = size.minDimension * (1f + 0.25f * amount)
                            withTransform({
                                rotate(30f * amount)
                                translate(center.x - side / 2f, center.y - side / 2f)
                                scale(side, side, Offset.Zero)
                            }) { drawPath(cookiePath, accent) }
                        }
                        val spread = ring.value
                        if (spread < 1f) {
                            drawCircle(accent.copy(alpha = 1f - spread), size.minDimension / 2f * (0.9f + spread), style = Stroke(3.dp.toPx() * (1f - spread)))
                        }
                    },
                    shape = RoundedCornerShape(likeCorner),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isLiked) accent else tint,
                        contentColor = if (isLiked) MaterialTheme.colorScheme.onPrimary else onContainer,
                    ),
                ) {
                    key(track.id) {
                        val pop by popScale(isLiked)
                        Icon(
                            painterResource(if (isLiked) R.drawable.ic_favorite else R.drawable.ic_favorite_outline),
                            if (isLiked) "Remove from liked songs" else "Add to liked songs",
                            Modifier.graphicsLayer { scaleX = pop; scaleY = pop },
                        )
                    }
                }
            }
            WithTooltip("More options") {
                FilledIconButton(
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        menu = true
                    },
                    Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = tint, contentColor = onContainer),
                ) {
                    Icon(painterResource(R.drawable.ic_more_vert), "More for ${track.title}")
                }
            }
        }
        val duration = state.durationMs.coerceAtLeast(1)
        val positionMs = positionOf(model, state)
        val slider = remember(duration) { SliderState(positionMs.toFloat().coerceIn(0f, duration.toFloat()), 0, 0f..duration.toFloat()) }
        LaunchedEffect(slider, positionMs) { if (!slider.isDragging) slider.value = positionMs.toFloat() }
        val shown = slider.value
        val seekInteraction = remember { MutableInteractionSource() }
        val haptics = LocalHapticFeedback.current
        var seekEdge by remember { mutableStateOf<Float?>(null) }
        DisposableEffect(morph) { onDispose { MORPH_PLAYING_KEYS.forEach(morph.full::remove) } }
        val seekHeard = remember { HeardPosition() }
        val drain = remember(track.id) { Animatable(if (seekHeard.id.isNotEmpty() && seekHeard.id != track.id) seekHeard.fraction else 0f) }
        LaunchedEffect(drain) { drain.animateTo(0f, grow) }
        SideEffect {
            seekHeard.id = track.id
            seekHeard.fraction = if (state.durationMs > 0) (positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
        }
        val seekShown = { maxOf(slider.coercedValueAsFraction, drain.value) }
        var seekWidth by remember { mutableIntStateOf(0) }
        val seekRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val seekAlpha by animateFloatAsState(if (state.failure != null) 0.38f else 1f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "seek alpha")
        Column(Modifier.padding(horizontal = 8.dp).graphicsLayer { alpha = seekAlpha }) {
            Slider(
                state = slider,
                onValueChange = {
                    val edge = it.takeIf { value -> value == 0f || value == duration.toFloat() }
                    if (edge != null && edge != seekEdge) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    seekEdge = edge
                    slider.value = it
                },
                onValueChangeFinished = {
                    if (seekEdge == null) haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    seekEdge = null
                    model.seek(slider.value.toLong())
                },
                enabled = state.durationMs > 0 && state.failure == null,
                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary),
                interactionSource = seekInteraction,
                thumb = {
                    SliderDefaults.Thumb(
                        interactionSource = seekInteraction,
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary),
                        enabled = state.durationMs > 0 && state.failure == null,
                        thumbSize = DpSize(10.dp, 44.dp),
                        modifier = Modifier.graphicsLayer {
                            alpha = if (morph.hidden("seek")) 0f else 1f
                            translationX = (seekShown() - slider.coercedValueAsFraction) * seekWidth * if (seekRtl) -1f else 1f
                        },
                    )
                },
                track = {
                    WavySeekTrack(
                        seekShown, state.playing, MaterialTheme.colorScheme.primary, onContainer.copy(alpha = 0.22f), morph,
                        Modifier.morphSlot(morph, "seek", mini = false, active = active).onSizeChanged { seekWidth = it.width },
                    )
                },
                modifier = Modifier.semantics { stateDescription = "${formatTime(shown.toLong())} of ${formatTime(state.durationMs)}" },
            )
            Row {
                Text(formatTime(shown.toLong()), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Text(if (state.durationMs > 0) formatTime(state.durationMs) else "--:--", style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val side = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
            val previousTouch = remember { MutableInteractionSource() }
            val playTouch = remember { MutableInteractionSource() }
            val nextTouch = remember { MutableInteractionSource() }
            val previousPress = pressState(previousTouch)
            val playPress = pressState(playTouch)
            val nextPress = pressState(nextTouch)
            SkipButton(
                next = false, enabled = true, onClick = model::previous, colors = side, interaction = previousTouch, press = previousPress,
                modifier = Modifier.morphSlot(morph, "prev", mini = false, active = active).pressWidth(96.dp) { 72f + 12f * previousPress.value - 8f * playPress.value },
            )
            PlayPause(
                state, model,
                play.pressWidth(96.dp) { 144f + 16f * playPress.value - 12f * (previousPress.value + nextPress.value) },
                playingCorner = 28.dp, interaction = playTouch, press = playPress,
            )
            SkipButton(
                next = true, enabled = state.hasNext, onClick = model::next, colors = side, interaction = nextTouch, press = nextPress,
                modifier = Modifier.morphSlot(morph, "next", mini = false, active = active).pressWidth(96.dp) { 72f + 12f * nextPress.value - 8f * playPress.value },
            )
        }
        SleepStatus(model)
    }
    if (menu) {
        val download = downloads[track.id]
        val haptics = LocalHapticFeedback.current
        SongSheet(
            onDismiss = { menu = false },
            header = { TrackSheetHeader(track) },
            actions = buildList {
                add(actions.radioAction(track))
                add(sheetAction("Go to artist", R.drawable.ic_music_note) { openArtist(track) })
                add(sheetAction("Add to playlist", R.drawable.ic_playlist_add) { actions.onAddToPlaylist(track) })
                if (download == null || download == DownloadState.FAILED) add(sheetAction("Download", R.drawable.ic_download) { actions.onDownload(track) })
                if (download == DownloadState.DONE) add(sheetAction("Export song", R.drawable.ic_ios_share) { actions.onExport(track) })
                add(sheetAction("Sleep timer", R.drawable.ic_bedtime) { sleeping = true })
                if (download == DownloadState.DONE || download == DownloadState.QUEUED) {
                    add(sheetAction("Remove download", R.drawable.ic_delete, destructive = true) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        actions.onRemoveDownload(track)
                    })
                }
            },
        )
    }
    if (sleeping) SleepSheet(model) { sleeping = false }
}

@Composable
private fun RepeatButton(mode: Int, onClick: () -> Unit) {
    val (icon, label) = when (mode) {
        Player.REPEAT_MODE_ALL -> R.drawable.ic_repeat to "All"
        Player.REPEAT_MODE_ONE -> R.drawable.ic_repeat_one to "One"
        else -> R.drawable.ic_repeat to "Off"
    }
    var turns by remember { mutableIntStateOf(0) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(mode) { if (first) first = false else turns++ }
    val spin by animateFloatAsState(turns * 360f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "repeat spin")
    val haptics = LocalHapticFeedback.current
    val cycle = {
        haptics.performHapticFeedback(
            when (nextRepeatMode(mode)) {
                Player.REPEAT_MODE_ALL -> HapticFeedbackType.ToggleOn
                Player.REPEAT_MODE_ONE -> HapticFeedbackType.SegmentTick
                else -> HapticFeedbackType.ToggleOff
            },
        )
        onClick()
    }
    ToggleIcon(mode != Player.REPEAT_MODE_OFF, "Repeat", cycle, Modifier.semantics { stateDescription = label }) {
        Icon(painterResource(icon), "Repeat", Modifier.graphicsLayer { rotationZ = spin })
    }
}

@Composable
private fun ToggleIcon(on: Boolean, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    WithTooltip(label) {
        FilledIconToggleButton(
            on,
            { onClick() },
            modifier = modifier,
            shapes = IconButtonDefaults.toggleableShapes(),
            colors = IconButtonDefaults.filledIconToggleButtonColors(
                containerColor = Color.Transparent,
                contentColor = LocalContentColor.current,
                checkedContainerColor = MaterialTheme.colorScheme.primary,
                checkedContentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            content = content,
        )
    }
}

private val SLEEP_MINUTES = listOf(15, 30, 45, 60)

fun sleepLabel(sleep: Sleep, nowMs: Long): String? = when (sleep) {
    Sleep.Off -> null
    Sleep.EndOfTrack -> "Pauses after this song"
    is Sleep.At -> "Pauses in ${((sleep.elapsedMs - nowMs + 59_999) / 60_000).coerceAtLeast(1)} min"
}

@Composable
private fun ShuffleButton(on: Boolean, onClick: () -> Unit) {
    val pop by popScale(on)
    val haptics = LocalHapticFeedback.current
    ToggleIcon(on, "Shuffle", {
        haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
        onClick()
    }) {
        Icon(painterResource(R.drawable.ic_shuffle), "Shuffle", Modifier.graphicsLayer { scaleX = pop; scaleY = pop })
    }
}

@Composable
private fun SleepSheet(model: MuzikViewModel, onDismiss: () -> Unit) {
    val sleep by model.sleep.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val pick = { value: Sleep ->
        haptics.performHapticFeedback(if (value == Sleep.Off) HapticFeedbackType.ToggleOff else HapticFeedbackType.Confirm)
        model.setSleep(value)
    }
    RecedePage()
    ActionSheet(
        "Sleep timer",
        icon = painterResource(R.drawable.ic_bedtime),
        onDismiss = onDismiss,
        actions = buildList {
            for (minutes in SLEEP_MINUTES) {
                add(sheetAction(if (minutes == 60) "1 hour" else "$minutes minutes", R.drawable.ic_timer) {
                    pick(Sleep.At(SystemClock.elapsedRealtime() + minutes * 60_000L))
                })
            }
            add(sheetAction("End of song", R.drawable.ic_music_note) { pick(Sleep.EndOfTrack) })
            if (sleep != Sleep.Off) add(sheetAction("Turn off timer", R.drawable.ic_close) { pick(Sleep.Off) })
        },
    )
}

@Composable
private fun SleepStatus(model: MuzikViewModel) {
    val sleep by model.sleep.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(sleep) {
        while (sleep is Sleep.At) {
            now = SystemClock.elapsedRealtime()
            delay(1_000)
        }
    }
    Text(sleepLabel(sleep, now).orEmpty(), style = MaterialTheme.typography.labelLargeEmphasized)
}

@Composable
private fun LyricsView(model: MuzikViewModel, state: PlayerState, timing: Boolean) {
    val track = state.current ?: return
    val lyrics by model.lyrics.collectAsStateWithLifecycle()
    val offset by model.lyricsOffset.collectAsStateWithLifecycle()
    val synced = (lyrics as? Loadable.Ready)?.value?.synced == true
    Column(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            timing && synced,
            enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            LyricsTiming(offset, model)
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when (val current = lyrics) {
                Loadable.Idle, Loadable.Loading -> LyricsSkeleton()
                is Loadable.Failed -> Message("Could not load lyrics.", "Try again") { model.loadLyrics(track) }
                is Loadable.Ready -> {
                    val value = current.value ?: return@Box Message("No lyrics found for this song.")
                    if (!value.synced) {
                        val text = remember(value) { value.text.lines().joinToString("\n") { line -> romanize(line)?.let { "$line\n$it" } ?: line } }
                        Column(Modifier.fadeEdges().verticalScroll(rememberScrollState()).padding(24.dp)) {
                            Text(text, style = MaterialTheme.typography.titleLarge)
                            LyricsCredit()
                        }
                        return@Box
                    }
                    val romanized = remember(value) { value.lines.map { romanize(it.text) } }
                    val position = positionOf(model, state) - offset
                    val active = currentLine(value.lines, position)
                    val sung = remember { mutableStateOf(-1 to 0f) }
                    val start = value.lines.getOrNull(active)?.timeMs ?: 0L
                    val end = value.lines.getOrNull(active + 1)?.timeMs ?: (start + LAST_LYRIC_MS)
                    val progress = ((position - start).toFloat() / (end - start).coerceAtLeast(1L)).coerceIn(0f, 1f)
                    SideEffect { sung.value = active to progress }
                    val list = rememberLazyListState()
                    val dragged by list.interactionSource.collectIsDraggedAsState()
                    var browsing by remember { mutableStateOf(false) }
                    LaunchedEffect(dragged) { if (dragged) browsing = true }
                    LaunchedEffect(active) {
                        browsing = false
                        if (active > 2) list.animateScrollToItem(active - 2)
                    }
                    LazyColumn(
                        state = list,
                        modifier = Modifier.fadeEdges().padding(horizontal = 24.dp),
                        contentPadding = PaddingValues(vertical = 24.dp),
                    ) {
                        itemsIndexed(value.lines) { index, line ->
                            val place = index.compareTo(active)
                            val scale = animateFloatAsState(if (place == 0) 1f else LYRIC_REST_SCALE, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "lyric scale")
                            val dim by animateFloatAsState(
                                when {
                                    place == 0 -> 1f
                                    place < 0 -> 0.36f
                                    else -> 0.72f
                                },
                                MaterialTheme.motionScheme.defaultEffectsSpec(),
                                label = "lyric alpha",
                            )
                            val focus = animateDpAsState(if (dragged || browsing) 0.dp else lyricBlur(index, active), MaterialTheme.motionScheme.defaultEffectsSpec(), label = "lyric focus")
                            Column(
                                Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Play from this line") { model.seek((line.timeMs + offset).coerceAtLeast(0)) }
                                    .padding(vertical = 8.dp)
                                    .graphicsLayer {
                                        scaleX = scale.value
                                        scaleY = scale.value
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        val radius = focus.value.toPx()
                                        renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Decal) else null
                                    },
                            ) {
                                val text = line.text.ifBlank { "♪" }
                                val style = MaterialTheme.typography.headlineSmallEmphasized
                                val content = LocalContentColor.current
                                if (place == 0) {
                                    val fill by animateFloatAsState(sung.value.let { (at, part) -> if (at == index) part else 0f }, tween(LYRIC_TICK_MS, easing = LinearEasing), label = "lyric fill")
                                    Text(text, style = style.copy(brush = lyricFill(fill, MaterialTheme.colorScheme.primary, content)))
                                } else {
                                    Text(text, style = style, color = content.copy(alpha = dim))
                                }
                                romanized[index]?.let {
                                    Text(it, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(alpha = 0.75f))
                                }
                            }
                        }
                        item { LyricsCredit() }
                    }
                }
            }
        }
    }
}

internal fun lyricBlur(line: Int, current: Int): Dp = if (current < 0) 0.dp else 0.8.dp * abs(line - current).coerceAtMost(4)

private const val LYRIC_REST_SCALE = 0.86f
private const val LYRIC_TICK_MS = 500
private const val LAST_LYRIC_MS = 5_000L
private const val LYRIC_EDGE = 0.08f

private fun lyricFill(fill: Float, sung: Color, rest: Color): Brush {
    val edge = fill * (1f + LYRIC_EDGE) - LYRIC_EDGE
    return Brush.horizontalGradient(
        0f to sung,
        edge.coerceIn(0f, 1f) to sung,
        (edge + LYRIC_EDGE).coerceIn(0f, 1f) to rest,
        1f to rest,
    )
}

@Composable
private fun LyricsSkeleton() {
    val color = LocalContentColor.current.copy(alpha = 0.14f)
    Skeleton(stringResource(R.string.loading), Modifier.fillMaxWidth().padding(24.dp)) {
        Column(Modifier.fillMaxWidth()) {
            for (width in listOf(0.72f, 0.5f, 0.84f, 0.6f, 0.42f, 0.68f, 0.54f, 0.76f)) {
                TextBone(MaterialTheme.typography.headlineSmallEmphasized, Modifier.padding(vertical = 8.dp).fillMaxWidth(width), color)
            }
        }
    }
}

@Composable
private fun LyricsClock(model: MuzikViewModel, open: Boolean, onToggle: () -> Unit) {
    val lyrics by model.lyrics.collectAsStateWithLifecycle()
    if ((lyrics as? Loadable.Ready)?.value?.synced != true) return
    val offset by model.lyricsOffset.collectAsStateWithLifecycle()
    val content = LocalContentColor.current
    val haptics = LocalHapticFeedback.current
    val background by animateColorAsState(
        content.copy(alpha = if (open) 0.12f else 0f),
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "timing background",
    )
    WithTooltip("Lyric timing") {
        IconButton(
            {
                haptics.performHapticFeedback(if (open) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onToggle()
            },
            Modifier.semantics { stateDescription = if (open) "Open" else formatOffset(offset) },
            colors = IconButtonDefaults.iconButtonColors(containerColor = background),
        ) {
            Icon(
                painterResource(R.drawable.ic_timer),
                "Lyric timing",
                Modifier.size(20.dp),
                tint = content.copy(alpha = if (open || offset != 0L) 0.9f else 0.55f),
            )
        }
    }
}

@Composable
private fun LyricsTiming(offset: Long, model: MuzikViewModel) {
    val quiet = LocalContentColor.current.copy(alpha = 0.72f)
    val haptics = LocalHapticFeedback.current
    val shift = { deltaMs: Long ->
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        model.shiftLyrics(deltaMs)
    }
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier.clip(CircleShape).background(LocalContentColor.current.copy(alpha = 0.06f))
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WithTooltip("Show lines earlier") {
                IconButton({ shift(-500) }) {
                    Icon(painterResource(R.drawable.ic_remove), "Show lines earlier", Modifier.size(18.dp), tint = quiet)
                }
            }
            Text(
                offsetLabel(offset),
                style = MaterialTheme.typography.labelLarge,
                color = quiet,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 48.dp).semantics { stateDescription = formatOffset(offset) },
            )
            WithTooltip("Show lines later") {
                IconButton({ shift(500) }) {
                    Icon(painterResource(R.drawable.ic_add), "Show lines later", Modifier.size(18.dp), tint = quiet)
                }
            }
            if (offset != 0L) TextButton({
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                model.resetLyricsOffset()
            }) { Text("Reset", style = MaterialTheme.typography.labelLarge, color = quiet) }
        }
    }
}

private fun Modifier.fadeEdges(top: Dp = 32.dp, bottom: Dp = top) = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val start = (top.toPx() / size.height).coerceIn(0f, 0.5f)
        val end = (bottom.toPx() / size.height).coerceIn(0f, 0.5f)
        drawRect(
            Brush.verticalGradient(0f to Color.Transparent, start to Color.Black, 1f - end to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }

private fun Modifier.fadeSides(width: Dp) = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val edge = (width.toPx() / size.width).coerceIn(0f, 0.5f)
        drawRect(
            Brush.horizontalGradient(0f to Color.Transparent, edge to Color.Black, 1f - edge to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }

@Composable
private fun MarqueeText(text: String, style: TextStyle, color: Color = Color.Unspecified) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val overflows = remember(text, style, constraints.maxWidth) {
            measurer.measure(text, style, maxLines = 1, softWrap = false).size.width > constraints.maxWidth
        }
        Text(
            text,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = if (overflows) {
                Modifier.fadeSides(16.dp).basicMarquee(Int.MAX_VALUE, initialDelayMillis = 2000, spacing = MarqueeSpacing(48.dp))
            } else {
                Modifier
            },
        )
    }
}

fun offsetLabel(offsetMs: Long): String = if (offsetMs == 0L) "0.0 s" else "%+.1f s".format(java.util.Locale.US, offsetMs / 1000.0)

@Composable
private fun LyricsCredit() {
    Text(
        "Lyrics from LRCLIB",
        style = MaterialTheme.typography.labelMedium,
        color = LocalContentColor.current.copy(alpha = 0.6f),
        modifier = Modifier.padding(vertical = 24.dp),
    )
}

@Composable
private fun QueueView(model: MuzikViewModel, state: PlayerState) {
    var dragged by remember(state.queue) { mutableStateOf<Int?>(null) }
    var offset by remember(state.queue) { mutableFloatStateOf(0f) }
    var target by remember(state.queue) { mutableIntStateOf(0) }
    var rowHeight by remember { mutableIntStateOf(0) }
    var history by rememberSaveable { mutableStateOf(false) }
    val current = state.index
    val enabled by model.playback.autoplay.collectAsStateWithLifecycle()
    val online by model.online.collectAsStateWithLifecycle()
    val suggestions by model.playback.suggestions.collectAsStateWithLifecycle()
    val upNext = state.queue.drop(current + 1)
    val first = current + 1
    val haptics = LocalHapticFeedback.current
    LazyColumn(Modifier.fillMaxSize().fadeEdges(), contentPadding = PaddingValues(vertical = 16.dp)) {
        if (current > 0) {
            item(key = "history") { HistoryRow(current, history) { history = !history } }
            if (history) {
                itemsIndexed(state.queue.take(current), key = { index, track -> "$index-${track.id}" }) { index, track ->
                    QueueRow(model, track, index, played = true)
                }
            }
        }
        item(key = "label-next") {
            QueueLabel(listOfNotNull("Up next", count(upNext.size, "song").takeIf { upNext.isNotEmpty() }, lengthLabel(upNext)).joinToString(" · ")) {
                if (upNext.isNotEmpty()) TextButton({
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    model.clearUpNext()
                }) { Text("Clear", color = MaterialTheme.colorScheme.primary) }
            }
        }
        if (upNext.isEmpty()) {
            item(key = "empty") {
                Text(
                    "Add songs with the menu on each song, or swipe a song to the right.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalContentColor.current.copy(alpha = 0.75f),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        }
        itemsIndexed(upNext, key = { local, track -> "${first + local}-${track.id}" }) { local, track ->
            val index = first + local
            val moving = dragged == index
            val shift = animateFloatAsState(
                dragged?.let { queueShift(local, it - first, target) * rowHeight } ?: 0f,
                MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "queue shift",
            )
            QueueRow(
                model, track, index, played = false, moving = moving,
                modifier = Modifier
                    .pointerInput(index, state.queue) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                rowHeight = size.height
                                target = local
                                offset = 0f
                                dragged = index
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                offset += amount.y
                                val next = queueTarget(local, offset, size.height, upNext.size)
                                if (next != target) {
                                    target = next
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                }
                            },
                            onDragEnd = {
                                haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                val moved = upNext.toMutableList().apply { add(target, removeAt(local)) }
                                if (moved == upNext || model.moveInQueue(index, first + target) == null) {
                                    dragged = null
                                    offset = 0f
                                }
                            },
                            onDragCancel = {
                                dragged = null
                                offset = 0f
                            },
                        )
                    }
                    .zIndex(if (moving) 1f else 0f)
                    .graphicsLayer {
                        translationY = if (moving) offset else shift.value
                    }
                    .semantics {
                        customActions = listOfNotNull(
                            if (local > 0) CustomAccessibilityAction("Move up") {
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                model.moveInQueue(index, index - 1)
                                true
                            } else null,
                            if (local < upNext.lastIndex) CustomAccessibilityAction("Move down") {
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                model.moveInQueue(index, index + 1)
                                true
                            } else null,
                            CustomAccessibilityAction("Remove from queue") {
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                model.removeFromQueue(index)
                                true
                            },
                        )
                    },
            )
        }
        item(key = "autoplay") {
            ListItem(
                headlineContent = { Text("Autoplay") },
                supportingContent = {
                    Text(when {
                        !enabled -> "Stop after the last song"
                        !online -> "Waits for a connection"
                        suggestions?.isEmpty() == true -> "No more similar songs"
                        else -> "Songs like ${state.queue.lastOrNull()?.title.orEmpty()}"
                    }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                trailingContent = {
                    Switch(enabled, { checked ->
                        haptics.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                        model.playback.setAutoplay(checked)
                    }, Modifier.semantics { contentDescription = "Autoplay" })
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        if (enabled && online) {
            itemsIndexed(suggestions.orEmpty(), key = { _, song -> "radio-${song.id}" }) { _, song ->
                ListItem(
                    headlineContent = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle) },
                    supportingContent = { Text(song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingContent = { Artwork(song.thumbnail, 48.dp) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.padding(horizontal = 8.dp).clickable(role = Role.Button, onClickLabel = "Play next") {
                        model.playNext(song, PlaySource.RADIO)
                        model.next()
                    },
                )
            }
        }
    }
}

@Composable
private fun QueueLabel(text: String, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 24.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f).semantics { heading() })
        action()
    }
}

@Composable
private fun HistoryRow(songs: Int, open: Boolean, onToggle: () -> Unit) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val haptics = LocalHapticFeedback.current
    ListItem(
        headlineContent = { Text("History · ${count(songs, "song")}", style = MaterialTheme.typography.labelLarge) },
        leadingContent = { Icon(painterResource(R.drawable.ic_history), null) },
        trailingContent = { Text(if (open) "Hide" else "Show", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent, headlineColor = content, leadingIconColor = content),
        modifier = Modifier.padding(horizontal = 8.dp).clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClickLabel = if (open) "Hide played songs" else "Show played songs") {
                haptics.performHapticFeedback(if (open) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onToggle()
            }
            .semantics { stateDescription = if (open) "Expanded" else "Collapsed" },
    )
}

@Composable
private fun QueueRow(
    model: MuzikViewModel,
    track: Track,
    index: Int,
    played: Boolean,
    modifier: Modifier = Modifier,
    moving: Boolean = false,
) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer.let { if (played) it.copy(alpha = 0.5f) else it }
    val lift = animateFloatAsState(if (moving) 1f else 0f, spring(0.85f, 600f), label = "cover lift")
    val row: @Composable (Boolean) -> Unit = { lifted ->
        ListItem(
            headlineContent = {
                Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle)
            },
            supportingContent = { Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingContent = {
                Artwork(
                    track.thumbnail,
                    48.dp,
                    Modifier.alpha(if (played) 0.5f else 1f).graphicsLayer {
                        scaleX = 1f + 0.06f * lift.value
                        scaleY = scaleX
                        shape = artworkShape(48.dp)
                        shadowElevation = 8.dp.toPx() * lift.value.coerceAtLeast(0f)
                    },
                )
            },
            trailingContent = { if (!played) Icon(painterResource(R.drawable.ic_drag_handle), null, Modifier.padding(12.dp)) },
            colors = ListItemDefaults.colors(
                containerColor = when {
                    lifted -> MaterialTheme.colorScheme.surfaceContainerHighest
                    else -> Color.Transparent
                },
                headlineColor = content,
                supportingColor = content.copy(alpha = content.alpha * 0.8f),
                trailingIconColor = content,
            ),
            modifier = Modifier.clickable(role = Role.Button, onClickLabel = "Play") { model.select(index) },
        )
    }
    val swipe = rememberSwipeToDismissBoxState()
    val haptics = LocalHapticFeedback.current
    SwipeToDismissBox(
        swipe,
        backgroundContent = {
            if (swipe.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 24.dp), contentAlignment = Alignment.CenterEnd) {
                    Icon(painterResource(R.drawable.ic_delete), null, tint = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        },
        modifier = modifier.padding(horizontal = 8.dp).then(if (swipe.dismissDirection != SwipeToDismissBoxValue.Settled) Modifier.clip(RoundedCornerShape(16.dp)) else Modifier)
            .thresholdHaptics { swipe.targetValue != SwipeToDismissBoxValue.Settled },
        enableDismissFromStartToEnd = false,
        onDismiss = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            model.removeFromQueue(index)
        },
    ) { row(swipe.dismissDirection != SwipeToDismissBoxValue.Settled) }
}

private const val MINI_SWIPE_COMMIT = 0.3f

private fun skipWith(haptics: HapticFeedback, skip: () -> Unit) {
    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    skip()
}

fun queueShift(row: Int, from: Int, to: Int): Float = when (row) {
    in (from + 1)..to -> -1f
    in to until from -> 1f
    else -> 0f
}

fun queueTarget(from: Int, offset: Float, itemSize: Int, count: Int): Int =
    (from + (offset / itemSize.coerceAtLeast(1)).roundToInt()).coerceIn(0, count - 1)
