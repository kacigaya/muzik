package app.muzik.ui.mockups

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.muzik.R
import app.muzik.data.model.Track
import app.muzik.ui.PlayerState
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.fixtures.MockupCase
import app.muzik.ui.fixtures.ScreenshotCase
import app.muzik.ui.fixtures.coverUrl
import app.muzik.ui.fixtures.openPlayer
import app.muzik.ui.theme.rememberArtworkScheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private enum class Bar(val label: String) {
    None("Now: no progress"),
    Edge("A · Edge line"),
    Wavy("B · Wavy line under the song"),
    Ring("C · Wavy ring around Play"),
    Fill("D · Tonal fill behind the row"),
}

@Composable
private fun MiniCard(bar: Bar, fraction: Float, playing: Boolean) {
    MaterialTheme(colorScheme = rememberArtworkScheme(coverUrl("dawn"))) {
        val colors = MaterialTheme.colorScheme
        val track = colors.onPrimaryContainer.copy(alpha = 0.16f)
        val wave: (Float) -> Float = { if (playing) 1f else 0f }
        Surface(
            Modifier.padding(horizontal = 8.dp).fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
            shadowElevation = 6.dp,
        ) {
            Box(
                Modifier.drawBehind {
                    when (bar) {
                        Bar.Fill -> drawRect(colors.primary.copy(alpha = 0.14f), size = Size(size.width * fraction, size.height))
                        Bar.Edge -> {
                            val height = 3.dp.toPx()
                            drawRect(track, Offset(0f, size.height - height), Size(size.width, height))
                            drawRect(colors.primary, Offset(0f, size.height - height), Size(size.width * fraction, height))
                        }
                        else -> Unit
                    }
                },
            ) {
                Column {
                Row(
                    Modifier.fillMaxWidth().height(64.dp).padding(start = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Artwork(coverUrl("dawn"), 48.dp, Modifier.padding(end = 8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Morning Light", style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("The Harbor Lights", style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton({}) { Icon(painterResource(R.drawable.ic_skip_previous), "Previous track") }
                    if (bar == Bar.Ring) {
                        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                            CircularWavyProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxSize(),
                                color = colors.primary,
                                trackColor = track,
                                amplitude = wave,
                            )
                            PlayButton(playing, Modifier.size(40.dp), CircleShape)
                        }
                    } else {
                        PlayButton(playing, Modifier.size(48.dp), RoundedCornerShape(if (playing) 14.dp else 24.dp))
                    }
                    IconButton({}) { Icon(painterResource(R.drawable.ic_skip_next), "Next track") }
                }
                if (bar == Bar.Wavy) {
                    LinearWavyProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        color = colors.primary,
                        trackColor = track,
                        amplitude = wave,
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun PlayButton(playing: Boolean, modifier: Modifier, shape: androidx.compose.ui.graphics.Shape) {
    FilledIconButton({}, modifier, shape = shape) {
        Icon(painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play_arrow), if (playing) "Pause" else "Play", Modifier.size(22.dp))
    }
}

@Composable
private fun Labeled(label: String, content: @Composable () -> Unit) {
    Text(label, style = MaterialTheme.typography.labelLarge, color = LocalContentColor.current.copy(alpha = 0.7f), modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
    content()
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w822dp-h891dp-xxhdpi")
class MiniPlayerMockups : MockupCase() {
    override val folder = "mini-player-mockups"

    @Test fun compare() = render("0_compare", 411.dp, 590.dp, horizontal = true) {
        Column(Modifier.fillMaxSize().padding(vertical = 8.dp)) {
            Bar.entries.forEach { bar -> Labeled(bar.label) { MiniCard(bar, 0.38f, playing = true) } }
        }
    }

    private fun states(name: String, bar: Bar) = render(name, 411.dp, 390.dp, horizontal = true) {
        Column(Modifier.fillMaxSize().padding(vertical = 8.dp)) {
            Labeled("${bar.label} · Playing 0:12 of 3:35") { MiniCard(bar, 0.06f, playing = true) }
            Labeled("Playing 2:58 of 3:35") { MiniCard(bar, 0.83f, playing = true) }
            Labeled("Paused 1:22 of 3:35") { MiniCard(bar, 0.38f, playing = false) }
        }
    }

    @Test fun edge() = states("1_edge", Bar.Edge)

    @Test fun wavy() = states("2_wavy", Bar.Wavy)

    @Test fun ring() = states("3_ring", Bar.Ring)

    @Test fun fill() = states("4_fill", Bar.Fill)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class PlayerOpenMockups : ScreenshotCase() {
    @Test fun light() = film("light")

    @Test fun dark() = film("dark")

    @Test fun skip() {
        val songs = listOf(
            Track("cccccccccc1", "Morning Light", "The Harbor Lights", "Harbor Nights", coverUrl("dawn"), 215),
            Track("cccccccccc2", "Slow Tide", "The Harbor Lights", "Harbor Nights", coverUrl("tide"), 187),
        )
        model.showPlayer(PlayerState(queue = songs, index = 0, playing = true, positionMs = 150_000, durationMs = 215_000, hasNext = true))
        show()
        compose.onNode(openPlayer).performClick()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val frames = mutableListOf<Pair<String, Bitmap>>()
        fun frame(label: String) {
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            frames += label to Bitmap.createScaledBitmap(image, image.width / 2, image.height / 2, true)
        }
        frame("2:30 of 3:35")
        model.showPlayer(PlayerState(queue = songs, index = 1, playing = true, positionMs = 0, durationMs = 187_000, hasNext = false, step = 1))
        var time = 0
        for (stop in listOf(16, 64, 128, 192, 256, 400, 800)) {
            compose.mainClock.advanceTimeBy((stop - time).toLong())
            time = stop
            frame("Next +$stop ms")
        }
        writeFilmstrip(frames, "build/outputs/mini-player-mockups/player_skip_light.png")
    }

    private fun film(theme: String) {
        dark = theme == "dark"
        val song = Track("cccccccccc1", "Morning Light", "The Harbor Lights", "Harbor Nights", coverUrl("dawn"), 215)
        model.showPlayer(PlayerState(queue = listOf(song), index = 0, playing = true, positionMs = 62_000, durationMs = 215_000))
        show()
        compose.mainClock.autoAdvance = false
        val frames = mutableListOf<Pair<String, Bitmap>>()
        fun frame(label: String) {
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            frames += label to Bitmap.createScaledBitmap(image, image.width / 2, image.height / 2, true)
        }
        frame("Mini player")
        compose.onNode(openPlayer).performClick()
        var time = 0
        for (stop in listOf(48, 96, 144, 192, 256, 352, 800)) {
            compose.mainClock.advanceTimeBy((stop - time).toLong())
            time = stop
            frame("Open +$stop ms")
        }
        writeFilmstrip(frames, "build/outputs/mini-player-mockups/player_open_$theme.png")
    }
}
