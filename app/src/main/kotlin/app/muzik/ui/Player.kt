package app.muzik.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.lerp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.muzik.R
import app.muzik.data.currentLine
import app.muzik.data.formatOffset
import app.muzik.data.romanize
import app.muzik.playback.Sleep
import kotlinx.coroutines.delay

val MINI_PLAYER_HEIGHT = 64.dp

@Composable
fun PlayerSheet(model: MuzikViewModel, actions: TrackActions, slot: Rect, open: Boolean, onOpenChange: (Boolean) -> Unit) {
    val state by model.player.collectAsState()
    if (state.current == null) return
    val scope = rememberCoroutineScope()
    val spring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val progress = remember { Animatable(if (open) 1f else 0f) }
    val range = slot.top.coerceAtLeast(1f)
    fun moveBy(delta: Float) {
        val next = (progress.value - delta / range).coerceIn(0f, 1f)
        scope.launch(start = CoroutineStart.UNDISPATCHED) { progress.snapTo(next) }
        if (next == 0f || next == 1f) onOpenChange(next == 1f)
    }
    fun settle(velocity: Float) {
        val target = sheetTarget(progress.value, velocity / range)
        scope.launch { progress.animateTo(target, spring, initialVelocity = -velocity / range) }
        onOpenChange(target == 1f)
    }
    LaunchedEffect(open) {
        val target = if (open) 1f else 0f
        if (progress.targetValue != target) progress.animateTo(target, spring)
    }
    val back = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        back,
        isBackEnabled = open,
        onBackCancelled = { scope.launch { progress.animateTo(1f, spring) } },
        onBackCompleted = { onOpenChange(false) },
    )
    LaunchedEffect(back) {
        snapshotFlow { (back.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent?.progress }
            .collect { swipe -> if (swipe != null) progress.snapTo(1f - swipe * 0.15f) }
    }
    val scroll = remember(range) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f || progress.value >= 1f) return Offset.Zero
                moveBy(available.y)
                return Offset(0f, available.y)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                moveBy(available.y)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (progress.value <= 0f || progress.value >= 1f) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }
    val colors = MaterialTheme.colorScheme
    val showMini by remember { derivedStateOf { progress.value < 0.25f } }
    val showFull by remember { derivedStateOf { progress.value > 0f } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val full = Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        Box(
            Modifier
                .layout { measurable, _ ->
                    val bounds = lerp(slot, full, progress.value.coerceIn(0f, 1f))
                    val width = bounds.width.roundToInt()
                    val height = bounds.height.roundToInt()
                    val placeable = measurable.measure(Constraints.fixed(width, height))
                    layout(width, height) { placeable.place(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                }
                .graphicsLayer {
                    shape = RoundedCornerShape(lerp(20.dp, 0.dp, progress.value.coerceIn(0f, 1f)))
                    clip = true
                }
                .drawBehind { drawRect(lerp(colors.surfaceContainerHigh, colors.primaryContainer, progress.value.coerceIn(0f, 1f))) }
                .nestedScroll(scroll)
                .draggable(rememberDraggableState(::moveBy), Orientation.Vertical, onDragStopped = { settle(it) }),
        ) {
            if (showFull) {
                FullPlayer(
                    model, actions, state, onClose = { onOpenChange(false) },
                    Modifier
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(Constraints.fixed(full.width.roundToInt(), full.height.roundToInt()))
                            layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                        }
                        .graphicsLayer { alpha = ((progress.value - 0.15f) / 0.6f).coerceIn(0f, 1f) },
                )
            }
            if (showMini) {
                MiniPlayer(state, model, onOpen = { onOpenChange(true) }, Modifier.graphicsLayer { alpha = (1f - progress.value * 4f).coerceIn(0f, 1f) })
            }
        }
    }
}

fun sheetTarget(progress: Float, velocity: Float): Float = when {
    velocity < -0.4f -> 1f
    velocity > 0.4f -> 0f
    progress > 0.5f -> 1f
    else -> 0f
}

