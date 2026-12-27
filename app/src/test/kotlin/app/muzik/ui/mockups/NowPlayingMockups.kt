package app.muzik.ui.mockups

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import app.kit.theme.KitTheme
import app.kit.theme.ThemeMode
import app.muzik.MuzikBrand
import app.muzik.data.model.Track
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.components.tracks.TrackRow
import app.muzik.ui.fixtures.MockupCase
import app.muzik.ui.fixtures.coverUrl
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private val nowTracks = listOf(
    Track("nnnnnnnnnn1", "Morning Light", "The Harbor Lights", "Harbor Nights", coverUrl("dawn"), 215),
    Track("nnnnnnnnnn2", "Slow Tide", "The Harbor Lights", "Harbor Nights", coverUrl("tide"), 187),
    Track("nnnnnnnnnn3", "Ferry Lights", "The Harbor Lights", "Harbor Nights", coverUrl("lantern"), 258),
)

private val nowActions = TrackActions({}, {}, {}, {}, {}, {}, {})
private const val STEP = 32

@Composable
private fun Panel(current: Int, paused: Boolean, label: String) {
    Column(Modifier.width(411.dp).height(290.dp).background(MaterialTheme.colorScheme.surface).padding(vertical = 8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        nowTracks.forEachIndexed { index, track -> TrackRow(track, false, null, index == current, nowActions, {}, paused = paused) }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w822dp-h891dp-xxhdpi")
class NowPlayingMockups : MockupCase() {
    override val folder = "now-playing-mockups"

    private var current by mutableIntStateOf(1)
    private var paused by mutableStateOf(false)
    private var label by mutableStateOf("")

    private fun film() {
        val video = System.getenv("MUZIK_MOCKUP_VIDEO") == "1"
        val frames = File("build/outputs/$folder/now_playing").apply { deleteRecursively(); if (video) mkdirs() }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalRippleConfiguration provides null) {
                Row {
                    for (dark in listOf(false, true)) KitTheme(MuzikBrand, if (dark) ThemeMode.Dark else ThemeMode.Light, dynamicColor = false) { Surface { Panel(current, paused, label) } }
                }
            }
        }
        val strip = mutableListOf<Bitmap>()
        var count = 0
        fun phase(name: String, duration: Int, marks: List<Int>, change: () -> Unit) {
            change()
            var time = 0
            for (stop in if (video) (STEP..duration step STEP).toList() else marks) {
                label = "$name  +$stop ms"
                compose.mainClock.advanceTimeBy((stop - time).toLong())
                time = stop
                val image = compose.onRoot().captureToImage().asAndroidBitmap()
                if (video) File(frames, "frame_%03d.png".format(count++)).outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                if (stop in marks) strip += image
            }
        }
        phase("Slow Tide plays", 640, listOf(640)) {}
        phase("Tap Morning Light", 1216, listOf(32, 96, 160, 256, 416, 1216)) { current = 0 }
        phase("Pause", 640, listOf(640)) { paused = true }
        val gap = 12
        val sheet = Bitmap.createBitmap(strip.maxOf { it.width }, strip.sumOf { it.height } + gap * (strip.size - 1), Bitmap.Config.ARGB_8888)
        AndroidCanvas(sheet).apply {
            drawColor(android.graphics.Color.GRAY)
            var y = 0f
            for (image in strip) {
                drawBitmap(image, 0f, y, null)
                y += image.height + gap
            }
        }
        File("build/outputs/$folder/now_playing.png").apply { parentFile?.mkdirs() }.outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun nowPlaying() = film()
}
