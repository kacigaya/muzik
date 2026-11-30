package app.muzik.ui

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.zIndex
import androidx.media3.common.Player
import kotlin.math.roundToInt
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.muzik.R
import app.muzik.data.currentLine
import app.muzik.data.formatOffset
import app.muzik.data.romanize
import app.muzik.playback.Sleep
import kotlinx.coroutines.delay

@Composable
fun MiniPlayer(state: PlayerState, model: MuzikViewModel, onOpen: () -> Unit) {
    val track = state.current ?: return
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            if (state.durationMs > 0) {
                LinearProgressIndicator(
                    progress = { (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    drawStopIndicator = {},
                )
            }
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Open player", onClick = onOpen).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Artwork(track.thumbnail, 44.dp)
                Column(Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        state.error ?: track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                PlayPause(state, model)
                IconButton(model::next, enabled = state.hasNext) {
                    Icon(painterResource(R.drawable.ic_skip_next), "Next track")
                }
            }
        }
    }
}

@Composable
private fun PlayPause(state: PlayerState, model: MuzikViewModel, large: Boolean = false) {
    val label = if (state.playing) "Pause" else "Play"
    val icon = painterResource(if (state.playing) R.drawable.ic_pause else R.drawable.ic_play_arrow)
    if (large) {
        FilledIconButton(model::toggle, Modifier.size(72.dp), colors = IconButtonDefaults.filledIconButtonColors()) {
            Icon(icon, label, Modifier.size(36.dp))
        }
    } else {
        IconButton(model::toggle) { Icon(icon, label) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingSheet(model: MuzikViewModel, actions: TrackActions, onDismiss: () -> Unit) {
    val state by model.player.collectAsState()
    val track = state.current ?: return
    var tab by rememberSaveable { mutableIntStateOf(0) }
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        PrimaryTabRow(tab) {
            listOf("Playing", "Lyrics", "Queue").forEachIndexed { index, label ->
                Tab(tab == index, { tab = index }, text = { Text(label) })
            }
        }
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f)) {
            when (tab) {
                0 -> Playing(model, state, actions)
                1 -> LyricsView(model, state)
                else -> QueueView(model, state)
            }
        }
    }
    LaunchedEffect(track.id, tab) { if (tab == 1) model.loadLyrics(track) }
}

