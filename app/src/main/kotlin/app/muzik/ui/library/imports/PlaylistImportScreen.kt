@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.library.imports

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import app.kit.ui.TextBone
import app.muzik.R
import app.muzik.data.model.ImportMatch
import app.muzik.data.model.SongQuery
import app.muzik.data.model.Track
import app.muzik.data.transfer.ImportProgress
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.artwork.artworkShape
import app.muzik.ui.components.dialogs.NameDialog
import app.muzik.ui.components.dialogs.SheetTitle
import app.muzik.ui.components.dialogs.inputColors
import app.muzik.ui.components.layout.BONE_WIDTHS
import app.muzik.ui.components.layout.LocalMiniPlayerInset
import app.muzik.ui.components.layout.Message
import app.muzik.ui.components.layout.Screen
import app.muzik.ui.components.layout.SmallTonalButton
import app.muzik.ui.components.layout.TrackSkeleton
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.formatTime
import app.muzik.ui.components.layout.segmentColors
import app.muzik.ui.components.motion.RecedePage
import app.muzik.ui.theme.rowTitle
import kotlinx.coroutines.launch

@Composable
internal fun PlaylistImportScreen(model: MuzikViewModel, onBack: (() -> Unit)?, onSaved: (Long) -> Unit) {
    val state by model.imports.review.collectAsStateWithLifecycle()
    val progress by model.imports.progress.collectAsStateWithLifecycle()
    val saveState by model.imports.saved.collectAsStateWithLifecycle()
    val saving = saveState == Loadable.Loading
    val review = (state as? Loadable.Ready)?.value
    var name by rememberSaveable(review?.name) { mutableStateOf(review?.name.orEmpty().take(100)) }
    var excluded by rememberSaveable(review?.name) { mutableStateOf(arrayListOf<Int>()) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var finding by rememberSaveable { mutableStateOf<Int?>(null) }
    var link by rememberSaveable { mutableStateOf("") }
    val haptics = LocalHapticFeedback.current
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) model.imports.loadCsv(it)
    }
    LaunchedEffect(saveState) {
        (saveState as? Loadable.Ready)?.let {
            model.imports.reset()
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
            model.imports.setMatch(findIndex, track)
            excluded = ArrayList(excluded - findIndex)
            finding = null
        }
    }
    val selected = review?.matches.orEmpty().mapIndexedNotNull { index, match -> match.track?.takeUnless { index in excluded } }
    val chosen = selected.distinctBy { it.id }
    Screen("Import playlist", onBack, actions = {
        if (review != null) {
            if (saving) {
                LoadingIndicator(Modifier.padding(end = 8.dp).size(40.dp))
            } else {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        model.imports.save(name, chosen)
                    },
                    enabled = name.isNotBlank() && chosen.isNotEmpty(),
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.padding(end = 8.dp),
                ) { Text(if (chosen.size == 1) "Save 1 song" else "Save ${chosen.size} songs") }
            }
        }
    }) { modifier ->
        LazyColumn(modifier, contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp + LocalMiniPlayerInset.current)) {
            when (val value = state) {
                Loadable.Idle, is Loadable.Failed -> item {
                    ImportSources(
                        link = link,
                        onLinkChange = { link = it.take(2048) },
                        error = (value as? Loadable.Failed)?.message,
                        onLoad = { if (link.isNotBlank()) model.imports.loadLink(link) },
                        onChooseFile = { csv.launch(arrayOf("text/*", "application/octet-stream")) },
                    )
                }
                Loadable.Loading -> {
                    item { ImportProgressCard(progress, model.imports::reset) }
                    val found = progress?.found.orEmpty()
                    val pending = (progress?.run { total - done } ?: 3).coerceIn(0, 3)
                    val rows = found.size + pending
                    item { if (progress != null) ImportSection("Found so far") else Spacer(Modifier.height(16.dp)) }
                    itemsIndexed(found) { index, track ->
                        SegmentedListItem(
                            shapes = ListItemDefaults.segmentedShapes(index, rows),
                            colors = segmentColors(),
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = ListItemDefaults.SegmentedGap),
                            leadingContent = { Artwork(track.thumbnail, 56.dp) },
                            supportingContent = { Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        ) { Text(track.title, style = MaterialTheme.typography.rowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    if (pending > 0) item(key = "found-loading") { ImportSkeleton(found.size, pending) }
                }
                is Loadable.Ready -> {
                    val matches = value.value.matches
                    val missing = matches.indices.filter { matches[it].track == null }
                    val found = matches.indices.filter { matches[it].track != null }
                    item {
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        name.ifBlank { "Untitled playlist" },
                                        style = MaterialTheme.typography.headlineMediumEmphasized,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.semantics { heading() },
                                    )
                                    Text(
                                        "${found.size} of ${count(matches.size, "song")} found",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                WithTooltip("Rename playlist") {
                                    IconButton({ renaming = true }, enabled = !saving) {
                                        Icon(painterResource(R.drawable.ic_edit), "Rename playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            val notes = listOfNotNull(
                                value.value.notice,
                                "Local playlists keep one copy of each song.".takeIf { selected.size != chosen.size },
                            )
                            notes.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            (saveState as? Loadable.Failed)?.let {
                                Text(it.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            }
                        }
                    }
                    if (missing.isNotEmpty()) {
                        item { ImportSection("No match · ${missing.size}") }
                        itemsIndexed(missing, key = { _, index -> "missing-$index" }) { position, index ->
                            NoMatchRow(matches[index], position, missing.size, !saving) { finding = index }
                        }
                        item {
                            Text(
                                if (missing.size == 1) "Find it yourself, or save the playlist without it." else "Find them yourself, or save the playlist without them.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 8.dp),
                            )
                        }
                    }
                    item {
                        ImportSection("Found · ${found.size}") {
                            TextButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                model.imports.reset()
                            }, enabled = !saving) { Text("Start over") }
                        }
                    }
                    itemsIndexed(found, key = { _, index -> "found-$index" }) { position, index ->
                        FoundRow(matches[index], position, found.size, index !in excluded, !saving) { on ->
                            excluded = if (on) ArrayList(excluded - index) else ArrayList(excluded + index)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportSection(text: String, action: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
        action()
    }
}

@Composable
private fun ImportSources(link: String, onLinkChange: (String) -> Unit, error: String?, onLoad: () -> Unit, onChooseFile: () -> Unit) {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val medium = ButtonDefaults.MediumContainerHeight
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (error != null) {
            Text(
                error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 32.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        SourceCard(MaterialShapes.Clover4Leaf.toShape(), R.drawable.ic_playlist_add, "From a link", "YouTube or a public Spotify playlist") {
            TextField(
                value = link,
                onValueChange = onLinkChange,
                label = { Text("Playlist link") },
                trailingIcon = {
                    TextButton({
                        scope.launch {
                            clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)
                                ?.coerceToText(context)?.toString()?.trim()?.let(onLinkChange)
                        }
                    }, Modifier.padding(end = 4.dp)) { Text("Paste") }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onLoad() }),
                shape = TextFieldDefaults.roundedShape,
                colors = inputColors(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onLoad, modifier = Modifier.fillMaxWidth().heightIn(medium), enabled = link.isNotBlank(), shapes = ButtonDefaults.shapes()) {
                Text("Load playlist", style = ButtonDefaults.textStyleFor(medium))
            }
        }
        SourceCard(MaterialShapes.Cookie4Sided.toShape(), R.drawable.ic_upload, "From a CSV file", "The file needs title and artist columns") {
            FilledTonalButton(
                onChooseFile,
                modifier = Modifier.fillMaxWidth().heightIn(medium),
                shapes = ButtonDefaults.shapes(),
            ) { Text("Choose CSV file", style = ButtonDefaults.textStyleFor(medium)) }
        }
        Row(Modifier.padding(horizontal = 32.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "For Spotify and CSV playlists, Muzik sends each song title and artist to YouTube to find a match.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SourceCard(shape: Shape, icon: Int, title: String, detail: String, content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(color = scheme.surfaceContainer, shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(56.dp).background(scheme.primaryContainer, shape), contentAlignment = Alignment.Center) {
                    Icon(painterResource(icon), null, tint = scheme.onPrimaryContainer)
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.semantics { heading() })
                    Text(detail, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
            content()
        }
    }
}

@Composable
private fun ImportProgressCard(progress: ImportProgress?, onCancel: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LoadingIndicator(Modifier.size(56.dp))
                Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                    Text(if (progress == null) "Loading playlist" else "Finding songs", style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.semantics { heading() })
                    if (progress != null) {
                        Text(
                            listOf("${progress.done} of ${progress.total}", progress.name).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            val track = scheme.primary.copy(alpha = 0.24f)
            if (progress != null && progress.total > 0) {
                LinearWavyProgressIndicator(progress = { progress.done / progress.total.toFloat() }, Modifier.fillMaxWidth().padding(end = 8.dp), color = scheme.primary, trackColor = track)
            } else {
                LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(end = 8.dp), color = scheme.primary, trackColor = track)
            }
            TextButton(onCancel, Modifier.align(Alignment.End)) { Text("Cancel") }
        }
    }
}

@Composable
private fun ImportSkeleton(start: Int, count: Int) {
    Skeleton(stringResource(R.string.loading)) {
        Column {
            repeat(count) { index ->
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(start + index, start + count),
                    colors = segmentColors(),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = ListItemDefaults.SegmentedGap),
                    leadingContent = { Bone(Modifier.size(56.dp), artworkShape(56.dp)) },
                    supportingContent = { TextBone(LocalTextStyle.current, Modifier.fillMaxWidth(0.4f)) },
                ) { TextBone(MaterialTheme.typography.rowTitle, Modifier.fillMaxWidth(BONE_WIDTHS[index])) }
            }
        }
    }
}

@Composable
private fun NoMatchRow(match: ImportMatch, position: Int, count: Int, enabled: Boolean, onFind: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val title = match.song.title.ifBlank { "Missing title" }
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(position, count),
        colors = segmentColors(),
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = ListItemDefaults.SegmentedGap),
        leadingContent = {
            Box(Modifier.size(56.dp).border(2.dp, scheme.outlineVariant, artworkShape(56.dp)), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_music_note), null, tint = scheme.outline)
            }
        },
        supportingContent = {
            Text(
                buildAnnotatedString {
                    append(match.song.artist)
                    if (match.song.artist.isNotBlank()) append(" · ")
                    withStyle(SpanStyle(color = scheme.error)) { append(if (match.searchFailed) "Search failed" else "No match") }
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            if (enabled) SmallTonalButton("Find", R.drawable.ic_search, "Find $title", primary = true, onClick = onFind)
        },
    ) { Text(title, style = MaterialTheme.typography.rowTitle, maxLines = 2, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun FoundRow(match: ImportMatch, position: Int, count: Int, checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val track = match.track ?: return
    val haptics = LocalHapticFeedback.current
    SegmentedListItem(
        checked = checked,
        onCheckedChange = {
            haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onCheckedChange(it)
        },
        enabled = enabled,
        shapes = ListItemDefaults.segmentedShapes(position, count),
        colors = segmentColors(),
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = ListItemDefaults.SegmentedGap),
        leadingContent = { Artwork(track.thumbnail, 56.dp) },
        supportingContent = {
            Column {
                Text(match.song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (track.title != match.song.title || track.artist != match.song.artist) {
                    Text("Matched to ${track.title} · ${track.artist}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        trailingContent = { Checkbox(checked, onCheckedChange = null, enabled = enabled) },
    ) { Text(match.song.title.ifBlank { track.title }, style = MaterialTheme.typography.rowTitle, maxLines = 2, overflow = TextOverflow.Ellipsis) }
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
        value = if (submitted.isBlank()) Loadable.Ready(emptyList()) else model.imports.findSongs(submitted)
    }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    if (sheet.targetValue != SheetValue.Hidden) RecedePage()
    ModalBottomSheet(onDismiss, sheetState = sheet) {
        SheetTitle("Find a song")
        TextField(
            value = query,
            onValueChange = { query = it.take(200) },
            label = { Text("Song and artist") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
            singleLine = true,
            shape = TextFieldDefaults.roundedShape,
            colors = inputColors(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submitted = query.trim() }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        when (val state = results) {
            Loadable.Idle, Loadable.Loading -> TrackSkeleton(6)
            is Loadable.Failed -> Message(state.message, "Try again") { attempt++ }
            is Loadable.Ready -> if (state.value.isEmpty()) Message("No songs found. Try other words.") else LazyColumn {
                items(state.value, key = { it.id }) { track ->
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Use this song") {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onPick(track)
                        }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Artwork(track.thumbnail, 56.dp)
                        Column(Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.rowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
