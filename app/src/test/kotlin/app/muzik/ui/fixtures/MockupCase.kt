package app.muzik.ui.fixtures

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.test.core.app.ApplicationProvider
import app.kit.theme.KitTheme
import app.kit.theme.ThemeMode
import app.muzik.MuzikApp
import app.muzik.MuzikBrand
import app.muzik.ui.components.tracks.TrackActions
import org.junit.Before
import org.junit.Rule
import java.io.File

abstract class MockupCase {
    protected open val folder = "search-mockups"

    @get:Rule val compose = createComposeRule()

    @Before
    fun setUp() = prepareTestImages(ApplicationProvider.getApplicationContext<MuzikApp>())

    protected fun render(name: String, width: Dp, height: Dp, horizontal: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalRippleConfiguration provides null) {
                val pane: @Composable (Boolean) -> Unit = { dark ->
                    Box(Modifier.size(width, height)) { KitTheme(MuzikBrand, if (dark) ThemeMode.Dark else ThemeMode.Light, dynamicColor = false) { Surface(content = content) } }
                }
                if (horizontal) Row { pane(false); pane(true) } else Column { pane(false); pane(true) }
            }
        }
        compose.waitForIdle()
        val file = File("build/outputs/$folder/$name.png").apply { parentFile.mkdirs() }
        file.outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

internal val noTrackActions = TrackActions({}, {}, {}, {}, {}, {}, {})

internal fun ComposeTestRule.captureFrame(frames: MutableList<Pair<String, Bitmap>>, label: String) {
    val image = onRoot().captureToImage().asAndroidBitmap()
    frames += label to Bitmap.createScaledBitmap(image, image.width / 2, image.height / 2, true)
}

internal fun writeFilmstrip(frames: List<Pair<String, Bitmap>>, path: String) {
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
