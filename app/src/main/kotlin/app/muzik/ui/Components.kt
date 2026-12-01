package app.muzik.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.background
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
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
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import app.muzik.data.ArtworkCrop
import app.muzik.data.artworkCandidates
import app.muzik.data.artworkCrop
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation
import kotlin.math.roundToInt
import coil3.compose.AsyncImage

val LocalMiniPlayerInset = staticCompositionLocalOf { 0.dp }

fun formatTime(millis: Long): String {
    val seconds = (millis / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
fun Artwork(url: String?, size: Dp, modifier: Modifier = Modifier, shape: Shape = artworkShape(size)) {
    Box(
        modifier.size(size).clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (url == null) {
            Icon(painterResource(R.drawable.ic_music_note), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val px = with(LocalDensity.current) { size.roundToPx() }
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

fun isDarkBand(pixels: IntArray): Boolean =
    pixels.isEmpty() || pixels.count { (it shr 16 and 0xFF) + (it shr 8 and 0xFF) + (it and 0xFF) < 72 } >= pixels.size * 0.95

fun artworkRequest(context: Context, url: String, size: Int? = null): ImageRequest {
    val crop = artworkCrop(url)
    return ImageRequest.Builder(context).data(url).apply {
        if (size != null) size(size)
        if (crop != ArtworkCrop()) transformations(CropFrame(crop))
    }.build()
}

private class CropFrame(private val crop: ArtworkCrop) : Transformation() {
    override val cacheKey = "crop-${crop.left}-${crop.top}-${crop.right}-${crop.bottom}"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val left = (crop.left * input.width).roundToInt()
        val top = (crop.top * input.height).roundToInt()
        val width = ((crop.right - crop.left) * input.width).roundToInt().coerceIn(1, input.width - left)
        val height = ((crop.bottom - crop.top) * input.height).roundToInt().coerceIn(1, input.height - top)
        val bars = IntArray(input.width * top)
        input.getPixels(bars, 0, input.width, 0, 0, input.width, top)
        val below = IntArray(input.width * (input.height - top - height))
        input.getPixels(below, 0, input.width, 0, top + height, input.width, input.height - top - height)
        if (!isDarkBand(bars) || !isDarkBand(below)) return input
        return Bitmap.createBitmap(input, left, top, width, height)
    }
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

class TrackActions(
    val onPlayNext: (Track) -> Unit,
    val onEnqueue: (Track) -> Unit,
    val onLike: (Track) -> Unit,
    val onAddToPlaylist: (Track) -> Unit,
    val onDownload: (Track) -> Unit,
    val onRemoveDownload: (Track) -> Unit,
    val onExport: (Track) -> Unit,
)

@Composable
fun TrackRow(
    track: Track,
    liked: Boolean,
    download: DownloadState?,
    playing: Boolean,
    actions: TrackActions,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
    removeLabel: String = "Remove",
) {
    var menu by rememberSaveable { mutableStateOf(false) }
    val details = buildList {
        add(track.artist)
        if (track.durationSeconds > 0) add(formatTime(track.durationSeconds * 1000))
        when (download) {
            DownloadState.DONE -> add("Downloaded")
            DownloadState.QUEUED -> add("Downloading")
            DownloadState.FAILED -> add("Download failed")
            null -> Unit
        }
    }.joinToString(" · ")
    ListItem(
        headlineContent = {
            Text(
                track.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = if (playing) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
            )
        },
        supportingContent = { Text(details, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingContent = { Artwork(track.thumbnail, 56.dp) },
        trailingContent = {
            Box {
                IconButton({ menu = true }) { Icon(painterResource(R.drawable.ic_more_vert), "More for ${track.title}") }
                DropdownMenu(menu, { menu = false }) {
                    val entries = buildList<Pair<String, () -> Unit>> {
                        add("Play next" to { actions.onPlayNext(track) })
                        add("Add to queue" to { actions.onEnqueue(track) })
                        add((if (liked) "Remove from liked songs" else "Add to liked songs") to { actions.onLike(track) })
                        add("Add to playlist" to { actions.onAddToPlaylist(track) })
                        if (download == null || download == DownloadState.FAILED) add("Download" to { actions.onDownload(track) })
                        else add("Remove download" to { actions.onRemoveDownload(track) })
                        if (download == DownloadState.DONE) add("Export song" to { actions.onExport(track) })
                        if (onRemove != null) add(removeLabel to onRemove)
                    }
                    for ((label, action) in entries) {
                        DropdownMenuItem({ Text(label) }, { menu = false; action() })
                    }
                }
            }
        },
        colors = if (playing) {
            ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                headlineColor = MaterialTheme.colorScheme.onSecondaryContainer,
                supportingColor = MaterialTheme.colorScheme.onSecondaryContainer,
                trailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        } else {
            ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
        },
        modifier = Modifier
            .padding(horizontal = if (playing) 8.dp else 0.dp)
            .clip(RoundedCornerShape(if (playing) 20.dp else 0.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (playing) stateDescription = "Playing" },
    )
}

@Composable
fun NameDialog(title: String, initial: String = "", confirm: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    val valid = name.isNotBlank() && name.trim().length <= 100
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, isError = name.trim().length > 100)
        },
        confirmButton = { TextButton({ onConfirm(name) }, enabled = valid) { Text(confirm) } },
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            LazyColumn {
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { onPick(playlist.id) }.padding(vertical = 16.dp),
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
