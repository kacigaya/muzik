package app.muzik.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.unit.DpSize
import androidx.compose.animation.AnimatedVisibility
import app.muzik.data.Track
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import kotlin.math.abs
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
    val scheme = rememberArtworkScheme(state.current?.thumbnail)
    val showMini by remember { derivedStateOf { progress.value < 0.25f } }
    val showFull by remember { derivedStateOf { progress.value > 0f } }
    val expanded by remember { derivedStateOf { progress.value > 0.5f } }
    SystemBarIcons(light = scheme.primaryContainer.luminance() > 0.5f, enabled = expanded)
    MaterialTheme(colorScheme = scheme) {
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
                        shadowElevation = (1f - progress.value.coerceIn(0f, 1f)) * 6.dp.toPx()
                    }
                    .drawBehind { drawRect(scheme.primaryContainer) }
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
}

@Composable
private fun SystemBarIcons(light: Boolean, enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, light, enabled) {
        val window = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = bars?.let { it.isAppearanceLightStatusBars to it.isAppearanceLightNavigationBars }
        if (enabled && bars != null) {
            bars.isAppearanceLightStatusBars = light
            bars.isAppearanceLightNavigationBars = light
        }
        onDispose {
            if (bars != null && before != null) {
                bars.isAppearanceLightStatusBars = before.first
                bars.isAppearanceLightNavigationBars = before.second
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
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val swipe = remember { Animatable(0f) }
    val spring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    CompositionLocalProvider(LocalContentColor provides colors.onPrimaryContainer) {
        BoxWithConstraints(modifier.fillMaxWidth().height(MINI_PLAYER_HEIGHT)) {
            val skipAt = constraints.maxWidth * 0.3f
            Row(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        translationX = swipe.value
                        alpha = 1f - (abs(swipe.value) / constraints.maxWidth).coerceIn(0f, 0.6f)
                    }
                    .draggable(
                        rememberDraggableState { delta -> scope.launch(start = CoroutineStart.UNDISPATCHED) { swipe.snapTo(swipe.value + delta) } },
                        Orientation.Horizontal,
                        onDragStopped = {
                            when {
                                swipe.value < -skipAt && state.hasNext -> model.next()
                                swipe.value > skipAt -> model.previous()
                            }
                            swipe.animateTo(0f, spring)
                        },
                    )
                    .clickable(role = Role.Button, onClickLabel = "Open player", onClick = onOpen)
                    .padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Artwork(track.thumbnail, 48.dp, Modifier.padding(end = 8.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        state.error ?: track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.error != null) colors.error else colors.onPrimaryContainer.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(model::previous) {
                    Icon(painterResource(R.drawable.ic_skip_previous), "Previous track")
                }
                PlayPause(state, model, Modifier.size(44.dp), iconSize = 22.dp, playingCorner = 14.dp)
                IconButton(model::next, enabled = state.hasNext) {
                    Icon(painterResource(R.drawable.ic_skip_next), "Next track")
                }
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
                Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(64.dp, 48.dp)
                            .focusRequester(closeFocus)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onClose)
                            .semantics { contentDescription = "Close player" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(32.dp, 4.dp).background(onContainer.copy(alpha = 0.4f), CircleShape))
                    }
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
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val artwork = minOf(400.dp, maxWidth - 48.dp, maxHeight - 440.dp).coerceAtLeast(120.dp)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Artwork(track.thumbnail, artwork, shape = RoundedCornerShape(28.dp))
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
            val seekInteraction = remember { MutableInteractionSource() }
            Column {
                Slider(
                    state = slider,
                    onValueChange = { slider.value = it },
                    onValueChangeFinished = { model.seek(slider.value.toLong()) },
                    enabled = state.durationMs > 0,
                    colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary),
                    interactionSource = seekInteraction,
                    thumb = {
                        SliderDefaults.Thumb(
                            interactionSource = seekInteraction,
                            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary),
                            enabled = state.durationMs > 0,
                            thumbSize = DpSize(10.dp, 44.dp),
                        )
                    },
                    track = {
                        val thick = with(LocalDensity.current) { Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round) }
                        LinearWavyProgressIndicator(
                            progress = { slider.coercedValueAsFraction },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp).height(26.dp),
                            trackColor = onContainer.copy(alpha = 0.22f),
                            stroke = thick,
                            trackStroke = thick,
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
            Surface(color = tint, contentColor = onContainer, shape = CircleShape) {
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
            contentColor = if (on) MaterialTheme.colorScheme.onSecondaryContainer else LocalContentColor.current,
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
    Text(sleepLabel(sleep, now).orEmpty(), style = MaterialTheme.typography.labelLargeEmphasized)
}

@Composable
private fun LyricsView(model: MuzikViewModel, state: PlayerState) {
    val track = state.current ?: return
    val lyrics by model.lyrics.collectAsState()
    val offset by model.lyricsOffset.collectAsState()
    val synced = (lyrics as? Loadable.Ready)?.value?.synced == true
    Column {
        LyricsHeader(offset, synced, model)
        when (val current = lyrics) {
            Loadable.Idle, Loadable.Loading -> Loading()
            is Loadable.Failed -> Message("Could not load lyrics.", "Try again") { model.loadLyrics(track) }
            is Loadable.Ready -> {
                val value = current.value ?: return@Column Message("No lyrics found for this song.")
                if (!value.synced) {
                    val text = remember(value) { value.text.lines().joinToString("\n") { line -> romanize(line)?.let { "$line\n$it" } ?: line } }
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
                        Text(text, style = MaterialTheme.typography.titleLarge)
                        LyricsCredit()
                    }
                    return@Column
                }
                val romanized = remember(value) { value.lines.map { romanize(it.text) } }
                val active = currentLine(value.lines, state.positionMs - offset)
                val list = rememberLazyListState()
                LaunchedEffect(active) { if (active > 2) list.animateScrollToItem(active - 2) }
                LazyColumn(state = list, modifier = Modifier.padding(horizontal = 24.dp)) {
                    itemsIndexed(value.lines) { index, line ->
                        Column(
                            Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Play from this line") { model.seek((line.timeMs + offset).coerceAtLeast(0)) }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(
                                line.text.ifBlank { "♪" },
                                style = if (index == active) MaterialTheme.typography.headlineSmallEmphasized else MaterialTheme.typography.titleLarge,
                                color = if (index == active) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.55f),
                            )
                            romanized[index]?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(alpha = 0.75f))
                            }
                        }
                    }
                    item { LyricsCredit() }
                }
            }
        }
    }
}