@Composable
private fun MiniPlayer(state: PlayerState, model: MuzikViewModel, onOpen: () -> Unit, modifier: Modifier) {
    val track = state.current ?: return
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Row(
            modifier.fillMaxWidth().height(MINI_PLAYER_HEIGHT)
                .clickable(role = Role.Button, onClickLabel = "Open player", onClick = onOpen)
                .padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Artwork(track.thumbnail, 48.dp)
            Column(Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    state.error ?: track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (state.durationMs > 0) {
                    CircularProgressIndicator(
                        progress = { (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxSize(),
                        strokeWidth = 3.dp,
                        trackColor = MaterialTheme.colorScheme.secondaryContainer,
                        gapSize = 0.dp,
                    )
                }
                PlayPause(state, model, Modifier.size(36.dp), iconSize = 20.dp, playingCorner = 12.dp)
            }
            IconButton(model::next, enabled = state.hasNext) {
                Icon(painterResource(R.drawable.ic_skip_next), "Next track")
            }
        }
    }
}

@Composable
private fun PlayPause(state: PlayerState, model: MuzikViewModel, modifier: Modifier, iconSize: Dp, playingCorner: Dp) {
    val corner by animateDpAsState(if (state.playing) playingCorner else 48.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "play shape")
    FilledIconButton(model::toggle, modifier, shape = RoundedCornerShape(corner)) {
        Icon(
            painterResource(if (state.playing) R.drawable.ic_pause else R.drawable.ic_play_arrow),
            if (state.playing) "Pause" else "Play",
            Modifier.size(iconSize),
        )
    }
}

@Composable
private fun FullPlayer(model: MuzikViewModel, actions: TrackActions, state: PlayerState, onClose: () -> Unit, modifier: Modifier) {
    val track = state.current ?: return
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocus.requestFocus() }
    CompositionLocalProvider(LocalContentColor provides onContainer) {
        Box(modifier.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                    IconButton(onClose, Modifier.align(Alignment.CenterStart).focusRequester(closeFocus)) { Icon(painterResource(R.drawable.ic_expand_more), "Close player") }
                    Box(Modifier.align(Alignment.Center).size(32.dp, 4.dp).background(onContainer.copy(alpha = 0.4f), CircleShape))
                }
                val labels = listOf("Playing", "Lyrics", "Queue")
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    labels.forEachIndexed { index, label ->
                        ToggleButton(
                            checked = tab == index,
                            onCheckedChange = { tab = index },
                            shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                labels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            colors = ToggleButtonDefaults.colors(
                                containerColor = onContainer.copy(alpha = 0.12f),
                                contentColor = onContainer,
                            ),
                            modifier = Modifier.weight(1f).semantics { role = Role.Tab },
                        ) { Text(label) }
                    }
                }
                Column(Modifier.fillMaxWidth().weight(1f)) {
                    when (tab) {
                        0 -> Playing(model, state, actions)
                        1 -> LyricsView(model, state)
                        else -> QueueView(model, state)
                    }
                }
            }
        }
    }
    LaunchedEffect(track.id, tab) { if (tab == 1) model.loadLyrics(track) }
}

