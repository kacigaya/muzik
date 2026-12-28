package app.muzik.ui.player

import android.view.Surface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import app.muzik.ui.player.lyrics.lyricBlur
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TiltTest {
    @Test
    fun startsAtRestInAnyPose() {
        assertEquals(Offset.Zero, TiltFilter().next(3f, 6f, Surface.ROTATION_0))
    }

    @Test
    fun leansTowardTheLowerSideAndStaysInRange() {
        val filter = TiltFilter()
        filter.next(0f, 7f, Surface.ROTATION_0)
        assertTrue(filter.next(-2f, 7f, Surface.ROTATION_0).x > 0f)
        assertEquals(-1f, filter.next(9.8f, 7f, Surface.ROTATION_0).x, 0.001f)
    }

    @Test
    fun aHeldPoseBecomesTheNewRest() {
        val filter = TiltFilter()
        filter.next(0f, 7f, Surface.ROTATION_0)
        repeat(400) { filter.next(-3f, 7f, Surface.ROTATION_0) }
        assertEquals(0f, filter.next(-3f, 7f, Surface.ROTATION_0).x, 0.001f)
    }

    @Test
    fun followsTheScreenRotation() {
        val filter = TiltFilter()
        filter.next(7f, 0f, Surface.ROTATION_90)
        val lean = filter.next(7f, 2f, Surface.ROTATION_90)
        assertTrue(lean.x > 0f)
        assertEquals(0f, lean.y, 0.001f)
    }

    @Test
    fun linesBlurWithDistance() {
        assertEquals(0.dp, lyricBlur(3, 3))
        assertEquals(0.dp, lyricBlur(3, -1))
        assertEquals(0.8.dp * 2, lyricBlur(5, 3))
        assertEquals(lyricBlur(4, 0), lyricBlur(9, 0))
    }
}
