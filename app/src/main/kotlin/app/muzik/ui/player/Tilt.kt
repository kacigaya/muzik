package app.muzik.ui.player

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.roundToInt

private const val TILT_RANGE = 0.42f
private const val TILT_STEP = 0.02f
private const val TILT_REST_SPEED = 0.02f

internal class TiltFilter {
    private var rest: Offset? = null

    fun next(x: Float, y: Float, rotation: Int): Offset {
        val up = when (rotation) {
            Surface.ROTATION_90 -> Offset(-y, x)
            Surface.ROTATION_180 -> Offset(-x, -y)
            Surface.ROTATION_270 -> Offset(y, -x)
            else -> Offset(x, y)
        } / SensorManager.GRAVITY_EARTH
        val from = rest ?: up
        rest = from + (up - from) * TILT_REST_SPEED
        return Offset(step(from.x - up.x), step(from.y - up.y))
    }

    private fun step(change: Float) = ((change / TILT_RANGE).coerceIn(-1f, 1f) / TILT_STEP).roundToInt() * TILT_STEP
}

internal fun tiltSensor(context: Context): Sensor? = context.getSystemService(SensorManager::class.java)
    ?.let { it.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: it.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }

@Composable
internal fun rememberTilt(active: Boolean): State<Offset> {
    val context = LocalContext.current
    val target = remember { mutableStateOf(Offset.Zero) }
    LifecycleResumeEffect(active) {
        val sensors = context.getSystemService(SensorManager::class.java)
        val sensor = if (active) tiltSensor(context) else null
        val rotation = ContextCompat.getDisplayOrDefault(context).rotation
        val filter = TiltFilter()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                target.value = filter.next(event.values[0], event.values[1], rotation)
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        if (sensor != null) sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onPauseOrDispose {
            sensors?.unregisterListener(listener)
            target.value = Offset.Zero
        }
    }
    return animateOffsetAsState(target.value, spring(1f, 200f), label = "tilt")
}
