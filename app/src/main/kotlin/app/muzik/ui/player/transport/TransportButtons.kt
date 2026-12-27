@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player.transport

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrain
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import app.muzik.R
import app.muzik.data.model.PlaySource
import app.muzik.playback.session.PlaybackFailure
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.PlayerState
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.nextRepeatMode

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
internal fun PlayPause(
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

internal class PlaybackFix(@param:DrawableRes val icon: Int, val label: String, val haptic: HapticFeedbackType, val action: () -> Unit)

@Composable
internal fun playbackFix(state: PlayerState, model: MuzikViewModel): PlaybackFix? {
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
internal fun PlayGlyph(playing: Boolean, fix: PlaybackFix?, modifier: Modifier) {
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
internal fun popScale(key: Any?): State<Float> {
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
internal fun SkipButton(next: Boolean, enabled: Boolean, onClick: () -> Unit, colors: IconButtonColors, interaction: MutableInteractionSource, press: State<Float>, modifier: Modifier) {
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

internal fun Modifier.pressWidth(height: Dp, width: () -> Float) = layout { measurable, constraints ->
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
internal fun pressState(interaction: MutableInteractionSource): State<Float> {
    val pressed by interaction.collectIsPressedAsState()
    return animateFloatAsState(if (pressed) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "press")
}

@Composable
internal fun RepeatButton(mode: Int, onClick: () -> Unit) {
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

@Composable
internal fun ShuffleButton(on: Boolean, onClick: () -> Unit) {
    val pop by popScale(on)
    val haptics = LocalHapticFeedback.current
    ToggleIcon(on, "Shuffle", {
        haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
        onClick()
    }) {
        Icon(painterResource(R.drawable.ic_shuffle), "Shuffle", Modifier.graphicsLayer { scaleX = pop; scaleY = pop })
    }
}

internal fun skipWith(haptics: HapticFeedback, skip: () -> Unit) {
    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    skip()
}
