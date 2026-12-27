package app.muzik.ui.components.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first

internal const val ANIMATION_FRAME_MS = 25L

@Composable
internal fun rememberMotion(): () -> Boolean {
    val context = rememberCoroutineScope().coroutineContext
    return remember(context) { { (context[MotionDurationScale]?.scaleFactor ?: 1f) > 0f } }
}

internal suspend fun awaitMotion(): Boolean {
    val scale = currentCoroutineContext()[MotionDurationScale] ?: return false
    if (scale.scaleFactor > 0f) return false
    snapshotFlow { scale.scaleFactor }.first { it > 0f }
    return true
}

private val PAN_REACH = 5.dp
private const val PAN_SCALE = 1.08f

fun Modifier.pan(amount: () -> Float): Modifier = graphicsLayer {
    translationX = amount() * PAN_REACH.toPx()
    scaleX = PAN_SCALE
    scaleY = PAN_SCALE
}
