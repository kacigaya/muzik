package app.muzik.ui.components

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import app.muzik.ui.components.motion.thresholdHaptics
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ThresholdHapticsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun crossingTheThresholdWhileHeldGivesOneHapticPerCrossing() {
        val played = mutableListOf<HapticFeedbackType>()
        val recorder = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                played += hapticFeedbackType
            }
        }
        lateinit var view: View
        var offset by mutableFloatStateOf(0f)
        compose.setContent {
            view = LocalView.current
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                Box(
                    Modifier.size(300.dp, 64.dp).testTag("row")
                        .thresholdHaptics { offset > 100f }
                        .draggable(rememberDraggableState { offset += it }, Orientation.Horizontal),
                )
            }
        }

        compose.onNodeWithTag("row").performTouchInput {
            down(centerLeft)
            moveBy(Offset(160f, 0f))
            moveBy(Offset(1f, 0f))
        }
        compose.waitForIdle()
        assertEquals(listOf(HapticFeedbackType.GestureThresholdActivate), played)

        compose.onNodeWithTag("row").performTouchInput {
            moveBy(Offset(-120f, 0f))
            moveBy(Offset(-1f, 0f))
        }
        compose.waitForIdle()
        assertEquals(HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE, shadowOf(view).lastHapticFeedbackPerformed())

        compose.onNodeWithTag("row").performTouchInput {
            moveBy(Offset(120f, 0f))
            moveBy(Offset(1f, 0f))
            up()
        }
        offset = 0f
        compose.waitForIdle()
        assertEquals(List(2) { HapticFeedbackType.GestureThresholdActivate }, played)
    }
}
