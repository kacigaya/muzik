@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.components.layout

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import kotlin.math.roundToInt

fun queueShift(row: Int, from: Int, to: Int): Float = when (row) {
    in (from + 1)..to -> -1f
    in to until from -> 1f
    else -> 0f
}

fun queueTarget(from: Int, offset: Float, itemSize: Int, count: Int): Int =
    (from + (offset / itemSize.coerceAtLeast(1)).roundToInt()).coerceIn(0, count - 1)
