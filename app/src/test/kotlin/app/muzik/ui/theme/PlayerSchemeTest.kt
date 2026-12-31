package app.muzik.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlayerSchemeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun withoutACoverAccentTextKeepsThePrimaryColor() {
        val bases = listOf(lightColorScheme(), darkColorScheme())
        val schemes = mutableMapOf<Int, ColorScheme>()
        compose.setContent {
            bases.forEachIndexed { index, base ->
                MaterialTheme(colorScheme = base) { schemes[index] = rememberPlayerScheme(null) }
            }
        }
        compose.runOnIdle {
            bases.forEachIndexed { index, base -> assertEquals(base.primary, schemes.getValue(index).secondary) }
        }
    }
}
