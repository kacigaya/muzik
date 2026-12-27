package app.muzik.ui.components.artwork

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import app.muzik.R
import app.muzik.data.artwork.ArtworkCrop
import app.muzik.data.artwork.artworkCandidates
import app.muzik.data.artwork.artworkCrop
import app.muzik.data.artwork.cropLetterbox
import app.muzik.data.artwork.isVideoFrame
import app.muzik.data.artwork.trimBands
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation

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
        cropLetterbox(input, crop).let { if (trim) trimBands(it) else it }
}

fun artworkShape(size: Dp): Shape = RoundedCornerShape(
    when {
        size >= 200.dp -> 32.dp
        size >= 96.dp -> 20.dp
        else -> 12.dp
    },
)
