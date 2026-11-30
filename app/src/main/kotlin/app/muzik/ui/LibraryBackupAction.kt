package app.muzik.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun LibraryBackupAction(model: MuzikViewModel) {
    var open by rememberSaveable { mutableStateOf(false) }
    val status by model.backup.collectAsState()
    val busy = status == Loadable.Loading
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) model.saveBackup(it)
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) model.restoreBackup(it)
    }

    TextButton(onClick = {
        model.clearBackupStatus()
        open = true
    }) { Text("Backup") }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("Library backup") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Save liked songs, playlists, follows, and play history. Restoring merges them into your library. Downloads are excluded, but restored follows resume automatic downloads.")
                    FilledTonalButton(
                        onClick = { save.launch("muzik-backup.json") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    ) { Text("Save backup") }
                    OutlinedButton(
                        onClick = { restore.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    ) { Text("Restore backup") }
                    val feedback = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    when (val result = status) {
                        Loadable.Idle -> Unit
                        Loadable.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        is Loadable.Ready -> Text(result.value, feedback)
                        is Loadable.Failed -> Text(result.message, feedback, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Close") } },
        )
    }
}
