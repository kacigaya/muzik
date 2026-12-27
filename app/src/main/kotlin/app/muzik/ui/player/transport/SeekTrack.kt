@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player.transport

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.PlayerState
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun positionOf(model: MuzikViewModel, state: PlayerState): Long {
    val tick by model.position.collectAsStateWithLifecycle()
    return if (tick.trackId.isNotEmpty() && tick.trackId == state.current?.id) tick.ms else state.positionMs
}

internal fun DrawScope.drawSongLine(
    start: Float,
    end: Float,
    center: Float,
    fraction: Float,
    stroke: Float,
    gap: Float,
    wave: Float,
    phase: Float,
    dot: Float,
    color: Color,
    trackColor: Color,
    sweep: Float,
    sweepAlpha: Float,
) {
    val x = start + (end - start) * fraction.coerceIn(0f, 1f)
    if (end > x + gap) drawLine(trackColor, Offset(x + gap, center), Offset(end, center), stroke, StrokeCap.Round)
    val band = 56.dp.toPx()
    val room = end - x - gap - band
    if (sweepAlpha > 0f && room > 0f) {
        val left = x + gap + sweep * room
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color.Transparent, color, Color.Transparent), left, left + band),
            Offset(left, center - stroke / 2),
            Size(band, stroke),
            CornerRadius(stroke / 2),
            alpha = 0.9f * sweepAlpha,
        )
    }
    if (dot > 0f) drawCircle(color, dot, Offset(end, center))
    if (x <= start) {
        drawCircle(color, stroke / 2, Offset(start, center))
        return
    }
    val wavelength = 36.dp.toPx()
    val path = Path()
    var px = start
    while (true) {
        val taper = minOf(1f, (px - start) / (wavelength / 2), (x - px) / (wavelength / 2))
        val py = center + wave * taper * sin(((px - start) / wavelength - phase) * 2f * PI.toFloat())
        if (px == start) path.moveTo(px, py) else path.lineTo(px, py)
        if (px >= x) break
        px = minOf(px + 2f, x)
    }
    drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal class HeardPosition {
    var id = ""
    var position = 0L
    var fraction = 0f
}
