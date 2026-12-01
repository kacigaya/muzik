package app.muzik.data

import android.graphics.Bitmap
import kotlin.math.roundToInt

internal fun isDarkBand(pixels: IntArray): Boolean =
    pixels.isEmpty() || pixels.count { (it shr 16 and 0xFF) + (it shr 8 and 0xFF) + (it and 0xFF) < 72 } >= pixels.size * 0.95

internal fun cropLetterbox(input: Bitmap, crop: ArtworkCrop): Bitmap {
    if (crop == ArtworkCrop()) return input
    val left = (crop.left * input.width).roundToInt()
    val top = (crop.top * input.height).roundToInt()
    val width = ((crop.right - crop.left) * input.width).roundToInt().coerceIn(1, input.width - left)
    val height = ((crop.bottom - crop.top) * input.height).roundToInt().coerceIn(1, input.height - top)
    val bars = IntArray(input.width * top)
    input.getPixels(bars, 0, input.width, 0, 0, input.width, top)
    val below = IntArray(input.width * (input.height - top - height))
    input.getPixels(below, 0, input.width, 0, top + height, input.width, input.height - top - height)
    if (!isDarkBand(bars) || !isDarkBand(below)) return input
    return Bitmap.createBitmap(input, left, top, width, height)
}

internal fun centerSquare(input: Bitmap): Bitmap {
    val size = minOf(input.width, input.height)
    return Bitmap.createBitmap(input, (input.width - size) / 2, (input.height - size) / 2, size, size)
}
