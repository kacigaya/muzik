package app.muzik.ui.mockups

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.navigationevent.NavigationEvent
import app.muzik.data.model.Track
import app.muzik.ui.PlayerState
import app.muzik.ui.fixtures.ScreenshotCase
import app.muzik.ui.fixtures.coverUrl
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class BackMockups : ScreenshotCase() {
    private val frames = mutableListOf<Pair<String, Bitmap>>()

    private fun frame(label: String) {
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        frames += label to Bitmap.createScaledBitmap(image, image.width / 2, image.height / 2, true)
    }

    @Test fun light() = film("light")

    @Test fun dark() = film("dark")

    private fun film(theme: String) {
        dark = theme == "dark"
        val song = Track("cccccccccc1", "Morning Light", "The Harbor Lights", "Harbor Nights", coverUrl("dawn"), 215)
        model.showPlayer(PlayerState(queue = listOf(song), index = 0, playing = true, positionMs = 62_000, durationMs = 215_000))
        show()
        search()
        openAlbum()
        compose.mainClock.autoAdvance = false
        frame("Album")
        val input = backGesture(0.1f)
        frame("Swipe 10%")
        for (progress in listOf(0.25f, 0.4f)) {
            compose.runOnUiThread { input.backProgressed(NavigationEvent(NavigationEvent.EDGE_RIGHT, progress, 400f, 900f)) }
            compose.mainClock.advanceTimeByFrame()
            frame("Swipe ${(progress * 100).toInt()}%")
        }
        compose.runOnUiThread { input.backCompleted() }
        var time = 0
        for (stop in listOf(48, 128, 240, 480)) {
            compose.mainClock.advanceTimeBy((stop - time).toLong())
            time = stop
            frame("Release +$stop ms")
        }
        compose.onNodeWithContentDescription("Download all").assertDoesNotExist()
        writeFilmstrip(frames, "build/outputs/back-mockups/predictive_back_$theme.png")
    }
}

fun writeFilmstrip(frames: List<Pair<String, Bitmap>>, path: String) {
    val label = 64
    val gap = 16
    val width = frames.first().second.width
    val height = frames.first().second.height
    val sheet = Bitmap.createBitmap(frames.size * (width + gap) - gap, height + label, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 34f; typeface = Typeface.DEFAULT_BOLD; color = android.graphics.Color.WHITE }
    AndroidCanvas(sheet).apply {
        drawColor(android.graphics.Color.rgb(64, 64, 64))
        frames.forEachIndexed { column, (text, image) ->
            val x = column * (width + gap).toFloat()
            drawText(text, x + 8f, label - 18f, paint)
            drawBitmap(image, x, label.toFloat(), null)
        }
    }
    File(path).apply { parentFile?.mkdirs() }.outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
