package app.muzik.ui

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.heading
import kotlinx.coroutines.launch
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.muzik.R
import app.muzik.data.DownloadState
import app.muzik.data.PlaylistSummary
import app.muzik.data.Track
import app.muzik.data.Pick
import androidx.compose.material3.Surface
import androidx.compose.runtime.produceState
import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.scale
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import app.muzik.data.ArtworkCrop
import app.muzik.data.artworkCandidates
import app.muzik.data.artworkCrop
import app.muzik.data.isVideoFrame
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation
import kotlin.math.roundToInt
import coil3.compose.AsyncImage
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import kotlinx.coroutines.delay
import androidx.compose.ui.MotionDurationScale
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size as GeometrySize
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.sin
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo

val LocalMiniPlayerInset = staticCompositionLocalOf { 0.dp }

fun formatTime(millis: Long): String {
    val seconds = (millis / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
fun Artwork(url: String?, size: Dp, modifier: Modifier = Modifier, shape: Shape = artworkShape(size), maxPx: Int = Int.MAX_VALUE) {
    Box(
        modifier.size(size).clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (url == null) {
            Icon(painterResource(R.drawable.ic_music_note), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtMost(maxPx)
            val context = LocalContext.current
            val candidates = remember(url, px) { artworkCandidates(url, px) }
            var attempt by remember(candidates) { mutableIntStateOf(0) }
            val request = remember(candidates, attempt) { artworkRequest(context, candidates[attempt]) }
            AsyncImage(
                request,
                null,
                Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { if (attempt < candidates.lastIndex) attempt++ },
            )
        }
    }
}

fun artworkRequest(context: Context, url: String, size: Int? = null, blur: Boolean = false): ImageRequest {
    val crop = artworkCrop(url)
    val frame = isVideoFrame(url)
    return ImageRequest.Builder(context).data(url).apply {
        if (size != null) size(size)
        transformations(listOfNotNull(CropFrame(crop, frame).takeIf { crop != ArtworkCrop() || frame }, BlurCover.takeIf { blur }))
    }.build()
}

private object BlurCover : Transformation() {
    override val cacheKey = "blur-5"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap =
        listOf(32, 16, 8, 5, 10, 20, 40, 80, 160, 320).fold(input) { bitmap, side -> bitmap.scale(side, side) }
}

private class CropFrame(private val crop: ArtworkCrop, private val trim: Boolean) : Transformation() {
    override val cacheKey = "crop-${crop.left}-${crop.top}-${crop.right}-${crop.bottom}-$trim"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap =
        app.muzik.data.cropLetterbox(input, crop).let { if (trim) app.muzik.data.trimBands(it) else it }
}

fun artworkShape(size: Dp): Shape = RoundedCornerShape(
    when {
        size >= 200.dp -> 32.dp
        size >= 96.dp -> 20.dp
        else -> 12.dp
    },
)

@Composable
fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
fun Message(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) TextButton(onAction) { Text(action) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Loading() = Centered { LoadingIndicator() }

@Composable
fun Modifier.skeleton(): Modifier {
    val pulse = rememberInfiniteTransition(label = "skeleton")
    val alpha by pulse.animateFloat(1f, 0.45f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "skeleton pulse")
    return graphicsLayer { this.alpha = alpha }.clearAndSetSemantics {
        contentDescription = "Loading"
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
    }
}

@Composable
fun Bone(width: Float, height: Dp, color: Color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(width).height(height).background(color, CircleShape))
}

private val BONE_WIDTHS = listOf(0.62f, 0.48f, 0.7f, 0.54f, 0.66f, 0.44f)

@Composable
fun TrackSkeleton(count: Int, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(modifier.fillMaxWidth().skeleton()) {
        repeat(count) { index ->
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).background(color, artworkShape(56.dp)))
                Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Bone(BONE_WIDTHS[index % BONE_WIDTHS.size], 14.dp, color)
                    Bone(0.36f, 10.dp, color)
                }
            }
        }
    }
}

