package app.muzik.ui

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.muzik.R
import app.muzik.data.HiddenKind

@Composable
internal fun SuggestionSettings(model: MuzikViewModel, modifier: Modifier) {
    val learnFromSkips by model.learnFromSkips.collectAsStateWithLifecycle()
    val newArtists by model.newArtists.collectAsStateWithLifecycle()
    val hidden by model.hidden.collectAsStateWithLifecycle()
    var clearing by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp + LocalMiniPlayerInset.current)) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingSwitch("Learn from skips", "A song you skip in the first 30 seconds counts against it.", learnFromSkips, segmentShape(0, 2), model::setLearnFromSkips)
            SettingSwitch("Mix in new artists", "About 1 in 5 suggestions comes from an artist you haven't played.", newArtists, segmentShape(1, 2), model::setNewArtists)
        }
        Text(
            "Hidden",
            style = MaterialTheme.typography.titleLargeEmphasized,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
        )
        if (hidden.isEmpty()) {
            Text(
                "Songs you mark as not interested, and artists you see less of, appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            hidden.forEachIndexed { index, item ->
                val artist = item.kind == HiddenKind.ARTIST
                ListItem(
                    headlineContent = { Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Text(if (artist) "Suggest less" else "Not interested · ${item.subtitle}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    leadingContent = { Artwork(item.thumbnail, 48.dp, shape = if (artist) CircleShape else artworkShape(48.dp)) },
                    trailingContent = {
                        WithTooltip("Show again") { IconButton({
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            model.unhide(item)
                        }) { Icon(painterResource(R.drawable.ic_close), "Show ${item.title} again") } }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.clip(segmentShape(index, hidden.size)),
                )
            }
        }
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Muzik ranks suggestions on this phone. YouTube only sees the songs Muzik asks it to build mixes from.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(
            { clearing = true },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
        ) { Text("Clear skip history") }
    }
    if (clearing) {
        AlertDialog(
            onDismissRequest = { clearing = false },
            title = { Text("Clear skip history?") },
            text = { Text("Songs you skipped can show up in your suggestions again.") },
            confirmButton = {
                TextButton({
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    clearing = false
                    model.clearSkips()
                }) { Text("Clear") }
            },
            dismissButton = { TextButton({ clearing = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SettingSwitch(title: String, detail: String, checked: Boolean, shape: Shape, onChange: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = shape) {
        Row(
            Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onChange(it)
            }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked, onCheckedChange = null)
        }
    }
}
