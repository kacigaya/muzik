@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.components.tracks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kit.ui.Skeleton
import app.muzik.R
import app.muzik.ui.components.layout.WholeWords
import app.muzik.ui.components.layout.WithTooltip

@Composable
internal fun PlayButton(onPlay: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val height = ButtonDefaults.MediumContainerHeight
    val label = ButtonDefaults.textStyleFor(height)
    Button(
        onPlay,
        modifier = modifier.heightIn(height),
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
    ) {
        Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
        Text("Play", Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)), style = label, autoSize = WholeWords(label.fontSize, 12.sp))
    }
}

@Composable
internal fun PlayButtons(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
    extra: @Composable () -> Unit = {},
) {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    val face = Modifier.drawWithContent {
        if (loading) drawRoundRect(bone, cornerRadius = CornerRadius(size.height / 2)) else drawContent()
    }
    val buttons = @Composable {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayExtra(R.drawable.ic_shuffle, "Shuffle", enabled = enabled && !loading, onClick = onShuffle)
            PlayButton(onPlay, Modifier.weight(1f, fill = false).widthIn(min = 132.dp).then(face), enabled && !loading)
            Box(Modifier.size(ButtonDefaults.MediumContainerHeight)) { extra() }
        }
    }
    if (loading) Skeleton(stringResource(R.string.loading)) { buttons() } else buttons()
}

@Composable
internal fun PlayExtra(icon: Int, label: String, enabled: Boolean = true, menu: Boolean = false, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    WithTooltip(label) {
        IconButton(
            {
                if (menu) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            },
            modifier = Modifier.size(ButtonDefaults.MediumContainerHeight),
            enabled = enabled,
            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) {
            Icon(painterResource(icon), label)
        }
    }
}
