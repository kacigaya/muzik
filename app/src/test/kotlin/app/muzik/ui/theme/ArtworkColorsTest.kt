package app.muzik.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ArtworkColorsTest {
    private val red = Color(0xFFDA1F25)
    private val teal = Color(0xFF175E5B)
    private val gray = Color(0xFF808080)

    private fun scheme(vararg parts: Pair<Color, Int>) =
        playerScheme(coverColors(parts.flatMap { (color, count) -> List(count) { color.toArgb() } }.toIntArray()), darkColorScheme())

    private fun spread(color: Color) = maxOf(color.red, color.green, color.blue) - minOf(color.red, color.green, color.blue)

    private fun contrast(a: Color, b: Color) = (maxOf(a.luminance(), b.luminance()) + 0.05f) / (minOf(a.luminance(), b.luminance()) + 0.05f)

    @Test
    fun aColorfulCoverGivesPlayItsMainColorAndSkipItsSecond() {
        val scheme = scheme(red to 45, teal to 40, gray to 15)
        assertTrue(scheme.primary.red > 0.75f && scheme.primary.green < 0.35f && scheme.primary.blue < 0.35f)
        assertEquals(Color.White, scheme.onPrimary)
        assertTrue(scheme.secondaryContainer.green > scheme.secondaryContainer.red + 0.2f)
        assertEquals(0.32f, scheme.secondaryContainer.alpha, 0.01f)
        assertTrue(contrast(scheme.secondary, Color.White) > 1.4f && contrast(scheme.secondary, scheme.primaryContainer) > 7f)
    }

    @Test
    fun aMostlyGrayCoverGivesAPalePlay() {
        val scheme = scheme(gray to 90, red to 10)
        assertTrue(scheme.primary.luminance() > 0.75f)
        assertTrue(spread(scheme.primary) in 0.02f..0.15f)
        assertTrue(contrast(scheme.primary, scheme.onPrimary) > 7f)
    }

    @Test
    fun aCoverWithoutColorStaysNeutral() {
        val scheme = scheme(gray to 60, Color.Black to 40)
        for (color in listOf(scheme.primary, scheme.onPrimary, scheme.primaryContainer, scheme.secondaryContainer)) {
            assertTrue("$color", spread(color) < 0.02f)
        }
    }

    @Test
    fun aRareSecondColorIsIgnored() {
        val cover = coverColors(IntArray(100) { if (it < 98) red.toArgb() else teal.toArgb() })
        assertEquals(cover.main, cover.second)
    }

    @Test
    fun aFewBrightPixelsDoNotColorADullCover() {
        val beige = Color(0xFF8A8070)
        for (dull in listOf(beige, gray)) for (stray in listOf(red, teal, Color(0xFF1030D0))) {
            val plain = scheme(dull to 100)
            val spotted = scheme(stray to 2, dull to 98)
            assertEquals("$dull $stray", plain.primary, spotted.primary)
            assertEquals("$dull $stray", plain.secondaryContainer, spotted.secondaryContainer)
        }
    }

    @Test
    fun thePlayIconStaysReadableOnEveryCoverColor() {
        for (hue in 0 until 360 step 15) for (lightness in listOf(0.2f, 0.4f, 0.6f, 0.8f)) for (share in listOf(10, 30, 100)) {
            val scheme = scheme(Color.hsl(hue.toFloat(), 0.9f, lightness) to share, gray to 100 - share)
            assertTrue("$hue $lightness $share", contrast(scheme.primary, scheme.onPrimary) >= 3f)
            assertTrue("$hue $lightness $share", contrast(scheme.primary, scheme.primaryContainer) >= 2.9f)
        }
    }

    @Test
    fun aNearbyHueIsNotTheSecondColor() {
        val cover = coverColors(IntArray(100) { if (it < 60) red.toArgb() else Color(0xFFFFD600).toArgb() })
        assertEquals(cover.main, cover.second)
    }

    @Test
    fun playStaysVisibleOverABrightCover() {
        val backdrop = Color(0xFF737373)
        for (color in listOf(red, Color(0xFF1030D0), teal)) {
            assertTrue("$color", contrast(scheme(color to 40, Color.White to 60).primary, backdrop) > 2.9f)
            assertTrue("$color", contrast(scheme(Color.White to 40, color to 60).primary, backdrop) > 2.9f)
        }
    }

    @Test
    fun hueWrapsAroundZero() {
        val main = coverColors(IntArray(10) { Color(if (it < 5) 0xFFE0407A else 0xFFE04050).toArgb() }).main
        assertTrue(abs(main.blue) < main.green)
    }
}
