@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.library

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.muzik.R
import app.muzik.data.model.Track
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.dialogs.ConfirmDialog
import app.muzik.ui.components.dialogs.NameDialog
import app.muzik.ui.components.layout.Screen
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.listPadding
import app.muzik.ui.components.layout.queueTarget
import app.muzik.ui.components.layout.segmentShape
import app.muzik.ui.theme.rowTitle

@Composable
internal fun PlaylistEditor(name: String, tracks: List<Track>, onCancel: () -> Unit, onSave: (String, List<Track>) -> Unit) {
    var draftName by rememberSaveable { mutableStateOf(name) }
    val draft = rememberSaveable(
        saver = listSaver(save = { list -> list.map { it.id } }, restore = { ids -> ids.mapNotNull { id -> tracks.find { it.id == id } }.toMutableStateList() }),
    ) { tracks.toMutableStateList() }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var dragged by remember { mutableStateOf<Int?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val back = rememberNavigationEventState(NavigationEventInfo.None)
    var discarding by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val leave = { if (draftName != name || draft.map { it.id } != tracks.map { it.id }) discarding = true else onCancel() }
    NavigationBackHandler(back, isBackEnabled = true, onBackCompleted = leave)
    Screen(
        "Edit playlist",
        null,
        leading = { WithTooltip("Cancel", below = true) { IconButton(leave) { Icon(painterResource(R.drawable.ic_close), "Cancel") } } },
        actions = {
            Button({
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onSave(draftName, draft.toList())
            }, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(end = 8.dp)) { Text("Done") }
        },
    ) { modifier ->
        LazyColumn(modifier, contentPadding = listPadding()) {
            item(key = "name") {
                Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        draftName,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                    )
                    WithTooltip("Rename playlist") {
                        IconButton({ renaming = true }) {
                            Icon(painterResource(R.drawable.ic_edit), "Rename playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item(key = "count") {
                Text(
                    count(draft.size, "song"),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
                )
            }
            itemsIndexed(draft, key = { _, track -> track.id }) { index, track ->
                val moving = dragged == index
                ListItem(
                    headlineContent = { Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle) },
                    supportingContent = { Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WithTooltip("Remove song") {
                                IconButton({
                                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                    draft.removeAt(index)
                                }) {
                                    Icon(painterResource(R.drawable.ic_remove), "Remove ${track.title}", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Artwork(track.thumbnail, 48.dp)
                        }
                    },
                    trailingContent = { Icon(painterResource(R.drawable.ic_drag_handle), null) },
                    colors = ListItemDefaults.colors(
                        containerColor = if (moving) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    modifier = Modifier
                        .padding(start = 16.dp, end = 16.dp, bottom = 2.dp)
                        .pointerInput(index, draft.size) {
                            var slot = index
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    dragged = index
                                    offset = 0f
                                    slot = index
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    offset += amount.y
                                    val next = queueTarget(index, offset, size.height, draft.size)
                                    if (next != slot) {
                                        slot = next
                                        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    }
                                },
                                onDragEnd = {
                                    haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                    draft.add(queueTarget(index, offset, size.height, draft.size), draft.removeAt(index))
                                    dragged = null
                                    offset = 0f
                                },
                                onDragCancel = {
                                    dragged = null
                                    offset = 0f
                                },
                            )
                        }
                        .zIndex(if (moving) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (moving) offset else 0f
                            shadowElevation = if (moving) 8.dp.toPx() else 0f
                            shape = if (moving) RoundedCornerShape(24.dp) else segmentShape(index, draft.size)
                            clip = true
                        }
                        .semantics {
                            customActions = listOfNotNull(
                                if (index > 0) CustomAccessibilityAction("Move up") {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    draft.add(index - 1, draft.removeAt(index))
                                    true
                                } else null,
                                if (index < draft.lastIndex) CustomAccessibilityAction("Move down") {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    draft.add(index + 1, draft.removeAt(index))
                                    true
                                } else null,
                            )
                        },
                )
            }
            item(key = "hint") {
                Text(
                    if (draft.isEmpty()) "This playlist will have no songs." else "Hold a song and drag it to a new place.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }
    }
    if (renaming) NameDialog("Playlist name", draftName, "Save", { renaming = false }) {
        draftName = it.trim().take(100)
        renaming = false
    }
    if (discarding) {
        ConfirmDialog("Discard changes?", "Your changes to $name are not saved.", "Discard", { discarding = false }, cancel = "Keep editing") {
            discarding = false
            onCancel()
        }
    }
}