@Composable
private fun Playing(model: MuzikViewModel, state: PlayerState, actions: TrackActions) {
    val track = state.current ?: return
    val liked by model.likedIds.collectAsState()
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val tint = onContainer.copy(alpha = 0.12f)
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BoxWithConstraints { Artwork(track.thumbnail, minOf(320.dp, maxWidth)) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodyLarge, color = onContainer.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val isLiked = track.id in liked
            val likeCorner by animateDpAsState(if (isLiked) 16.dp else 24.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "like shape")
            FilledIconButton(
                { actions.onLike(track) },
                Modifier.size(48.dp),
                shape = RoundedCornerShape(likeCorner),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isLiked) MaterialTheme.colorScheme.tertiaryContainer else tint,
                    contentColor = if (isLiked) MaterialTheme.colorScheme.onTertiaryContainer else onContainer,
                ),
            ) {
                Icon(
                    painterResource(if (isLiked) R.drawable.ic_favorite else R.drawable.ic_favorite_outline),
                    if (isLiked) "Remove from liked songs" else "Add to liked songs",
                )
            }
        }
        val duration = state.durationMs.coerceAtLeast(1)
        val slider = remember(duration) { SliderState(state.positionMs.toFloat().coerceIn(0f, duration.toFloat()), 0, 0f..duration.toFloat()) }
        LaunchedEffect(slider, state.positionMs) { if (!slider.isDragging) slider.value = state.positionMs.toFloat() }
        val shown = slider.value
        Column {
            Slider(
                state = slider,
                onValueChange = { slider.value = it },
                onValueChangeFinished = { model.seek(slider.value.toLong()) },
                enabled = state.durationMs > 0,
                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary),
                track = {
                    LinearWavyProgressIndicator(
                        progress = { slider.coercedValueAsFraction },
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = onContainer.copy(alpha = 0.22f),
                        amplitude = { if (state.playing) 1f else 0f },
                    )
                },
                modifier = Modifier.semantics { stateDescription = "${formatTime(shown.toLong())} of ${formatTime(state.durationMs)}" },
            )
            Row {
                Text(formatTime(shown.toLong()), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Text(if (state.durationMs > 0) formatTime(state.durationMs) else "--:--", style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val side = IconButtonDefaults.filledIconButtonColors(containerColor = tint, contentColor = onContainer)
            FilledIconButton(model::previous, Modifier.size(72.dp, 96.dp), shape = RoundedCornerShape(36.dp), colors = side) {
                Icon(painterResource(R.drawable.ic_skip_previous), "Previous track", Modifier.size(32.dp))
            }
            PlayPause(state, model, Modifier.size(144.dp, 96.dp), iconSize = 40.dp, playingCorner = 28.dp)
            FilledIconButton(model::next, Modifier.size(72.dp, 96.dp), enabled = state.hasNext, shape = RoundedCornerShape(36.dp), colors = side) {
                Icon(painterResource(R.drawable.ic_skip_next), "Next track", Modifier.size(32.dp))
            }
        }
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = CircleShape) {
            Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RepeatButton(state.repeatMode, model::cycleRepeat)
                SleepButton(model)
            }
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
    ToggleIcon(mode != Player.REPEAT_MODE_OFF, onClick, Modifier.semantics { stateDescription = label }) {
        Icon(painterResource(icon), "Repeat")
    }
}

@Composable
private fun ToggleIcon(on: Boolean, onClick: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    val corner by animateDpAsState(if (on) 12.dp else 24.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "toggle shape")
    FilledIconButton(
        onClick,
        modifier,
        shape = RoundedCornerShape(corner),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
            contentColor = if (on) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        content = content,
    )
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
        ToggleIcon(sleep != Sleep.Off, { open = true }, Modifier.semantics { stateDescription = if (sleep == Sleep.Off) "Off" else "On" }) {
            Icon(painterResource(R.drawable.ic_bedtime), "Sleep timer")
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
    sleepLabel(sleep, now)?.let { Text(it, style = MaterialTheme.typography.labelLargeEmphasized) }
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
                                style = if (index == active) MaterialTheme.typography.headlineSmallEmphasized else MaterialTheme.typography.titleLarge,
                                color = if (index == active) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.7f),
                            )
                            romanized[index]?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(alpha = 0.8f))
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
                        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = if (playing) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium)
                    },
                    supportingContent = { Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingContent = { Artwork(track.thumbnail, 48.dp) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!playing) IconButton({ model.removeFromQueue(index) }) { Icon(painterResource(R.drawable.ic_close), "Remove ${track.title} from queue") }
                            Icon(painterResource(R.drawable.ic_drag_handle), null, Modifier.padding(12.dp))
                        }
                    },
                    colors = if (moving) {
                        ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
                    } else {
                        val content = MaterialTheme.colorScheme.onPrimaryContainer
                        ListItemDefaults.colors(
                            containerColor = if (playing) content.copy(alpha = 0.12f) else Color.Transparent,
                            headlineColor = content,
                            supportingColor = content.copy(alpha = 0.8f),
                            trailingIconColor = content,
                        )
                    },
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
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
                        .graphicsLayer {
                            translationY = if (moving) offset else 0f
                            shape = RoundedCornerShape(if (moving) 24.dp else 16.dp)
                            clip = true
                            shadowElevation = if (moving) 6.dp.toPx() else 0f
                        }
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