@Composable
private fun LyricsHeader(offset: Long, synced: Boolean, model: MuzikViewModel) {
    var timing by rememberSaveable { mutableStateOf(false) }
    val content = LocalContentColor.current
    val quiet = content.copy(alpha = 0.7f)
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 4.dp).height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(timing && synced, Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton({ model.shiftLyrics(-500) }, Modifier.size(36.dp)) {
                    Icon(painterResource(R.drawable.ic_remove), "Show lines earlier", Modifier.size(18.dp), tint = quiet)
                }
                Text(
                    offsetLabel(offset),
                    style = MaterialTheme.typography.labelLarge,
                    color = quiet,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 52.dp).semantics { stateDescription = formatOffset(offset) },
                )
                IconButton({ model.shiftLyrics(500) }, Modifier.size(36.dp)) {
                    Icon(painterResource(R.drawable.ic_add), "Show lines later", Modifier.size(18.dp), tint = quiet)
                }
                if (offset != 0L) TextButton(model::resetLyricsOffset) { Text("Reset", style = MaterialTheme.typography.labelLarge, color = quiet) }
            }
        }
        if (!(timing && synced)) Spacer(Modifier.weight(1f))
        if (synced) {
            IconButton({ timing = !timing }, Modifier.size(40.dp).semantics { stateDescription = if (timing) "Open" else formatOffset(offset) }) {
                Icon(
                    painterResource(R.drawable.ic_timer),
                    "Lyric timing",
                    Modifier.size(20.dp),
                    tint = content.copy(alpha = if (timing || offset != 0L) 0.9f else 0.55f),
                )
            }
        }
    }
}

fun offsetLabel(offsetMs: Long): String = if (offsetMs == 0L) "0.0 s" else "%+.1f s".format(java.util.Locale.US, offsetMs / 1000.0)

@Composable
private fun LyricsCredit() {
    Text(
        "Lyrics from LRCLIB",
        style = MaterialTheme.typography.labelMedium,
        color = LocalContentColor.current.copy(alpha = 0.6f),
        modifier = Modifier.padding(vertical = 24.dp),
    )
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