@Composable
private fun Playing(model: MuzikViewModel, state: PlayerState, actions: TrackActions) {
    val track = state.current ?: return
    val liked by model.likedIds.collectAsState()
    var dragging by remember { mutableStateOf<Float?>(null) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Artwork(track.thumbnail, 280.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val isLiked = track.id in liked
            IconButton({ actions.onLike(track) }) {
                Icon(
                    painterResource(if (isLiked) R.drawable.ic_favorite else R.drawable.ic_favorite_outline),
                    if (isLiked) "Remove from liked songs" else "Add to liked songs",
                    tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val duration = state.durationMs.coerceAtLeast(1)
        val shown = dragging ?: state.positionMs.toFloat()
        Column {
            Slider(
                value = shown.coerceIn(0f, duration.toFloat()),
                onValueChange = { dragging = it },
                onValueChangeFinished = { dragging?.let { model.seek(it.toLong()) }; dragging = null },
                valueRange = 0f..duration.toFloat(),
                enabled = state.durationMs > 0,
                modifier = Modifier.semantics { stateDescription = "${formatTime(shown.toLong())} of ${formatTime(state.durationMs)}" },
            )
            Row {
                Text(formatTime(shown.toLong()), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Text(if (state.durationMs > 0) formatTime(state.durationMs) else "--:--", style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            RepeatButton(state.repeatMode, model::cycleRepeat)
            IconButton(model::previous) { Icon(painterResource(R.drawable.ic_skip_previous), "Previous track") }
            PlayPause(state, model, large = true)
            IconButton(model::next, enabled = state.hasNext) { Icon(painterResource(R.drawable.ic_skip_next), "Next track") }
            SleepButton(model)
        }
        SleepStatus(model)
        state.error?.let { error ->
            Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            TextButton(model::retry) { Text("Retry") }
        }
    }
}

@Composable
private fun RepeatButton(mode: Int, onClick: () -> Unit) {
    val (icon, label) = when (mode) {
        Player.REPEAT_MODE_ALL -> R.drawable.ic_repeat to "All"
        Player.REPEAT_MODE_ONE -> R.drawable.ic_repeat_one to "One"
        else -> R.drawable.ic_repeat to "Off"
    }
    IconButton(onClick, Modifier.semantics { stateDescription = label }) {
        Icon(
            painterResource(icon),
            "Repeat",
            tint = if (mode == Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        )
    }
}

private val SLEEP_MINUTES = listOf(15, 30, 45, 60)

fun sleepLabel(sleep: Sleep, nowMs: Long): String? = when (sleep) {
    Sleep.Off -> null
    Sleep.EndOfTrack -> "Pauses after this song"
    is Sleep.At -> "Pauses in ${((sleep.elapsedMs - nowMs + 59_999) / 60_000).coerceAtLeast(1)} min"
}

@Composable
private fun SleepButton(model: MuzikViewModel) {
    val sleep by model.sleep.collectAsState()
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }, Modifier.semantics { stateDescription = if (sleep == Sleep.Off) "Off" else "On" }) {
            Icon(
                painterResource(R.drawable.ic_bedtime),
                "Sleep timer",
                tint = if (sleep == Sleep.Off) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            )
        }
        DropdownMenu(open, { open = false }) {
            for (minutes in SLEEP_MINUTES) {
                DropdownMenuItem(
                    { Text(if (minutes == 60) "1 hour" else "$minutes minutes") },
                    { open = false; model.setSleep(Sleep.At(SystemClock.elapsedRealtime() + minutes * 60_000L)) },
                )
            }
            DropdownMenuItem({ Text("End of song") }, { open = false; model.setSleep(Sleep.EndOfTrack) })
            if (sleep != Sleep.Off) DropdownMenuItem({ Text("Turn off timer") }, { open = false; model.setSleep(Sleep.Off) })
        }
    }
}

@Composable
private fun SleepStatus(model: MuzikViewModel) {
    val sleep by model.sleep.collectAsState()
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(sleep) {
        while (sleep is Sleep.At) {
            now = SystemClock.elapsedRealtime()
            delay(1_000)
        }
    }
    sleepLabel(sleep, now)?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
}

@Composable
private fun LyricsView(model: MuzikViewModel, state: PlayerState) {
    val lyrics by model.lyrics.collectAsState()
    val offset by model.lyricsOffset.collectAsState()
    when (val current = lyrics) {
        Loadable.Idle, Loadable.Loading -> Loading()
        is Loadable.Failed -> Message("Could not load lyrics.", "Try again") { state.current?.let(model::loadLyrics) }
        is Loadable.Ready -> {
            val value = current.value ?: return Message("No lyrics found for this song.")
            if (!value.synced) {
                val text = remember(value) { value.text.lines().joinToString("\n") { line -> romanize(line)?.let { "$line\n$it" } ?: line } }
                Text(text, Modifier.verticalScroll(rememberScrollState()).padding(24.dp), style = MaterialTheme.typography.bodyLarge)
                return
            }
            val romanized = remember(value) { value.lines.map { romanize(it.text) } }
            val active = currentLine(value.lines, state.positionMs - offset)
            val list = rememberLazyListState()
            LaunchedEffect(active) { if (active > 2) list.animateScrollToItem(active - 2) }
            Column {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatOffset(offset), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 2)
                    TextButton({ model.shiftLyrics(-500) }) { Text("Earlier") }
                    TextButton({ model.shiftLyrics(500) }) { Text("Later") }
                    TextButton(model::resetLyricsOffset, enabled = offset != 0L) { Text("Reset") }
                }
                LazyColumn(state = list, modifier = Modifier.padding(horizontal = 24.dp)) {
                    itemsIndexed(value.lines) { index, line ->
                        Column(
                            Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Play from this line") { model.seek((line.timeMs + offset).coerceAtLeast(0)) }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(
                                line.text.ifBlank { "♪" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (index == active) FontWeight.Bold else FontWeight.Normal,
                                color = if (index == active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            romanized[index]?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueView(model: MuzikViewModel, state: PlayerState) {
    var dragged by remember { mutableStateOf<Int?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${state.queue.size} in queue", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            TextButton(model::clearQueue) { Text("Clear queue") }
        }
        LazyColumn {
            itemsIndexed(state.queue, key = { index, track -> "$index-${track.id}" }) { index, track ->
                val playing = index == state.index
                val moving = dragged == index
                ListItem(
                    headlineContent = {
                        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    },
                    supportingContent = { Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingContent = { Artwork(track.thumbnail, 40.dp) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!playing) IconButton({ model.removeFromQueue(index) }) { Icon(painterResource(R.drawable.ic_close), "Remove ${track.title} from queue") }
                            Icon(painterResource(R.drawable.ic_drag_handle), null, Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = if (moving) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent),
                    shadowElevation = if (moving) 6.dp else 0.dp,
                    modifier = Modifier
                        .pointerInput(index, state.queue.size) {
                            val count = state.queue.size
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    dragged = index
                                    offset = 0f
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    offset += amount.y
                                },
                                onDragEnd = {
                                    model.moveInQueue(index, queueTarget(index, offset, size.height, count))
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
                        .graphicsLayer { translationY = if (moving) offset else 0f }
                        .semantics {
                            customActions = listOfNotNull(
                                if (index > 0) CustomAccessibilityAction("Move up") { model.moveInQueue(index, index - 1); true } else null,
                                if (index < state.queue.lastIndex) CustomAccessibilityAction("Move down") { model.moveInQueue(index, index + 1); true } else null,
                            )
                        }
                        .clickable(role = Role.Button, onClickLabel = "Play") { model.select(index) },
                )
            }
        }
    }
}

fun queueTarget(from: Int, offset: Float, itemSize: Int, count: Int): Int =
    (from + (offset / itemSize.coerceAtLeast(1)).roundToInt()).coerceIn(0, count - 1)
