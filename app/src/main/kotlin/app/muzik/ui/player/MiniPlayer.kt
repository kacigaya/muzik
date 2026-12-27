@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import app.muzik.R
import app.muzik.data.model.Track
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.PlayerState
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.motion.thresholdHaptics
import app.muzik.ui.player.transport.HeardPosition
import app.muzik.ui.player.transport.PlayPause
import app.muzik.ui.player.transport.drawSongLine
import app.muzik.ui.player.transport.neighborIndex
import app.muzik.ui.player.transport.positionOf
import app.muzik.ui.player.transport.skipDirection
import app.muzik.ui.player.transport.skipWith
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

val MINI_PLAYER_HEIGHT = 64.dp
val DOCKED_MINI_WIDTH = 216.dp
private val MINI_SWIPE_FADE = 24.dp
private val MINI_SWIPE_REACH = 120.dp

internal data class MiniPage(val index: Int, val track: Track, val step: Int = 0)

@Composable
internal fun MiniPlayer(state: PlayerState, model: MuzikViewModel, morph: SheetMorph, content: Color, onOpen: () -> Unit, modifier: Modifier) {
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
internal fun miniFitsTwoLines(): Boolean {
    val type = MaterialTheme.typography
    return with(LocalDensity.current) { type.titleSmallEmphasized.lineHeight.toDp() + type.bodyMedium.lineHeight.toDp() <= MINI_PLAYER_HEIGHT }
}

private const val MINI_SWIPE_COMMIT = 0.3f
