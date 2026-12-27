@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import app.muzik.R
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.PlayerState
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.player.transport.PlayGlyph
import app.muzik.ui.player.transport.PlaybackFix
import app.muzik.ui.player.transport.drawSongLine
import app.muzik.ui.player.transport.positionOf
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

private const val MORPH_TEXT_STEPS = 32

fun coverFade(progress: Float): Float = (progress / 0.5f).coerceIn(0f, 1f)

internal class SheetMorph(val progress: () -> Float, val lineHeight: State<Dp>, val lineAlpha: State<Float>, val loading: State<Float>, private val dock: State<Float>, private val tilt: State<Offset>, private val leaning: State<Float>) {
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

internal val MORPH_PLAYING_KEYS = listOf("seek", "prev", "next", "title")

internal fun Modifier.morphSlot(morph: SheetMorph, key: String, mini: Boolean, active: Boolean = true, scale: () -> Float = { 1f }, bleed: (Size) -> Float = { 0f }) =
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

@Composable
internal fun SeekMorphLine(model: MuzikViewModel, morph: SheetMorph, state: PlayerState, miniContent: Color) {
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
internal fun CoverMorph(morph: SheetMorph, state: PlayerState) {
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

internal fun DrawScope.fadeLowerEdge(amount: Float) {
    if (amount > 0f) drawRect(Brush.verticalGradient(0.45f to Color.Black, 1f to Color.Black.copy(alpha = 1f - amount)), blendMode = BlendMode.DstIn)
}

@Composable
internal fun SheetMorphOverlay(morph: SheetMorph, state: PlayerState, fix: PlaybackFix?, miniContent: Color) {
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
