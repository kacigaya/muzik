package app.muzik.playback.library

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import app.muzik.data.artwork.squareArtwork
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.guava.future
import java.io.IOException

@OptIn(UnstableApi::class)
internal class SquareArtworkLoader(private val loader: BitmapLoader) : BitmapLoader by loader {
    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        Futures.transform(loader.loadBitmap(uri), { squareArtwork(it, uri.toString()) }, MoreExecutors.directExecutor())

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? =
        metadata.artworkData?.let(::decodeBitmap) ?: metadata.artworkUri?.let(::loadBitmap)
}

@OptIn(UnstableApi::class)
internal class CoilBitmapLoader(private val context: Context, private val scope: CoroutineScope, decoder: BitmapLoader) : BitmapLoader by decoder {
    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = scope.future {
        val request = ImageRequest.Builder(context).data(uri.toString()).allowHardware(false).memoryCachePolicy(CachePolicy.DISABLED).build()
        when (val result = SingletonImageLoader.get(context).execute(request)) {
            is SuccessResult -> result.image.toBitmap()
            is ErrorResult -> throw IOException("Could not load artwork.", result.throwable)
        }
    }
}
