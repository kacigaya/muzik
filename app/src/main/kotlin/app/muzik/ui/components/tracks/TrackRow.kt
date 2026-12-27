package app.muzik.ui.components.tracks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GeometrySize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.muzik.R
import app.muzik.data.model.DownloadState
import app.muzik.data.model.Pick
import app.muzik.data.model.Track
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.artwork.artworkShape
import app.muzik.ui.components.dialogs.SongSheet
import app.muzik.ui.components.dialogs.TrackSheetHeader
import app.muzik.ui.components.dialogs.sheetAction
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.layout.formatTime
import app.muzik.ui.components.layout.trackNumberWidth
import app.muzik.ui.components.motion.ANIMATION_FRAME_MS
import app.muzik.ui.components.motion.awaitMotion
import app.muzik.ui.components.motion.thresholdHaptics
import app.muzik.ui.theme.rowTitle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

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
    val headline by animateColorAsState(if (playing) scheme.primary else scheme.onSurface, motion.defaultEffectsSpec(), label = "headline color")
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
            .clip(RectangleShape)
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
                    style = MaterialTheme.typography.rowTitle,
                    fontWeight = if (playing) FontWeight.Bold else null,
                )
            },
            supportingContent = {
                Column(dim) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (liked) Icon(painterResource(R.drawable.ic_favorite), "Liked", Modifier.size(16.dp), tint = scheme.primary)
                        when (download) {
                            DownloadState.DONE -> Icon(painterResource(R.drawable.ic_download_done), "Downloaded", Modifier.size(16.dp))
                            DownloadState.QUEUED -> DownloadRing(downloadInfo.value.progress[track.id] ?: 0f)
                            DownloadState.FAILED -> Icon(painterResource(R.drawable.ic_error), "Download failed", Modifier.size(16.dp), tint = scheme.error)
                            null -> Unit
                        }
                        Text(details, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (pick != null && reason != null) ReasonChip(pick, reason, newArtist = mix == null && pick.newArtist)
                }
            },
            leadingContent = {
                if (number != null) {
                    Box(dim.widthIn(min = trackNumberWidth()), contentAlignment = Alignment.Center) {
                        if (!playing) Text("$number", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
                        PlayingBars(playing, paused, Modifier.size(24.dp), onCover = false)
                    }
                } else {
                    Box(dim) {
                        Artwork(track.thumbnail, 56.dp)
                        PlayingBars(playing, paused, Modifier.matchParentSize().clip(artworkShape(56.dp)))
                    }
                }
            },
            trailingContent = {
                Box(Modifier.offset(x = 10.dp, y = if (reason != null) 4.dp else 0.dp)) {
                    WithTooltip("More options") {
                        IconButton({
                            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                            menu = true
                        }) { Icon(painterResource(R.drawable.ic_more_vert), "More for ${track.title}") }
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = scheme.surface, headlineColor = headline),
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { if (playing) stateDescription = if (paused) "Paused" else "Playing" },
        )
    }
    if (menu) {
        SongSheet(
            onDismiss = { menu = false },
            header = {
                TrackSheetHeader(track)
                if (pick != null) WhyCard(pick, actions.artistPlays)
            },
            primary = listOf(
                sheetAction("Play next", R.drawable.ic_queue_play_next) { actions.onPlayNext(track) },
                sheetAction("Queue", R.drawable.ic_add_to_queue) { actions.onEnqueue(track) },
            ),
            actions = buildList {
                add(actions.radioAction(track))
                add(
                    if (liked) sheetAction("Remove from liked songs", R.drawable.ic_favorite) {
                        haptics.performHapticFeedback(HapticFeedbackType.ToggleOff)
                        actions.onLike(track)
                    } else sheetAction("Add to liked songs", R.drawable.ic_favorite_outline) {
                        haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
                        actions.onLike(track)
                    },
                )
                add(sheetAction("Add to playlist", R.drawable.ic_playlist_add) { actions.onAddToPlaylist(track) })
                if (download == null) add(sheetAction("Download", R.drawable.ic_download) { actions.onDownload(track) })
                if (download == DownloadState.FAILED) add(sheetAction("Try download again", R.drawable.ic_download) { actions.onDownload(track) })
                if (download == DownloadState.DONE) add(sheetAction("Export song", R.drawable.ic_ios_share) { actions.onExport(track) })
                if (download == DownloadState.DONE || download == DownloadState.QUEUED) {
                    add(sheetAction("Remove download", R.drawable.ic_delete, destructive = true) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        actions.onRemoveDownload(track)
                    })
                }
                if (onRemove != null) add(sheetAction(removeLabel, R.drawable.ic_remove, destructive = true) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onRemove()
                })
                if (pick != null) {
                    add(sheetAction("Not interested", R.drawable.ic_remove, destructive = true) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        actions.onNotInterested(track)
                    })
                    add(sheetAction("Suggest less from ${track.artist}", R.drawable.ic_close, destructive = true) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        actions.onSuggestLess(track)
                    })
                }
            },
        )
    }
}

@Composable
private fun PlayingBars(playing: Boolean, paused: Boolean, modifier: Modifier, onCover: Boolean = true) {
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
    val color = if (onCover) Color.White else MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        if (onCover) drawRect(scrim.copy(alpha = 0.45f * shown))
        val bar = 4.dp.toPx()
        val gap = 3.dp.toPx()
        val max = 20.dp.toPx()
        BARS.forEachIndexed { index, (speed, phase) ->
            val wave = (sin(time.longValue * speed + phase) + 1f) / 2f
            val height = (bar + (max - bar) * wave * level).coerceAtLeast(bar)
            val x = center.x + (index - 1) * (bar + gap) - bar / 2
            drawRoundRect(color.copy(alpha = shown), Offset(x, center.y - height / 2), GeometrySize(bar, height), CornerRadius(bar / 2))
        }
    }
}

private val BARS = listOf(0.011f to 0f, 0.017f to 1.3f, 0.013f to 2.4f)

@Composable
internal fun TrackActions.radioAction(track: Track) =
    sheetAction("Start radio", R.drawable.ic_radio, summary = "Needs a connection".takeUnless { online }, enabled = online) { onRadio(track) }
