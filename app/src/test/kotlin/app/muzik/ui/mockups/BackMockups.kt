package app.muzik.ui.mockups

import android.graphics.Bitmap
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.navigationevent.NavigationEvent
import app.muzik.data.model.Track
import app.muzik.ui.PlayerState
import app.muzik.ui.fixtures.ScreenshotCase
import app.muzik.ui.fixtures.captureFrame
import app.muzik.ui.fixtures.coverUrl
import app.muzik.ui.fixtures.writeFilmstrip
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class BackMockups : ScreenshotCase() {
    private val frames = mutableListOf<Pair<String, Bitmap>>()

    private fun frame(label: String) = compose.captureFrame(frames, label)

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
