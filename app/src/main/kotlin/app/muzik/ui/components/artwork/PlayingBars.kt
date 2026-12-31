package app.muzik.ui.components.artwork

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.muzik.ui.components.motion.ANIMATION_FRAME_MS
import app.muzik.ui.components.motion.awaitMotion
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
internal fun playingColor(playing: Boolean): State<Color> {
    val scheme = MaterialTheme.colorScheme
    return animateColorAsState(if (playing) scheme.primary else scheme.onSurface, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "playing color")
}

internal fun Modifier.playingState(playing: Boolean, paused: Boolean) =
    semantics { if (playing) stateDescription = if (paused) "Paused" else "Playing" }

@Composable
internal fun PlayingBars(playing: Boolean, paused: Boolean, modifier: Modifier, onCover: Boolean = true, barWidth: Dp = 4.dp) {
    val motion = MaterialTheme.motionScheme
    val shown by animateFloatAsState(if (playing) 1f else 0f, motion.defaultEffectsSpec(), label = "bars fade")
    val level by animateFloatAsState(if (playing && !paused) 1f else 0f, motion.defaultSpatialSpec(), label = "bars level")
    val time = remember { mutableLongStateOf(0L) }
    val moving = playing && !paused
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        var start = withInfiniteAnimationFrameMillis { it } - time.longValue
        while (true) {
            if (awaitMotion()) start = withInfiniteAnimationFrameMillis { it } - time.longValue
            withInfiniteAnimationFrameMillis { time.longValue = it - start }
            delay(ANIMATION_FRAME_MS)
        }
    }
    if (shown <= 0f) return
    val scrim = MaterialTheme.colorScheme.scrim
    val color = if (onCover) Color.White else MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        if (onCover) drawRect(scrim.copy(alpha = 0.45f * shown))
        val bar = barWidth.toPx()
        val gap = bar * 0.75f
        val max = bar * 5
        BARS.forEachIndexed { index, (speed, phase) ->
            val wave = (sin(time.longValue * speed + phase) + 1f) / 2f
            val height = (bar + (max - bar) * wave * level).coerceAtLeast(bar)
            val x = center.x + (index - 1) * (bar + gap) - bar / 2
            drawRoundRect(color.copy(alpha = shown), Offset(x, center.y - height / 2), Size(bar, height), CornerRadius(bar / 2))
        }
    }
}

private val BARS = listOf(0.011f to 0f, 0.017f to 1.3f, 0.013f to 2.4f)
