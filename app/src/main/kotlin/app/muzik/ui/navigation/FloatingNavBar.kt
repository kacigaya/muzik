@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import androidx.navigation3.runtime.NavKey
import app.muzik.R
import app.muzik.ui.HomeKey
import app.muzik.ui.LibraryKey
import app.muzik.ui.SearchKey
import app.muzik.ui.components.artwork.place
import app.muzik.ui.components.motion.barElevation
import app.muzik.ui.player.DOCKED_MINI_WIDTH

internal val TABS = listOf(
    Triple(HomeKey, "Home", R.drawable.ic_home),
    Triple(SearchKey, "Search", R.drawable.ic_search),
    Triple(LibraryKey, "Library", R.drawable.ic_library_music),
)

private const val DOCK_SLOP_PX = 6f
internal val DOCK_GAP = 8.dp

internal fun Density.dockedEdge(width: Int, navWidth: Int): Float =
    ((width - navWidth - (DOCK_GAP + DOCKED_MINI_WIDTH).toPx()) / 2f).coerceAtLeast(8.dp.toPx())

fun dockAfterScroll(docked: Boolean, consumed: Float, available: Float): Boolean = when {
    consumed < -DOCK_SLOP_PX -> true
    consumed > DOCK_SLOP_PX || available > DOCK_SLOP_PX -> false
    else -> docked
}

@Composable
internal fun BarFade(height: () -> Dp, docked: () -> Float, modifier: Modifier) {
    val surface = MaterialTheme.colorScheme.surface
    Box(
        modifier.fillMaxWidth()
            .layout { measurable, constraints ->
                val side = height().roundToPx()
                val placeable = measurable.measure(constraints.copy(minHeight = side, maxHeight = side))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .drawBehind {
                val amount = docked()
                drawRect(
                    Brush.verticalGradient(
                        0f to surface.copy(alpha = 0f),
                        lerp(0.6f, 0.45f, amount) to surface.copy(alpha = lerp(0.45f, 0.8f, amount)),
                        lerp(1f, 0.8f, amount) to surface.copy(alpha = lerp(0.75f, 1f, amount)),
                    ),
                )
            },
    )
}

@Composable
internal fun FloatingNavBar(selected: NavKey?, compact: Boolean, dock: State<Float>, onSelect: (NavKey) -> Unit, modifier: Modifier) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier
            .graphicsLayer {
                shape = CircleShape
                shadowElevation = barElevation(dock.value).toPx()
            }
            .then(if (dark) Modifier.border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape) else Modifier),
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = if (dark) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        expandedShadowElevation = 0.dp,
        collapsedShadowElevation = 0.dp,
    ) {
        val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
        val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val scheme = MaterialTheme.colorScheme
        for ((key, label, icon) in TABS) {
            val on = selected == key
            AnimatedVisibility(
                on || !compact,
                enter = fadeIn(effects) + expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                exit = fadeOut(effects) + shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
            ) {
                val padding by animateDpAsState(if (on && !compact) 20.dp else 12.dp, spatial, label = "tab padding")
                val container by animateColorAsState(if (on) scheme.primaryContainer else Color.Transparent, MaterialTheme.motionScheme.fastEffectsSpec(), label = "tab container")
                val content by animateColorAsState(if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant, MaterialTheme.motionScheme.fastEffectsSpec(), label = "tab content")
                Row(
                    Modifier.height(48.dp).clip(CircleShape).background(container)
                        .selectable(on, role = Role.Tab) { onSelect(key) }
                        .semantics { contentDescription = if (on && compact) "$label. Show all tabs" else label }
                        .padding(horizontal = padding)
                        .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(icon), null, Modifier.size(24.dp), tint = content)
                    AnimatedVisibility(
                        on && !compact,
                        enter = fadeIn(effects) + expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                        exit = fadeOut(effects) + shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            fontWeight = FontWeight.Bold,
                            color = content,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 8.dp).clearAndSetSemantics {},
                        )
                    }
                }
            }
        }
    }
}