class TrackActions(
    val onPlayNext: (Track) -> Unit,
    val onEnqueue: (Track) -> Unit,
    val onLike: (Track) -> Unit,
    val onAddToPlaylist: (Track) -> Unit,
    val onDownload: (Track) -> Unit,
    val onRemoveDownload: (Track) -> Unit,
    val onExport: (Track) -> Unit,
    val onNotInterested: (Track) -> Unit = {},
    val onSuggestLess: (Track) -> Unit = {},
    val online: Boolean = true,
    val onRadio: (Track) -> Unit = {},
    val artistPlays: suspend (String) -> Int = { 0 },
)

fun Pick.reason(inMix: Track? = null): String? = when {
    inMix == null && newArtist -> "New artist"
    mixes.size >= 2 -> "On ${mixes.size} of your mixes"
    inMix == null -> mixes.firstOrNull()?.let { "${it.title} mix" }
    else -> null
}

@Composable
private fun ReasonChip(pick: Pick, reason: String, playing: Boolean, newArtist: Boolean) {
    val container = when {
        playing -> MaterialTheme.colorScheme.surfaceContainerLowest
        newArtist -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val covers = if (newArtist) emptyList() else pick.mixes.take(3)
    Row(
        Modifier.padding(top = 6.dp).background(container, CircleShape)
            .padding(start = if (covers.isEmpty()) 10.dp else 3.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (covers.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                covers.forEach { Artwork(it.thumbnail, 18.dp, Modifier.border(2.dp, container, CircleShape), shape = CircleShape) }
            }
        }
        Text(
            reason,
            style = MaterialTheme.typography.labelMedium,
            color = if (newArtist && !playing) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WhyCard(pick: Pick, artistPlays: suspend (String) -> Int) {
    val plays by produceState(0, pick.track.artist) { value = artistPlays(pick.track.artist) }
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Why you see this", style = MaterialTheme.typography.titleSmallEmphasized, modifier = Modifier.semantics { heading() })
            val mixes = pick.mixes.map { it.title }
            if (mixes.size >= 2) WhyLine(R.drawable.ic_queue_music, "On ${mixes.size} of your mixes: ${mixes.joinToString()}")
            else if (mixes.isNotEmpty()) WhyLine(R.drawable.ic_queue_music, "From your ${mixes.single()} mix")
            if (plays > 0) WhyLine(R.drawable.ic_history, "You played ${pick.track.artist} ${if (plays == 1) "once" else "$plays times"} this month")
            if (pick.newArtist) WhyLine(R.drawable.ic_music_note, "You haven't played ${pick.track.artist} yet")
            WhyLine(R.drawable.ic_info, "Worked out on this phone. YouTube doesn't see your plays.")
        }
    }
}

@Composable
private fun WhyLine(icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(painterResource(icon), null, Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Modifier.thresholdHaptics(past: () -> Boolean): Modifier {
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val crossed by rememberUpdatedState(past)
    return pointerInput(haptics, view) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            var last = crossed()
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                if (event.changes.none { it.pressed }) break
                val now = crossed()
                if (now && !last) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                if (!now && last && Build.VERSION.SDK_INT >= 34) view.performHapticFeedback(HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE)
                last = now
            }
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    liked: Boolean,
    download: DownloadState?,
    playing: Boolean,
    actions: TrackActions,
    onClick: () -> Unit,
    paused: Boolean = false,
    onRemove: (() -> Unit)? = null,
    removeLabel: String = "Remove",
    shape: Shape? = null,
    modifier: Modifier = Modifier,
    pick: Pick? = null,
    mix: Track? = null,
    number: Int? = null,
    showArtist: Boolean = true,
) {
    var menu by rememberSaveable { mutableStateOf(false) }
    val unavailable = !actions.online && download != DownloadState.DONE
    val dim = if (unavailable) Modifier.alpha(0.38f) else Modifier
    val reason = pick?.reason(mix)
    val downloadInfo = LocalDownloadInfo.current
    val details = if (pick != null) track.artist else buildList {
        if (download == DownloadState.FAILED) add(downloadInfo.value.reasons[track.id] ?: "Download failed")
        if (download == DownloadState.QUEUED && !downloadInfo.value.online) add("Waiting for a connection")
        if (unavailable && download == null) add("Not downloaded")
        if (showArtist) add(track.artist)
        if (track.durationSeconds > 0) add(formatTime(track.durationSeconds * 1000))
    }.joinToString(" · ")
    val motion = MaterialTheme.motionScheme
    val scheme = MaterialTheme.colorScheme
    val idle = if (shape != null) scheme.surfaceContainer else scheme.surface
    val container by animateColorAsState(if (playing) scheme.secondaryContainer else idle, motion.defaultEffectsSpec(), label = "row color")
    val headline by animateColorAsState(if (playing) scheme.onSecondaryContainer else scheme.onSurface, motion.defaultEffectsSpec(), label = "headline color")
    val supporting by animateColorAsState(if (playing) scheme.onSecondaryContainer else scheme.onSurfaceVariant, motion.defaultEffectsSpec(), label = "supporting color")
    val inset by animateDpAsState(if (playing && shape == null) 8.dp else 0.dp, motion.defaultSpatialSpec(), label = "row inset")
    val corner by animateDpAsState(if (playing && shape == null) 20.dp else 0.dp, motion.defaultSpatialSpec(), label = "row corner")
    val haptics = LocalHapticFeedback.current
    val swipe = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    SwipeToDismissBox(
        swipe,
        backgroundContent = {
            if (swipe.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Row(
                    Modifier.fillMaxSize().background(scheme.primary).padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_add_to_queue), null, tint = scheme.onPrimary)
                    Text("Add to queue", style = MaterialTheme.typography.labelLarge, color = scheme.onPrimary)
                }
            }
        },
        modifier = modifier
            .padding(horizontal = if (shape != null) 16.dp else 0.dp)
            .clip(shape ?: InsetRowShape(inset.coerceAtLeast(0.dp), corner.coerceAtLeast(0.dp)))
            .thresholdHaptics { swipe.targetValue != SwipeToDismissBoxValue.Settled },
        enableDismissFromEndToStart = false,
        onDismiss = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            actions.onEnqueue(track)
            scope.launch { swipe.reset() }
        },
    ) {
        ListItem(
            headlineContent = {
                Text(
                    track.title,
                    dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = if (playing) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
                )
            },
            supportingContent = {
                Column(dim) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (liked) Icon(painterResource(R.drawable.ic_favorite), "Liked", Modifier.size(16.dp), tint = if (playing) supporting else scheme.primary)
                        when (download) {
                            DownloadState.DONE -> Icon(painterResource(R.drawable.ic_download_done), "Downloaded", Modifier.size(16.dp))
                            DownloadState.QUEUED -> DownloadRing(downloadInfo.value.progress[track.id] ?: 0f)
                            DownloadState.FAILED -> Icon(painterResource(R.drawable.ic_error), "Download failed", Modifier.size(16.dp), tint = if (playing) supporting else scheme.error)
                            null -> Unit
                        }
                        Text(details, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (pick != null && reason != null) ReasonChip(pick, reason, playing, newArtist = mix == null && pick.newArtist)
                }
            },
            leadingContent = {
                if (number != null) {
                    Box(dim.size(40.dp), contentAlignment = Alignment.Center) {
                        if (!playing) Text("$number", style = MaterialTheme.typography.titleMedium, color = supporting)
                        PlayingBars(playing, paused, Modifier.matchParentSize().clip(CircleShape))
                    }
                } else {
                    Box(dim) {
                        Artwork(track.thumbnail, 56.dp)
                        PlayingBars(playing, paused, Modifier.matchParentSize().clip(artworkShape(56.dp)))
                    }
                }
            },
            trailingContent = {
                WithTooltip("More options") {
                    IconButton({
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        menu = true
                    }) { Icon(painterResource(R.drawable.ic_more_vert), "More for ${track.title}") }
                }
            },
            colors = ListItemDefaults.colors(containerColor = container, headlineColor = headline, supportingColor = supporting, trailingIconColor = supporting),
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { if (playing) stateDescription = if (paused) "Paused" else "Playing" },
        )
    }
    if (menu) {
        ActionSheet(
            onDismiss = { menu = false },
            header = {
                TrackSheetHeader(track)
                if (pick != null) WhyCard(pick, actions.artistPlays)
            },
            actions = buildList {
                add(actions.radioAction(track))
                add(SheetAction("Play next", R.drawable.ic_queue_play_next) { actions.onPlayNext(track) })
                add(SheetAction("Add to queue", R.drawable.ic_add_to_queue) { actions.onEnqueue(track) })
                add(
                    if (liked) SheetAction("Remove from liked songs", R.drawable.ic_favorite) {
                        haptics.performHapticFeedback(HapticFeedbackType.ToggleOff)
                        actions.onLike(track)
                    } else SheetAction("Add to liked songs", R.drawable.ic_favorite_outline) {
                        haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
                        actions.onLike(track)
                    },
                )
                add(SheetAction("Add to playlist", R.drawable.ic_playlist_add) { actions.onAddToPlaylist(track) })
                if (download == null) add(SheetAction("Download", R.drawable.ic_download) { actions.onDownload(track) })
                if (download == DownloadState.FAILED) add(SheetAction("Try download again", R.drawable.ic_download) { actions.onDownload(track) })
                if (download == DownloadState.DONE) add(SheetAction("Export song", R.drawable.ic_ios_share) { actions.onExport(track) })
                if (download == DownloadState.DONE || download == DownloadState.QUEUED) {
                    add(SheetAction("Remove download", R.drawable.ic_delete, destructive = true) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        actions.onRemoveDownload(track)
                    })
                }
                if (onRemove != null) add(SheetAction(removeLabel, R.drawable.ic_remove, destructive = true) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onRemove()
                })
                if (pick != null) {
                    add(SheetAction("Not interested", R.drawable.ic_remove, destructive = true) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        actions.onNotInterested(track)
                    })
                    add(SheetAction("Suggest less from ${track.artist}", R.drawable.ic_close, destructive = true) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        actions.onSuggestLess(track)
                    })
                }
            },
        )
    }
}

