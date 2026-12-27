@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player.transport

import android.os.SystemClock
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.ui.ActionSheet
import app.muzik.R
import app.muzik.playback.session.Sleep
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.dialogs.sheetAction
import app.muzik.ui.components.motion.RecedePage
import kotlinx.coroutines.delay

private val SLEEP_MINUTES = listOf(15, 30, 45, 60)

fun sleepLabel(sleep: Sleep, nowMs: Long): String? = when (sleep) {
    Sleep.Off -> null
    Sleep.EndOfTrack -> "Pauses after this song"
    is Sleep.At -> "Pauses in ${((sleep.elapsedMs - nowMs + 59_999) / 60_000).coerceAtLeast(1)} min"
}

@Composable
internal fun SleepSheet(model: MuzikViewModel, onDismiss: () -> Unit) {
    val sleep by model.sleep.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val pick = { value: Sleep ->
        haptics.performHapticFeedback(if (value == Sleep.Off) HapticFeedbackType.ToggleOff else HapticFeedbackType.Confirm)
        model.setSleep(value)
    }
    RecedePage()
    ActionSheet(
        "Sleep timer",
        icon = painterResource(R.drawable.ic_bedtime),
        onDismiss = onDismiss,
        actions = buildList {
            for (minutes in SLEEP_MINUTES) {
                add(sheetAction(if (minutes == 60) "1 hour" else "$minutes minutes", R.drawable.ic_timer) {
                    pick(Sleep.At(SystemClock.elapsedRealtime() + minutes * 60_000L))
                })
            }
            add(sheetAction("End of song", R.drawable.ic_music_note) { pick(Sleep.EndOfTrack) })
            if (sleep != Sleep.Off) add(sheetAction("Turn off timer", R.drawable.ic_close) { pick(Sleep.Off) })
        },
    )
}

@Composable
internal fun SleepStatus(model: MuzikViewModel) {
    val sleep by model.sleep.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(sleep) {
        while (sleep is Sleep.At) {
            now = SystemClock.elapsedRealtime()
            delay(1_000)
        }
    }
    Text(sleepLabel(sleep, now).orEmpty(), style = MaterialTheme.typography.labelLargeEmphasized)
}
