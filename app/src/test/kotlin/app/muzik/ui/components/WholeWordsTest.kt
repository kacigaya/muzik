package app.muzik.ui.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import app.muzik.ui.components.layout.splitsWord
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WholeWordsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun findsLinesThatEndInsideAWord() {
        val text = "Morning Light"
        lateinit var between: TextLayoutResult
        lateinit var inside: TextLayoutResult
        compose.setContent {
            val measurer = rememberTextMeasurer()
            val style = TextStyle(fontSize = 20.sp)
            val word = measurer.measure("Morning", style).size.width
            between = measurer.measure(text, style, constraints = Constraints(maxWidth = word + 1))
            inside = measurer.measure(text, style, constraints = Constraints(maxWidth = word / 2))
        }
        compose.waitForIdle()
        assertFalse(splitsWord(between, text))
        assertTrue(splitsWord(inside, text))
    }
}
