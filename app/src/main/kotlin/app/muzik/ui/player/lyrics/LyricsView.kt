@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player.lyrics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import app.muzik.R
import app.muzik.data.remote.currentLine
import app.muzik.data.remote.romanize
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.PlayerState
import app.muzik.ui.components.layout.Message
import app.muzik.ui.components.layout.fadeEdges
import app.muzik.ui.player.transport.positionOf
import kotlin.math.abs

@Composable
internal fun LyricsView(model: MuzikViewModel, state: PlayerState, timing: Boolean) {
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
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            for (width in listOf(0.72f, 0.5f, 0.84f, 0.6f, 0.42f, 0.68f)) Bone(Modifier.fillMaxWidth(width).height(20.dp), color = color)
        }
    }
}

@Composable
private fun LyricsCredit() {
    Text(
        "Lyrics from LRCLIB",
        style = MaterialTheme.typography.labelMedium,
        color = LocalContentColor.current.copy(alpha = 0.6f),
        modifier = Modifier.padding(vertical = 24.dp),
    )
}
