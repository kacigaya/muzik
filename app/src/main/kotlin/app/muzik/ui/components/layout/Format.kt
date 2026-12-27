package app.muzik.ui.components.layout

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.muzik.data.model.Track

fun formatTime(millis: Long): String {
    val seconds = (millis / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
internal fun trackNumberWidth() = 24.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)

fun lengthLabel(tracks: List<Track>): String? {
    val minutes = (tracks.sumOf { it.durationSeconds } + 30) / 60
    return when {
        minutes <= 0 -> null
        minutes < 60 -> "$minutes min"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }
}
