@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import app.muzik.data.Track
import app.muzik.data.SongQuery
import app.muzik.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background

@Composable
internal fun PlaylistImportContent(model: MuzikViewModel, modifier: Modifier, onSaved: (Long) -> Unit) {
    val state by model.playlistImport.collectAsState()
    val saveState by model.importSave.collectAsState()
    val saving = saveState == Loadable.Loading
    val review = (state as? Loadable.Ready)?.value
    var name by rememberSaveable(review?.name) { mutableStateOf(review?.name.orEmpty().take(100)) }
    var excluded by rememberSaveable(review?.name) { mutableStateOf(arrayListOf<Int>()) }
    var link by rememberSaveable { mutableStateOf("") }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var finding by rememberSaveable { mutableStateOf<Int?>(null) }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) model.loadPlaylistCsv(it)
    }
    LaunchedEffect(saveState) {
        (saveState as? Loadable.Ready)?.let {
            model.resetPlaylistImport()
            onSaved(it.value)
        }
    }

    if (renaming) NameDialog("Playlist name", name, "Save", { renaming = false }) {
        name = it.trim().take(100)
        renaming = false
    }
    val findIndex = finding
    val findMatch = review?.matches?.getOrNull(findIndex ?: -1)
    if (findIndex != null && findMatch != null) {
        FindSongSheet(model, findMatch.song, onDismiss = { finding = null }) { track ->
            model.setImportMatch(findIndex, track)
            excluded = ArrayList(excluded - findIndex)
            finding = null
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
                        LoadingIndicator()
                        Text("Finding songs…")
                        TextButton(onClick = model::resetPlaylistImport) { Text("Cancel") }
                    }
                }
                is Loadable.Ready -> {
                    val review = value.value
                    val missing = review.matches.count { it.track == null }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    name.ifBlank { "Untitled playlist" },
                                    style = MaterialTheme.typography.headlineSmallEmphasized,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                                )
                                IconButton({ renaming = true }, enabled = !saving) {
                                    Icon(painterResource(R.drawable.ic_edit), "Rename playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (missing > 0 || review.notice != null) {
                                Row(
                                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(painterResource(R.drawable.ic_info), null, tint = MaterialTheme.colorScheme.primary)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (missing > 0) {
                                            Text(
                                                if (missing == 1) "1 song has no match. Find it, or save the playlist without it."
                                                else "$missing songs have no match. Find them, or save the playlist without them.",
                                            )
                                        }
                                        review.notice?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                    }
                                }
                            }
                        }
                    }
                    itemsIndexed(review.matches) { index, match ->
                        ImportMatchRow(
                            match,
                            checked = match.track != null && index !in excluded,
                            enabled = !saving,
                            onFind = { finding = index },
                        ) { selected ->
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
                    if (selected.size != chosen.size) Text("Local playlists keep one copy of each song.", style = MaterialTheme.typography.bodyMedium)
                    (saveState as? Loadable.Failed)?.let { Text(it.message, color = MaterialTheme.colorScheme.error) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = model::resetPlaylistImport, enabled = !saving) { Text("Start over") }
                        Spacer(Modifier.weight(1f))
                        if (saving) LoadingIndicator(Modifier.padding(end = 8.dp).size(40.dp))
                        Button(
                            onClick = { model.saveImportedPlaylist(name, chosen) },
                            enabled = !saving && name.isNotBlank() && chosen.isNotEmpty(),
                        ) { Text(if (chosen.size == 1) "Save 1 song" else "Save ${chosen.size} songs") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportMatchRow(match: ImportMatch, checked: Boolean, enabled: Boolean, onFind: () -> Unit, onCheckedChange: (Boolean) -> Unit) {
    val track = match.track
    val toggle = if (track == null) Modifier else Modifier.toggleable(
        value = checked,
        enabled = enabled,
        role = Role.Checkbox,
        onValueChange = onCheckedChange,
    )
    Row(
        toggle.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (track != null) {
            Artwork(track.thumbnail, 56.dp)
        } else {
            Box(
                Modifier.size(56.dp).border(2.dp, MaterialTheme.colorScheme.outlineVariant, artworkShape(56.dp)),
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(R.drawable.ic_music_note), null, tint = MaterialTheme.colorScheme.outline) }
        }
        Column(Modifier.weight(1f)) {
            Text(match.song.title.ifBlank { "Missing title" }, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val problem = when {
                match.searchFailed -> "Search failed"
                track == null -> "No match"
                else -> null
            }
            val error = MaterialTheme.colorScheme.error
            val details = buildAnnotatedString {
                append(match.song.artist)
                if (problem != null) {
                    if (match.song.artist.isNotBlank()) append(" · ")
                    withStyle(SpanStyle(color = error)) { append(problem) }
                }
            }
            if (details.isNotEmpty()) Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (track != null && (track.title != match.song.title || track.artist != match.song.artist)) {
                Text("Matched to ${track.title} · ${track.artist}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (track != null) {
            Checkbox(checked, onCheckedChange = null, enabled = enabled)
        } else {
            FilledTonalButton(onFind, enabled = enabled, contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, hasStartIcon = true)) {
                Icon(painterResource(R.drawable.ic_search), null, Modifier.size(ButtonDefaults.iconSizeFor(ButtonDefaults.ExtraSmallContainerHeight)))
                Text("Find", Modifier.padding(start = 4.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FindSongSheet(model: MuzikViewModel, song: SongQuery, onDismiss: () -> Unit, onPick: (Track) -> Unit) {
    val initial = listOf(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" ")
    var query by rememberSaveable { mutableStateOf(initial) }
    var submitted by rememberSaveable { mutableStateOf(initial) }
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    val results by produceState<Loadable<List<Track>>>(Loadable.Loading, submitted, attempt) {
        value = Loadable.Loading
        value = if (submitted.isBlank()) Loadable.Ready(emptyList()) else model.findSongs(submitted)
    }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismiss, sheetState = sheet) {
        SheetTitle("Find a song")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(200) },
            label = { Text("Song and artist") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submitted = query.trim() }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        when (val state = results) {
            Loadable.Idle, Loadable.Loading -> Loading()
            is Loadable.Failed -> Message(state.message, "Try again") { attempt++ }
            is Loadable.Ready -> if (state.value.isEmpty()) Message("No songs found. Try other words.") else LazyColumn {
                items(state.value, key = { it.id }) { track ->
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Use this song") { onPick(track) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Artwork(track.thumbnail, 56.dp)
                        Column(Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val details = if (track.durationSeconds > 0) "${track.artist} · ${formatTime(track.durationSeconds * 1000)}" else track.artist
                            Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
