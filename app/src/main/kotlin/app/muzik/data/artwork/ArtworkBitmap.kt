package app.muzik.data.artwork

import android.graphics.Bitmap
import kotlin.math.abs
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

private fun near(a: Int, b: Int) =
    abs((a shr 16 and 0xFF) - (b shr 16 and 0xFF)) + abs((a shr 8 and 0xFF) - (b shr 8 and 0xFF)) + abs((a and 0xFF) - (b and 0xFF)) < 48

internal fun trimBands(input: Bitmap): Bitmap {
    val width = input.width
    val height = input.height
    if (width < 2 || height < 8) return input
    val limit = height / 4
    val row = IntArray(width)
    fun bandRows(rows: IntProgression): Int {
        input.getPixels(row, 0, width, 0, rows.first, width, 1)
        val color = row[0]
        var count = 0
        for (y in rows) {
            if (count >= limit) break
            input.getPixels(row, 0, width, 0, y, width, 1)
            if (row.count { near(it, color) } < width * 0.85) break
            count++
        }
        return count
    }
    val top = bandRows(0 until height)
    val bottom = bandRows(height - 1 downTo 0)
    if (top == 0 && bottom == 0) return input
    return Bitmap.createBitmap(input, 0, top, width, height - top - bottom)
}

internal fun centerSquare(input: Bitmap): Bitmap {
    val size = minOf(input.width, input.height)
    return Bitmap.createBitmap(input, (input.width - size) / 2, (input.height - size) / 2, size, size)
}

internal fun squareArtwork(input: Bitmap, url: String): Bitmap =
    centerSquare(cropLetterbox(input, artworkCrop(url)).let { if (isVideoFrame(url)) trimBands(it) else it })
