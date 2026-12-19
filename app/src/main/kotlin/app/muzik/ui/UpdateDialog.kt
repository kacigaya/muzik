package app.muzik.ui

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.muzik.BuildConfig
import app.muzik.R

internal fun releaseNotes(markdown: String): String = markdown.lines()
    .map { it.trim().replace("`", "") }
    .filterNot { it.startsWith("#") }
    .joinToString("\n") { if (it.startsWith("- ")) "• ${it.drop(2)}" else it }
    .replace(Regex("\n{3,}"), "\n\n")
    .trim()

@Composable
internal fun UpdateDialog(model: MuzikViewModel) {
    val state by model.updates.state.collectAsStateWithLifecycle()
    val update = when (val current = state) {
        UpdateState.None -> return
        is UpdateState.Available -> current.update
        is UpdateState.Downloading -> current.update
        is UpdateState.Failed -> current.update
    }
    val downloading = state as? UpdateState.Downloading
    val haptics = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = { if (downloading == null) model.updates.dismiss() },
        icon = { Icon(painterResource(R.drawable.ic_download), null) },
        title = { Text("Muzik ${update.version} is ready") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("You have version ${BuildConfig.VERSION_NAME}. The update keeps your library and downloads.")
                val notes = releaseNotes(update.notes)
                if (notes.isNotEmpty()) {
                    Text(notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val status = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                when (state) {
                    is UpdateState.Downloading -> {
                        val progress = downloading?.progress ?: 0f
                        LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                        Text("Downloading… ${(progress * 100).toInt()}%", status, style = MaterialTheme.typography.labelLarge)
                    }
                    is UpdateState.Failed -> Text(
                        "Could not download the update. Check your connection and try again.",
                        status,
                        color = MaterialTheme.colorScheme.error,
                    )
                    else -> Unit
                }
            }
        },
        confirmButton = {
            Button({
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                model.updates.install()
            }, enabled = downloading == null, shapes = ButtonDefaults.shapes()) {
                Text(if (state is UpdateState.Failed) "Try again" else "Update")
            }
        },
        dismissButton = {
            TextButton(model.updates::dismiss) { Text(if (downloading != null) "Cancel" else "Later") }
        },
    )
}
