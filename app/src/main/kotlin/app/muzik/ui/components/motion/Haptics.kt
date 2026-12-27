package app.muzik.ui.components.motion

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView

@Composable
fun Modifier.thresholdHaptics(past: () -> Boolean): Modifier {
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val crossed by rememberUpdatedState(past)
    return pointerInput(haptics, view) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            var last = crossed()
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                if (event.changes.none { it.pressed }) break
                val now = crossed()
                if (now && !last) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                if (!now && last && Build.VERSION.SDK_INT >= 34) view.performHapticFeedback(HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE)
                last = now
            }
        }
    }
}
