@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player.lyrics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.muzik.R
import app.muzik.data.remote.formatOffset
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.layout.WithTooltip

@Composable
internal fun LyricsClock(model: MuzikViewModel, open: Boolean, onToggle: () -> Unit) {
    val lyrics by model.lyrics.collectAsStateWithLifecycle()
    if ((lyrics as? Loadable.Ready)?.value?.synced != true) return
    val offset by model.lyricsOffset.collectAsStateWithLifecycle()
    val content = LocalContentColor.current
    val haptics = LocalHapticFeedback.current
    val background by animateColorAsState(
        content.copy(alpha = if (open) 0.12f else 0f),
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "timing background",
    )
    WithTooltip("Lyric timing") {
        IconButton(
            {
                haptics.performHapticFeedback(if (open) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onToggle()
            },
            Modifier.semantics { stateDescription = if (open) "Open" else formatOffset(offset) },
            colors = IconButtonDefaults.iconButtonColors(containerColor = background),
        ) {
            Icon(
                painterResource(R.drawable.ic_timer),
                "Lyric timing",
                Modifier.size(20.dp),
                tint = content.copy(alpha = if (open || offset != 0L) 0.9f else 0.55f),
            )
        }
    }
}

@Composable
internal fun LyricsTiming(offset: Long, model: MuzikViewModel) {
    val quiet = LocalContentColor.current.copy(alpha = 0.72f)
    val haptics = LocalHapticFeedback.current
    val shift = { deltaMs: Long ->
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        model.shiftLyrics(deltaMs)
    }
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier.clip(CircleShape).background(LocalContentColor.current.copy(alpha = 0.06f))
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WithTooltip("Show lines earlier") {
                IconButton({ shift(-500) }) {
                    Icon(painterResource(R.drawable.ic_remove), "Show lines earlier", Modifier.size(18.dp), tint = quiet)
                }
            }
            Text(
                offsetLabel(offset),
                style = MaterialTheme.typography.labelLarge,
                color = quiet,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 48.dp).semantics { stateDescription = formatOffset(offset) },
            )
            WithTooltip("Show lines later") {
                IconButton({ shift(500) }) {
                    Icon(painterResource(R.drawable.ic_add), "Show lines later", Modifier.size(18.dp), tint = quiet)
                }
            }
            if (offset != 0L) TextButton({
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                model.resetLyricsOffset()
            }) { Text("Reset", style = MaterialTheme.typography.labelLarge, color = quiet) }
        }
    }
}

fun offsetLabel(offsetMs: Long): String = if (offsetMs == 0L) "0.0 s" else "%+.1f s".format(java.util.Locale.US, offsetMs / 1000.0)
