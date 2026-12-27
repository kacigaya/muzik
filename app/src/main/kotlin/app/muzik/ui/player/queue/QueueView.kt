@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.player.queue

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.muzik.R
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.PlayerState
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.artwork.artworkShape
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.fadeEdges
import app.muzik.ui.components.layout.lengthLabel
import app.muzik.ui.components.layout.queueShift
import app.muzik.ui.components.layout.queueTarget
import app.muzik.ui.components.motion.thresholdHaptics
import app.muzik.ui.theme.rowTitle

@Composable
internal fun QueueView(model: MuzikViewModel, state: PlayerState) {
    var dragged by remember(state.queue) { mutableStateOf<Int?>(null) }
    var offset by remember(state.queue) { mutableFloatStateOf(0f) }
    var target by remember(state.queue) { mutableIntStateOf(0) }
    var rowHeight by remember { mutableIntStateOf(0) }
    var history by rememberSaveable { mutableStateOf(false) }
    val current = state.index
    val enabled by model.playback.autoplay.collectAsStateWithLifecycle()
    val online by model.online.collectAsStateWithLifecycle()
    val suggestions by model.playback.suggestions.collectAsStateWithLifecycle()
    val upNext = state.queue.drop(current + 1)
    val first = current + 1
    val haptics = LocalHapticFeedback.current
    LazyColumn(Modifier.fillMaxSize().fadeEdges(), contentPadding = PaddingValues(vertical = 16.dp)) {
        if (current > 0) {
            item(key = "history") { HistoryRow(current, history) { history = !history } }
            if (history) {
                itemsIndexed(state.queue.take(current), key = { index, track -> "$index-${track.id}" }) { index, track ->
                    QueueRow(model, track, index, played = true)
                }
            }
        }
        item(key = "label-next") {
            QueueLabel(listOfNotNull("Up next", count(upNext.size, "song").takeIf { upNext.isNotEmpty() }, lengthLabel(upNext)).joinToString(" · ")) {
                if (upNext.isNotEmpty()) TextButton({
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    model.clearUpNext()
                }) { Text("Clear", color = MaterialTheme.colorScheme.primary) }
            }
        }
        if (upNext.isEmpty()) {
            item(key = "empty") {
                Text(
                    "Add songs with the menu on each song, or swipe a song to the right.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalContentColor.current.copy(alpha = 0.75f),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        }
        itemsIndexed(upNext, key = { local, track -> "${first + local}-${track.id}" }) { local, track ->
            val index = first + local
            val moving = dragged == index
            val shift = animateFloatAsState(
                dragged?.let { queueShift(local, it - first, target) * rowHeight } ?: 0f,
                MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "queue shift",
            )
            QueueRow(
                model, track, index, played = false, moving = moving,
                modifier = Modifier
                    .pointerInput(index, state.queue) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                rowHeight = size.height
                                target = local
                                offset = 0f
                                dragged = index
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                offset += amount.y
                                val next = queueTarget(local, offset, size.height, upNext.size)
                                if (next != target) {
                                    target = next
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                }
                            },
                            onDragEnd = {
                                haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                val moved = upNext.toMutableList().apply { add(target, removeAt(local)) }
                                if (moved == upNext || model.moveInQueue(index, first + target) == null) {
                                    dragged = null
                                    offset = 0f
                                }
                            },
                            onDragCancel = {
                                dragged = null
                                offset = 0f
                            },
                        )
                    }
                    .zIndex(if (moving) 1f else 0f)
                    .graphicsLayer {
                        translationY = if (moving) offset else shift.value
                    }
                    .semantics {
                        customActions = listOfNotNull(
                            if (local > 0) CustomAccessibilityAction("Move up") {
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                model.moveInQueue(index, index - 1)
                                true
                            } else null,
                            if (local < upNext.lastIndex) CustomAccessibilityAction("Move down") {
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                model.moveInQueue(index, index + 1)
                                true
                            } else null,
                            CustomAccessibilityAction("Remove from queue") {
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                model.removeFromQueue(index)
                                true
                            },
                        )
                    },
            )
        }
        item(key = "autoplay") {
            ListItem(
                headlineContent = { Text("Autoplay") },
                supportingContent = {
                    Text(when {
                        !enabled -> "Stop after the last song"
                        !online -> "Waits for a connection"
                        suggestions?.isEmpty() == true -> "No more similar songs"
                        else -> "Songs like ${state.queue.lastOrNull()?.title.orEmpty()}"
                    }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                trailingContent = {
                    Switch(enabled, { checked ->
                        haptics.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                        model.playback.setAutoplay(checked)
                    }, Modifier.semantics { contentDescription = "Autoplay" })
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        if (enabled && online) {
            itemsIndexed(suggestions.orEmpty(), key = { _, song -> "radio-${song.id}" }) { _, song ->
                ListItem(
                    headlineContent = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle) },
                    supportingContent = { Text(song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingContent = { Artwork(song.thumbnail, 48.dp) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.padding(horizontal = 8.dp).clickable(role = Role.Button, onClickLabel = "Play next") {
                        model.playNext(song, PlaySource.RADIO)
                        model.next()
                    },
                )
            }
        }
    }
}

@Composable
private fun QueueLabel(text: String, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 24.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f).semantics { heading() })
        action()
    }
}

@Composable
private fun HistoryRow(songs: Int, open: Boolean, onToggle: () -> Unit) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val haptics = LocalHapticFeedback.current
    ListItem(
        headlineContent = { Text("History · ${count(songs, "song")}", style = MaterialTheme.typography.labelLarge) },
        leadingContent = { Icon(painterResource(R.drawable.ic_history), null) },
        trailingContent = { Text(if (open) "Hide" else "Show", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent, headlineColor = content, leadingIconColor = content),
        modifier = Modifier.padding(horizontal = 8.dp).clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClickLabel = if (open) "Hide played songs" else "Show played songs") {
                haptics.performHapticFeedback(if (open) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onToggle()
            }
            .semantics { stateDescription = if (open) "Expanded" else "Collapsed" },
    )
}

@Composable
private fun QueueRow(
    model: MuzikViewModel,
    track: Track,
    index: Int,
    played: Boolean,
    modifier: Modifier = Modifier,
    moving: Boolean = false,
) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer.let { if (played) it.copy(alpha = 0.5f) else it }
    val lift = animateFloatAsState(if (moving) 1f else 0f, spring(0.85f, 600f), label = "cover lift")
    val row: @Composable (Boolean) -> Unit = { lifted ->
        ListItem(
            headlineContent = {
                Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle)
            },
            supportingContent = { Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingContent = {
                Artwork(
                    track.thumbnail,
                    48.dp,
                    Modifier.alpha(if (played) 0.5f else 1f).graphicsLayer {
                        scaleX = 1f + 0.06f * lift.value
                        scaleY = scaleX
                        shape = artworkShape(48.dp)
                        shadowElevation = 8.dp.toPx() * lift.value.coerceAtLeast(0f)
                    },
                )
            },
            trailingContent = { if (!played) Icon(painterResource(R.drawable.ic_drag_handle), null, Modifier.padding(12.dp)) },
            colors = ListItemDefaults.colors(
                containerColor = when {
                    lifted -> MaterialTheme.colorScheme.surfaceContainerHighest
                    else -> Color.Transparent
                },
                headlineColor = content,
                supportingColor = content.copy(alpha = content.alpha * 0.8f),
                trailingIconColor = content,
            ),
            modifier = Modifier.clickable(role = Role.Button, onClickLabel = "Play") { model.select(index) },
        )
    }
    val swipe = rememberSwipeToDismissBoxState()
    val haptics = LocalHapticFeedback.current
    SwipeToDismissBox(
        swipe,
        backgroundContent = {
            if (swipe.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 24.dp), contentAlignment = Alignment.CenterEnd) {
                    Icon(painterResource(R.drawable.ic_delete), null, tint = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        },
        modifier = modifier.padding(horizontal = 8.dp).then(if (swipe.dismissDirection != SwipeToDismissBoxValue.Settled) Modifier.clip(RoundedCornerShape(16.dp)) else Modifier)
            .thresholdHaptics { swipe.targetValue != SwipeToDismissBoxValue.Settled },
        enableDismissFromStartToEnd = false,
        onDismiss = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            model.removeFromQueue(index)
        },
    ) { row(swipe.dismissDirection != SwipeToDismissBoxValue.Settled) }
}
