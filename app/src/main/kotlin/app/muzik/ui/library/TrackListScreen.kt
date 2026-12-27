@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.library

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.ui.ActionSheet
import app.muzik.R
import app.muzik.data.model.Artist
import app.muzik.data.model.DownloadState
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.dialogs.ConfirmDialog
import app.muzik.ui.components.dialogs.sheetAction
import app.muzik.ui.components.layout.Message
import app.muzik.ui.components.layout.PAGE
import app.muzik.ui.components.layout.PageHeader
import app.muzik.ui.components.layout.Screen
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.lengthLabel
import app.muzik.ui.components.layout.listPadding
import app.muzik.ui.components.layout.sectionTitle
import app.muzik.ui.components.motion.RecedePage
import app.muzik.ui.components.tracks.DownloadBar
import app.muzik.ui.components.tracks.LocalDownloadInfo
import app.muzik.ui.components.tracks.PlayButtons
import app.muzik.ui.components.tracks.PlayExtra
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.components.tracks.tracks

private enum class SongSort(val label: String) { Added("Recently added"), Title("Title"), Artist("Artist") }

private fun List<Track>.sortedBy(sort: SongSort): List<Track> = when (sort) {
    SongSort.Added -> this
    SongSort.Title -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    SongSort.Artist -> sortedWith(compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title })
}

@Composable
internal fun TrackListScreen(
    model: MuzikViewModel,
    title: String,
    tracks: List<Track>,
    actions: TrackActions,
    onBack: (() -> Unit)?,
    empty: String,
    downloads: Boolean = false,
) {
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val states by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val queue by model.downloadQueue.collectAsStateWithLifecycle()
    val info by LocalDownloadInfo.current
    val haptics = LocalHapticFeedback.current
    val busy = if (downloads) queue.filter { states[it.id] == DownloadState.QUEUED } else emptyList()
    val failed = if (downloads) queue.filter { states[it.id] == DownloadState.FAILED } else emptyList()
    var sort by rememberSaveable { mutableStateOf(SongSort.Added) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf(false) }
    val sorted = remember(tracks, sort) { tracks.sortedBy(sort) }
    val context = LocalContext.current
    val bytes by produceState(0L, tracks, downloads) { value = if (downloads) model.downloadBytes(tracks) else 0L }
    val scheme = MaterialTheme.colorScheme
    Screen("", onBack) { modifier ->
        LazyVerticalGrid(PAGE, modifier, contentPadding = listPadding()) {
            full("header") {
                val size = if (bytes > 0) "${Formatter.formatShortFileSize(context, bytes)} on this phone" else null
                PageHeader(title, listOfNotNull(count(tracks.size, "song"), if (downloads) size else lengthLabel(tracks)).joinToString(" · ")) {
                    val (shape, icon, colors) = if (downloads) {
                        Triple(MaterialShapes.Cookie4Sided, R.drawable.ic_download_done, scheme.secondaryContainer to scheme.onSecondaryContainer)
                    } else {
                        Triple(MaterialShapes.Sunny, R.drawable.ic_favorite, scheme.tertiaryContainer to scheme.onTertiaryContainer)
                    }
                    Box(Modifier.size(160.dp).background(colors.first, shape.toShape()), contentAlignment = Alignment.Center) {
                        Icon(painterResource(icon), null, Modifier.size(64.dp), tint = colors.second)
                    }
                }
            }
            if (tracks.isEmpty() && busy.isEmpty() && failed.isEmpty()) full("empty") { Message(empty) } else {
                if (tracks.isNotEmpty()) full("actions") {
                    PlayButtons(onPlay = { model.play(sorted, source = PlaySource.LIBRARY) }, onShuffle = { model.play(sorted.shuffled(), source = PlaySource.LIBRARY) }) {
                        if (downloads) PlayExtra(R.drawable.ic_more_vert, "More for downloads", menu = true) { menu = true }
                    }
                }
                if (busy.isNotEmpty()) {
                    sectionTitle("In progress")
                    full("download-bar") { DownloadBar(info, "Downloads") }
                    tracks(model, busy, liked, states, player.current?.id, !player.playing, actions, "busy", PlaySource.LIBRARY)
                }
                if (failed.isNotEmpty()) {
                    full("failed-title") {
                        Row(
                            Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Couldn’t download",
                                Modifier.weight(1f).semantics { heading() },
                                style = MaterialTheme.typography.headlineMediumEmphasized,
                            )
                            FilledTonalButton({
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                model.download(failed)
                            }, shapes = ButtonDefaults.shapes()) { Text("Retry all") }
                        }
                    }
                    tracks(model, failed, liked, states, player.current?.id, !player.playing, actions, "failed", PlaySource.LIBRARY)
                }
                if (tracks.isEmpty()) return@LazyVerticalGrid
                if (busy.isNotEmpty() || failed.isNotEmpty()) sectionTitle("Downloaded")
                full("sort") { SortButtons(sort) { sort = it } }
                tracks(model, sorted, liked, states, player.current?.id, !player.playing, actions, "list", PlaySource.LIBRARY)
            }
        }
    }
    if (menu) {
        RecedePage()
        ActionSheet(
            title,
            listOf(sheetAction("Remove all downloads", R.drawable.ic_delete, destructive = true) { removing = true }),
            onDismiss = { menu = false },
            summary = count(tracks.size, "song"),
            icon = painterResource(R.drawable.ic_download_done),
        )
    }
    if (removing) {
        ConfirmDialog(
            "Remove all downloads?",
            "This deletes ${count(tracks.size, "song")} from this phone. They stay in your liked songs and playlists.",
            "Remove",
            { removing = false },
        ) {
            removing = false
            model.removeDownloads(tracks)
        }
    }
}

@Composable
private fun SortButtons(sort: SongSort, onSort: (SongSort) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        SongSort.entries.forEachIndexed { index, option ->
            ToggleButton(
                checked = option == sort,
                onCheckedChange = {
                    if (option != sort) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSort(option)
                },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    SongSort.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = ButtonDefaults.SmallContentPadding,
                modifier = Modifier.heightIn(min = 40.dp),
            ) { Text(option.label, maxLines = 1) }
        }
    }
}
