@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.collection

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.motion.rememberMotion

internal val SHEET_CORNER = 28.dp
private val SHEET_SHADOW = 16.dp
private const val HERO_SHARE = 0.36f
private const val HERO_DIM = 0.24f
private const val HERO_SPEED = 0.5f

internal class SheetEdge {
    var top by mutableFloatStateOf(Float.MAX_VALUE)
    var bar by mutableFloatStateOf(0f)
}

@Composable
internal fun heroHeight(): Dp =
    (with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } * HERO_SHARE).coerceAtLeast(200.dp)

private fun LazyGridState.scrolled(limit: Float) =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat().coerceAtMost(limit) else limit

@Composable
internal fun HeroBackdrop(grid: LazyGridState, height: Dp, picture: @Composable () -> Unit) {
    val surface = MaterialTheme.colorScheme.surface
    val motion = rememberMotion()
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        Modifier.fillMaxWidth().height(height + SHEET_CORNER)
            .graphicsLayer { translationY = -grid.scrolled((height + SHEET_CORNER).toPx()) * if (motion()) HERO_SPEED else 1f }
            .drawWithContent {
                drawContent()
                val limit = height.toPx()
                drawRect(Color.Black.copy(alpha = HERO_DIM * grid.scrolled(limit) / limit))
                val scrim = (statusBar + 24.dp).toPx()
                drawRect(Brush.verticalGradient(listOf(surface.copy(alpha = 0.6f), surface.copy(alpha = 0f)), endY = scrim), size = Size(size.width, scrim))
            },
    ) { picture() }
    Box(
        Modifier.fillMaxSize().drawBehind {
            val corner = SHEET_CORNER.toPx()
            val top = height.toPx() - grid.scrolled(height.toPx() + corner)
            val reach = SHEET_SHADOW.toPx()
            val shadow = Color.Black.copy(alpha = 0.16f)
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, shadow), startY = top - reach, endY = top), Offset(0f, top - reach), Size(size.width, reach))
            drawRect(shadow, Offset(0f, top), Size(size.width, corner))
            val sheet = Size(size.width, size.height - top + corner)
            drawRoundRect(lerp(surface, Color.White, 0.08f), Offset(0f, top), sheet, CornerRadius(corner))
            drawRoundRect(surface, Offset(0f, top + 1.dp.toPx()), sheet, CornerRadius(corner))
        },
    )
}

@Composable
internal fun HeroButton(icon: Int, label: String, covered: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val container by animateColorAsState(
        if (covered) Color.Transparent else MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "hero button",
    )
    WithTooltip(label, below = true) {
        FilledTonalIconButton(
            onClick,
            enabled = enabled,
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = container, disabledContainerColor = container),
        ) {
            Icon(painterResource(icon), label)
        }
    }
}
