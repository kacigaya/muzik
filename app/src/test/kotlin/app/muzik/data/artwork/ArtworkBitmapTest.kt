package app.muzik.data.artwork

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtworkBitmapTest {
    @Test
    fun centersLandscapeAndPortrait() {
        val landscape = Bitmap.createBitmap(7, 3, Bitmap.Config.ARGB_8888)
        landscape.setPixel(2, 0, Color.RED)
        landscape.setPixel(4, 2, Color.GREEN)
        assertSquare(centerSquare(landscape))

        val portrait = Bitmap.createBitmap(3, 7, Bitmap.Config.ARGB_8888)
        portrait.setPixel(0, 2, Color.RED)
        portrait.setPixel(2, 4, Color.GREEN)
        assertSquare(centerSquare(portrait))
    }

    @Test
    fun removesLetterboxOnlyWhenBothBandsAreDark() {
        val frame = Bitmap.createBitmap(12, 8, Bitmap.Config.ARGB_8888)
        frame.eraseColor(Color.BLACK)
        for (y in 1..6) {
            for (x in 0 until frame.width) frame.setPixel(x, y, Color.RED)
        }
        val crop = ArtworkCrop(top = 0.125f, bottom = 0.875f)
        val square = centerSquare(cropLetterbox(frame, crop))
        assertEquals(6, square.width)
        assertEquals(6, square.height)
        assertEquals(Color.RED, square.getPixel(0, 0))
        assertEquals(Color.RED, square.getPixel(5, 5))

        for (x in 0 until frame.width) frame.setPixel(x, 7, Color.GREEN)
        assertSame(frame, cropLetterbox(frame, crop))
    }

    @Test
    fun trimsSolidBandsThatHoldSmallText() {
        val frame = Bitmap.createBitmap(40, 24, Bitmap.Config.ARGB_8888)
        frame.eraseColor(Color.WHITE)
        for (y in 3 until 20) for (x in 0 until frame.width) frame.setPixel(x, y, Color.BLUE)
        for (x in 18..21) frame.setPixel(x, 22, Color.BLACK)
        val trimmed = trimBands(frame)
        assertEquals(40, trimmed.width)
        assertEquals(17, trimmed.height)
        assertEquals(Color.BLUE, trimmed.getPixel(0, 0))
        assertEquals(Color.BLUE, trimmed.getPixel(39, 16))
    }

    @Test
    fun keepsFramesWithoutBandsAndCapsEachSide() {
        val busy = Bitmap.createBitmap(40, 24, Bitmap.Config.ARGB_8888)
        for (y in 0 until 24) for (x in 0 until 40) busy.setPixel(x, y, if ((x + y) % 2 == 0) Color.RED else Color.GREEN)
        assertSame(busy, trimBands(busy))

        val blank = Bitmap.createBitmap(40, 24, Bitmap.Config.ARGB_8888)
        blank.eraseColor(Color.WHITE)
        assertEquals(12, trimBands(blank).height)
    }

    private fun assertSquare(bitmap: Bitmap) {
        assertEquals(3, bitmap.width)
        assertEquals(3, bitmap.height)
        assertEquals(Color.RED, bitmap.getPixel(0, 0))
        assertEquals(Color.GREEN, bitmap.getPixel(2, 2))
    }
}
