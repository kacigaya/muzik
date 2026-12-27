package app.muzik.ui.components.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

class Recede {
    var modals by mutableIntStateOf(0)
    var page: LayoutCoordinates? = null
}

val LocalRecede = staticCompositionLocalOf { Recede() }

@Composable
fun RecedePage() {
    val recede = LocalRecede.current
    DisposableEffect(recede) {
        recede.modals++
        onDispose { recede.modals-- }
    }
}

private const val RECEDE_SCALE = 0.03f
internal val RECEDE_CORNER = 28.dp

internal fun GraphicsLayerScope.stepBack(amount: Float) {
    scaleX = 1f - RECEDE_SCALE * amount
    scaleY = scaleX
}

internal fun barElevation(dock: Float): Dp = lerp(6.dp, 3.dp, dock.coerceIn(0f, 1f))
