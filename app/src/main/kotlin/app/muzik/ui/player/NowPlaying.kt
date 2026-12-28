@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.muzik.R
import app.muzik.data.model.DownloadState
import app.muzik.data.model.Track
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.PlayerState
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.dialogs.SongSheet
import app.muzik.ui.components.dialogs.TrackSheetHeader
import app.muzik.ui.components.dialogs.sheetAction
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.layout.fadeSides
import app.muzik.ui.components.layout.formatTime
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.components.tracks.radioAction
import app.muzik.ui.player.transport.HeardPosition
import app.muzik.ui.player.transport.PlayPause
import app.muzik.ui.player.transport.SkipButton
import app.muzik.ui.player.transport.SleepSheet
import app.muzik.ui.player.transport.SleepStatus
import app.muzik.ui.player.transport.drawSongLine
import app.muzik.ui.player.transport.popScale
import app.muzik.ui.player.transport.positionOf
import app.muzik.ui.player.transport.pressState
import app.muzik.ui.player.transport.pressWidth
import app.muzik.ui.player.transport.skipDirection
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private class BleedShape(private val card: Float, private val full: Float) : Shape {
    fun grown(size: Size): Float = if (full > card) ((size.width - card) / (full - card)).coerceIn(0f, 1f) else 0f

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        RoundedCornerShape(minOf(size.minDimension / 4, with(density) { 32.dp.toPx() }) * (1f - grown(size))).createOutline(size, layoutDirection, density)
}

private val TILT_REACH = 11.dp

private const val TILT_ZOOM = 0.07f

private const val TILT_DEGREES = 9f

internal fun GraphicsLayerScope.leanCover(morph: SheetMorph, bleed: Float, amount: Float = 1f) {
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

internal object PlayerArtworkShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        RoundedCornerShape(minOf(size.minDimension / 4, with(density) { 32.dp.toPx() })).createOutline(size, layoutDirection, density)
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
internal fun Playing(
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
                Modifier.layout { measurable, constraints ->
                    val bleed = 16.dp.roundToPx()
                    val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + bleed))
                    layout(placeable.width - bleed, placeable.height) { placeable.placeRelative(-bleed, 0) }
                }.fadeSides(16.dp).basicMarquee(initialDelayMillis = 2000, spacing = MarqueeSpacing(48.dp)).padding(start = 16.dp)
            } else {
                Modifier
            },
        )
    }
}
