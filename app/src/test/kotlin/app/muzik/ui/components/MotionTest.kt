package app.muzik.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.MotionDurationScale
import app.muzik.ui.components.motion.awaitMotion
import app.muzik.ui.navigation.dockAfterScroll
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {
    private class Scale(start: Float) : MotionDurationScale {
        override var scaleFactor by mutableFloatStateOf(start)
    }

    @Test
    fun doesNotWaitWhileAnimationsAreOn() = runBlocking {
        assertFalse(awaitMotion())
        assertFalse(async(Scale(1f)) { awaitMotion() }.await())
    }

    @Test
    fun waitsUntilAnimationsTurnBackOn() = runBlocking {
        val scale = Scale(0f)
        val waited = async(scale) { awaitMotion() }
        delay(50)
        assertFalse(waited.isCompleted)
        scale.scaleFactor = 1f
        Snapshot.sendApplyNotifications()
        assertTrue(withTimeout(5_000) { waited.await() })
    }

    @Test
    fun bottomBarDocksOnScrollDownAndReturnsOnScrollUp() {
        assertTrue(dockAfterScroll(docked = false, consumed = -20f, available = 0f))
        assertFalse(dockAfterScroll(docked = true, consumed = 20f, available = 0f))
        assertFalse(dockAfterScroll(docked = true, consumed = 0f, available = 20f))
        assertTrue(dockAfterScroll(docked = true, consumed = -2f, available = 0f))
        assertFalse(dockAfterScroll(docked = false, consumed = 2f, available = 0f))
    }
}
