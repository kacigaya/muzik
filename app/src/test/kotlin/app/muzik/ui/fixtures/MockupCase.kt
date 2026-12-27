package app.muzik.ui.fixtures

import android.graphics.Bitmap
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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.test.core.app.ApplicationProvider
import app.kit.theme.KitTheme
import app.kit.theme.ThemeMode
import app.muzik.MuzikApp
import app.muzik.MuzikBrand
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
