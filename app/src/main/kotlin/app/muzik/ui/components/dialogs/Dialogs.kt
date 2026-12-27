package app.muzik.ui.components.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kit.ui.ConfirmDialog as KitConfirmDialog
import app.kit.ui.NameDialog as KitNameDialog
import app.kit.ui.NameLimit
import app.muzik.R
import app.muzik.data.model.PlaylistSummary
import app.muzik.ui.components.motion.RecedePage

@Composable
fun NameDialog(title: String, initial: String = "", confirm: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val haptics = LocalHapticFeedback.current
    RecedePage()
    KitNameDialog(
        title = title,
        label = "Name",
        confirmLabel = confirm,
        cancelLabel = "Cancel",
        clearIcon = painterResource(R.drawable.ic_close),
        clearLabel = "Clear name",
        onConfirm = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onConfirm(it)
        },
        onDismiss = onDismiss,
        initial = initial,
        limit = NameLimit(100, "Use 100 characters or fewer"),
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onDismiss: () -> Unit, cancel: String = "Cancel", onConfirm: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    RecedePage()
    KitConfirmDialog(
        title = title,
        text = text,
        confirmLabel = confirm,
        cancelLabel = cancel,
        onConfirm = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onConfirm()
        },
        onDismiss = onDismiss,
    )
}

@Composable
fun inputColors(): TextFieldColors {
    val container = MaterialTheme.colorScheme.surfaceContainerLowest
    return TextFieldDefaults.tonalColors().copy(focusedContainerColor = container, unfocusedContainerColor = container)
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
    onCreate: (String) -> Unit,
) {
    var creating by rememberSaveable { mutableStateOf(playlists.isEmpty()) }
    if (creating) {
        NameDialog("New playlist", confirm = "Create", onDismiss = onDismiss, onConfirm = onCreate)
        return
    }
    val haptics = LocalHapticFeedback.current
    RecedePage()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            LazyColumn {
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onPick(playlist.id)
                        }.padding(vertical = 16.dp),
                    ) {
                        Text(playlist.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${playlist.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { TextButton({ creating = true }) { Text("New playlist") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
