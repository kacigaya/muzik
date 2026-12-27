@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.library

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.ui.ActionSheet
import app.muzik.R
import app.muzik.data.model.PlaySource
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.PlaylistCover
import app.muzik.ui.components.dialogs.ConfirmDialog
import app.muzik.ui.components.dialogs.NameDialog
import app.muzik.ui.components.dialogs.sheetAction
import app.muzik.ui.components.layout.Message
import app.muzik.ui.components.layout.PAGE
import app.muzik.ui.components.layout.PageHeader
import app.muzik.ui.components.layout.Screen
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.lengthLabel
import app.muzik.ui.components.layout.listPadding
import app.muzik.ui.components.motion.RecedePage
import app.muzik.ui.components.tracks.PlayButtons
import app.muzik.ui.components.tracks.PlayExtra
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.components.tracks.tracks

@Composable
internal fun PlaylistScreen(model: MuzikViewModel, id: Long, actions: TrackActions, onBack: (() -> Unit)?, notify: (String) -> Unit, onDeleted: () -> Unit) {
    val tracks by remember(id) { model.playlistTracks(id) }.collectAsStateWithLifecycle(emptyList())
    val playlists by model.playlists.collectAsStateWithLifecycle()
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val name = playlists.find { it.id == id }?.name ?: "Playlist"
    var menu by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    if (editing) {
        PlaylistEditor(name, tracks, onCancel = { editing = false }) { newName, newTracks ->
            model.savePlaylist(id, newName, newTracks)
            editing = false
        }
        return
    }
    Screen("", onBack) { modifier ->
        LazyVerticalGrid(PAGE, modifier, contentPadding = listPadding()) {
            full("header") {
                PageHeader(name, listOfNotNull(count(tracks.size, "song"), lengthLabel(tracks)).joinToString(" · ")) { PlaylistCover(tracks, 240.dp) }
            }
            full("actions") {
                PlayButtons(
                    onPlay = { model.play(tracks, source = PlaySource.LIBRARY) },
                    onShuffle = { model.play(tracks.shuffled(), source = PlaySource.LIBRARY) },
                    enabled = tracks.isNotEmpty(),
                ) {
                    PlayExtra(R.drawable.ic_more_vert, "More for $name", menu = true) { menu = true }
                }
            }
            if (tracks.isEmpty()) full("empty") { Message("Add songs from search with the menu on each song.") }
            tracks(
                model, tracks, liked, downloads, player.current?.id, !player.playing, actions, "playlist", PlaySource.LIBRARY,
                onRemove = { model.removeFromPlaylist(id, it) }, removeLabel = "Remove from playlist",
            )
        }
    }
    if (menu) {
        RecedePage()
        ActionSheet(
            name,
            listOf(
                sheetAction("Rename", R.drawable.ic_edit) { renaming = true },
                sheetAction("Edit playlist", R.drawable.ic_drag_handle) { editing = true },
                sheetAction("Download all", R.drawable.ic_download, enabled = tracks.isNotEmpty()) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    model.download(tracks)
                },
                sheetAction("Delete playlist", R.drawable.ic_delete, destructive = true) { deleting = true },
            ),
            onDismiss = { menu = false },
            summary = listOfNotNull(count(tracks.size, "song"), lengthLabel(tracks)).joinToString(" · "),
            icon = painterResource(R.drawable.ic_queue_music),
            primary = listOf(sheetAction("Play next", R.drawable.ic_queue_play_next, enabled = tracks.isNotEmpty()) {
                model.playNext(tracks)
                notify("$name plays next")
            }),
        )
    }
    if (renaming) NameDialog("Rename playlist", name, "Save", { renaming = false }) {
        model.renamePlaylist(id, it)
        renaming = false
    }
    if (deleting) {
        ConfirmDialog("Delete \"$name\"?", "The songs stay in your liked songs and downloads.", "Delete", { deleting = false }) {
            deleting = false
            model.deletePlaylist(id)
            onDeleted()
        }
    }
}