private data class InsetRowShape(val inset: Dp, val corner: Dp) : Shape {
    override fun createOutline(size: GeometrySize, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val x = inset.toPx()
        Outline.Rounded(RoundRect(x, 0f, size.width - x, size.height, CornerRadius(corner.toPx())))
    }
}

internal const val ANIMATION_FRAME_MS = 25L

internal suspend fun awaitMotion(): Boolean {
    val scale = currentCoroutineContext()[MotionDurationScale] ?: return false
    if (scale.scaleFactor > 0f) return false
    snapshotFlow { scale.scaleFactor }.first { it > 0f }
    return true
}

@Composable
private fun PlayingBars(playing: Boolean, paused: Boolean, modifier: Modifier) {
    val motion = MaterialTheme.motionScheme
    val shown by animateFloatAsState(if (playing) 1f else 0f, motion.defaultEffectsSpec(), label = "bars fade")
    val level by animateFloatAsState(if (playing && !paused) 1f else 0f, motion.defaultSpatialSpec(), label = "bars level")
    val time = remember { mutableLongStateOf(0L) }
    val moving = playing && !paused
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        var start = withInfiniteAnimationFrameMillis { it } - time.longValue
        while (true) {
            if (awaitMotion()) start = withInfiniteAnimationFrameMillis { it } - time.longValue
            withInfiniteAnimationFrameMillis { time.longValue = it - start }
            delay(ANIMATION_FRAME_MS)
        }
    }
    if (shown <= 0f) return
    val scrim = MaterialTheme.colorScheme.scrim
    Canvas(modifier) {
        drawRect(scrim.copy(alpha = 0.45f * shown))
        val bar = 4.dp.toPx()
        val gap = 3.dp.toPx()
        val max = 20.dp.toPx()
        BARS.forEachIndexed { index, (speed, phase) ->
            val wave = (sin(time.longValue * speed + phase) + 1f) / 2f
            val height = (bar + (max - bar) * wave * level).coerceAtLeast(bar)
            val x = center.x + (index - 1) * (bar + gap) - bar / 2
            drawRoundRect(Color.White.copy(alpha = shown), Offset(x, center.y - height / 2), GeometrySize(bar, height), CornerRadius(bar / 2))
        }
    }
}

