package app.muzik.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigationevent.NavigationEvent
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest

private const val SETTLE_MILLIS = 450
private const val HOLD_ALPHA = 0.999f
private const val CARD_SCALE = 0.87f
private const val LEAVE_SCALE = 0.95f
private const val PEEK_SHIFT = 0.2f
private const val SCRIM_ALPHA = 0.32f
private val CARD_CORNER = 16.dp
private val CARD_MARGIN = 8.dp
internal val PullEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private val SettleEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

val BackCardTransform: ContentTransform =
    EnterTransition.None togetherWith fadeOut(tween(SETTLE_MILLIS, easing = LinearEasing), targetAlpha = HOLD_ALPHA)

@Stable
class BackCard {
    internal val progress = Animatable(0f)
    internal var released by mutableFloatStateOf(-1f)
    internal var dragging by mutableStateOf(false)
    internal var edge by mutableIntStateOf(NavigationEvent.EDGE_NONE)
    internal var startY by mutableFloatStateOf(0f)
    internal var touchY by mutableFloatStateOf(0f)

    internal val pull: Float
        get() = PullEasing.transform(if (released < 0f) progress.value else released)

    internal val settle: Float
        get() = when {
            released < 0f -> 0f
            released >= 1f -> 1f
            else -> SettleEasing.transform(((progress.value - released) / (1f - released)).coerceIn(0f, 1f))
        }
}

@Composable
fun rememberBackCard(depth: () -> Int): BackCard {
    val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    val card = remember { BackCard() }
    val currentDepth by rememberUpdatedState(depth)
    LaunchedEffect(dispatcher, card) {
        var start = 0
        dispatcher.transitionState.collectLatest { state ->
            if (state is NavigationEventTransitionState.InProgress) {
                val event = state.latestEvent
                if (!card.dragging) {
                    start = currentDepth()
                    card.released = -1f
                    card.dragging = true
                    card.edge = event.swipeEdge
                    card.startY = event.touchY
                }
                card.touchY = event.touchY
                card.progress.snapTo(event.progress)
            } else if (card.dragging) {
                card.dragging = false
                val from = card.progress.value
                if (currentDepth() < start) {
                    card.released = from
                    card.progress.animateTo(1f, tween(((1f - from) * SETTLE_MILLIS).roundToInt(), easing = LinearEasing))
                } else {
                    card.progress.animateTo(0f, tween((from * SETTLE_MILLIS).roundToInt(), easing = LinearEasing))
                }
            }
        }
    }
    return card
}

@Composable
fun BackCardPage(card: BackCard, content: @Composable () -> Unit) {
    val transition = LocalNavAnimatedContentScope.current.transition
    val moving = transition.currentState != transition.targetState
    var armed by remember { mutableStateOf(false) }
    if (moving && card.dragging && !armed) SideEffect { armed = true }
    LaunchedEffect(moving) { if (!moving) armed = false }
    val leaving = transition.targetState == EnterExitState.PostExit
    val shift = if (LocalLayoutDirection.current == LayoutDirection.Rtl) PEEK_SHIFT else -PEEK_SHIFT
    val background = MaterialTheme.colorScheme.background
    val scrim = MaterialTheme.colorScheme.scrim
    Box(
        Modifier.fillMaxSize().drawWithContent {
            drawContent()
            if (armed && !leaving) drawRect(scrim, alpha = SCRIM_ALPHA * card.pull * (1f - card.settle))
        },
    ) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    if (!armed) return@graphicsLayer
                    val pull = card.pull
                    val settle = card.settle
                    val amount = if (leaving) pull else pull * (1f - settle)
                    val scale = lerp(1f, CARD_SCALE, amount) * (if (leaving) lerp(1f, LEAVE_SCALE, settle) else 1f)
                    scaleX = scale
                    scaleY = scale
                    alpha = if (leaving) 1f - settle else 1f
                    if (leaving) {
                        val side = when (card.edge) {
                            NavigationEvent.EDGE_LEFT -> 1f
                            NavigationEvent.EDGE_RIGHT -> -1f
                            else -> 0f
                        }
                        val reachX = (size.width / 20f - CARD_MARGIN.toPx()).coerceAtLeast(0f)
                        val reachY = (size.height / 20f - CARD_MARGIN.toPx()).coerceAtLeast(0f)
                        val drift = ((card.touchY - card.startY) / (size.height / 2f)).coerceIn(-1f, 1f)
                        translationX = side * reachX * pull
                        translationY = drift * reachY * pull
                    } else {
                        translationX = shift * size.width * amount
                    }
                    shape = RoundedCornerShape(CARD_CORNER.toPx() * amount)
                    clip = true
                }
                .drawBehind { if (armed) drawRect(background) },
        ) { content() }
    }
}
