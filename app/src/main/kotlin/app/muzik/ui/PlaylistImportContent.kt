package app.muzik.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.muzik.data.ImportMatch

@Composable
internal fun PlaylistImportContent(model: MuzikViewModel, modifier: Modifier, onSaved: (Long) -> Unit) {
    val state by model.playlistImport.collectAsState()
    val saveState by model.importSave.collectAsState()
    val saving = saveState == Loadable.Loading
    val review = (state as? Loadable.Ready)?.value
    var name by rememberSaveable(review?.name) { mutableStateOf(review?.name.orEmpty().take(100)) }
    var excluded by rememberSaveable(review?.name) { mutableStateOf(arrayListOf<Int>()) }
    var link by rememberSaveable { mutableStateOf("") }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) model.loadPlaylistCsv(it)
    }
    LaunchedEffect(saveState) {
        (saveState as? Loadable.Ready)?.let {
            model.resetPlaylistImport()
            onSaved(it.value)
        }
    }

    Column(modifier.padding(bottom = LocalMiniPlayerInset.current)) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (val value = state) {
                Loadable.Idle, is Loadable.Failed -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Use a YouTube or public Spotify playlist link, or choose a CSV file with title and artist columns.")
                        Text(
                            "Muzik sends Spotify and CSV song titles and artists to YouTube to find matches.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        OutlinedTextField(
                            value = link,
                            onValueChange = { link = it },
                            label = { Text("Playlist link") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        Button(onClick = { model.loadPlaylistLink(link) }, enabled = link.isNotBlank()) {
                            Text("Load playlist")
                        }
                        OutlinedButton(onClick = { csv.launch(arrayOf("text/*", "application/octet-stream")) }) {
                            Text("Choose CSV file")
                        }
                        if (value is Loadable.Failed) Text(value.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                Loadable.Loading -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator()
                        Text("Finding songs…")
                        TextButton(onClick = model::resetPlaylistImport) { Text("Cancel") }
                    }
                }
                is Loadable.Ready -> {
                    val review = value.value
                    val missing = review.matches.count { it.track == null }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it.take(100) },
                                label = { Text("Playlist name") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                enabled = !saving,
                            )
                            Text("$missing without a match")
                            review.notice?.let { Text(it) }
                            TextButton(onClick = model::resetPlaylistImport, enabled = !saving) { Text("Start over") }
                        }
                    }
                    itemsIndexed(review.matches) { index, match ->
                        ImportMatchRow(match, checked = match.track != null && index !in excluded, enabled = !saving) { selected ->
                            excluded = if (selected) ArrayList(excluded - index) else ArrayList(excluded + index)
                        }
                    }
                }
            }
        }
        if (review != null) {
            val selected = review.matches.mapIndexedNotNull { index, match ->
                match.track?.takeUnless { index in excluded }
            }
            val chosen = selected.distinctBy { it.id }
            Surface(tonalElevation = 3.dp) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("${chosen.size} selected", style = MaterialTheme.typography.bodyMedium)
                    if (selected.size != chosen.size) Text("Local playlists keep one copy of each song.")
                    if (saving) CircularProgressIndicator()
                    (saveState as? Loadable.Failed)?.let { Text(it.message, color = MaterialTheme.colorScheme.error) }
                    Button(
                        onClick = { model.saveImportedPlaylist(name, chosen) },
                        enabled = !saving && name.isNotBlank() && chosen.isNotEmpty(),
                    ) { Text("Save playlist") }
                }
            }
        }
    }
}

@Composable
private fun ImportMatchRow(match: ImportMatch, checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val track = match.track
    val toggle = if (track == null) Modifier else Modifier.toggleable(
        value = checked,
        enabled = enabled,
        role = Role.Checkbox,
        onValueChange = onCheckedChange,
    )
    ListItem(
        modifier = toggle,
        headlineContent = { Text(match.song.title.ifBlank { "Missing title" }) },
        supportingContent = {
            Column(Modifier.padding(vertical = 2.dp)) {
                if (match.song.artist.isNotBlank()) Text(match.song.artist)
                if (match.searchFailed) Text("Search failed")
                else if (track == null) Text("No match")
                else if (track.title != match.song.title || track.artist != match.song.artist) {
                    Text("Matched to ${track.title} · ${track.artist}")
                }
            }
        },
        trailingContent = {
            if (track != null) Checkbox(checked, onCheckedChange = null, enabled = enabled)
        },
    )
}