private val BARS = listOf(0.011f to 0f, 0.017f to 1.3f, 0.013f to 2.4f)

internal fun TrackActions.radioAction(track: Track) =
    SheetAction(if (online) "Start radio" else "Start radio · Needs a connection", R.drawable.ic_radio, enabled = online) { onRadio(track) }

class SheetAction(val label: String, val icon: Int, val destructive: Boolean = false, val enabled: Boolean = true, val onClick: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionSheet(onDismiss: () -> Unit, actions: List<SheetAction>, header: @Composable () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var chosen by remember { mutableStateOf(false) }
    val choose = { action: SheetAction ->
        if (!chosen) {
            chosen = true
            scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss(); action.onClick() }
        }
    }
    ModalBottomSheet(onDismiss, sheetState = sheet) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            header()
            HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            val (safe, destructive) = actions.partition { !it.destructive }
            for (action in safe) SheetItem(action) { choose(action) }
            if (destructive.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                for (action in destructive) SheetItem(action) { choose(action) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SheetItem(action: SheetAction, onClick: () -> Unit) {
    val color = if (action.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).alpha(if (action.enabled) 1f else 0.38f)
            .clickable(enabled = action.enabled, role = Role.Button, onClick = onClick).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(painterResource(action.icon), null, tint = if (action.destructive) color else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(action.label, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}

@Composable
fun TrackSheetHeader(track: Track) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Artwork(track.thumbnail, 48.dp)
        Column(Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val details = if (track.durationSeconds > 0) "${track.artist} · ${formatTime(track.durationSeconds * 1000)}" else track.artist
            Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun SheetTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLargeEmphasized,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp).semantics { heading() },
    )
}

@Composable
fun PlaylistCover(tracks: List<Track>, size: Dp) {
    val covers = tracks.mapNotNull { it.thumbnail }.distinct()
    if (covers.size < 4) {
        Artwork(covers.firstOrNull(), size)
        return
    }
    Column(Modifier.size(size).clip(artworkShape(size))) {
        for (row in 0..1) {
            Row {
                for (column in 0..1) Artwork(covers[row * 2 + column], size / 2, shape = RectangleShape)
            }
        }
    }
}

fun lengthLabel(tracks: List<Track>): String? {
    val minutes = (tracks.sumOf { it.durationSeconds } + 30) / 60
    return when {
        minutes <= 0 -> null
        minutes < 60 -> "$minutes min"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }
}

@Composable
fun NameDialog(title: String, initial: String = "", confirm: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    val valid = name.isNotBlank() && name.trim().length <= 100
    val haptics = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, isError = name.trim().length > 100)
        },
        confirmButton = {
            TextButton({
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onConfirm(name)
            }, enabled = valid) { Text(confirm) }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
    onCreate: (String) -> Unit,
) {
    var creating by rememberSaveable { mutableStateOf(playlists.isEmpty()) }
    if (creating) {
        NameDialog("New playlist", confirm = "Create", onDismiss = onDismiss, onConfirm = onCreate)
        return
    }
    val haptics = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            LazyColumn {
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onPick(playlist.id)
                        }.padding(vertical = 16.dp),
                    ) {
                        Text(playlist.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${playlist.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { TextButton({ creating = true }) { Text("New playlist") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithTooltip(label: String, below: Boolean = false, content: @Composable () -> Unit) = TooltipBox(
    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(if (below) TooltipAnchorPosition.Below else TooltipAnchorPosition.Above),
    tooltip = { PlainTooltip { Text(label) } },
    state = rememberTooltipState(),
    content = content,
)
