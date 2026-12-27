package app.muzik.playback.library

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.media3.common.util.BitmapLoader
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.coroutines.EmptyCoroutineContext

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CoilBitmapLoaderTest {
    @Test
    fun loadsSoftwareBitmapThroughCoil() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(context)
                .coroutineContext(EmptyCoroutineContext)
                .interceptorCoroutineContext(EmptyCoroutineContext)
                .fetcherCoroutineContext(EmptyCoroutineContext)
                .decoderCoroutineContext(EmptyCoroutineContext)
                .build(),
        )
        val file = File(context.cacheDir, "cover.png")
        Bitmap.createBitmap(40, 30, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
            .compress(Bitmap.CompressFormat.PNG, 100, file.outputStream())
        val loader = CoilBitmapLoader(context, CoroutineScope(Dispatchers.Unconfined), object : BitmapLoader {
            override fun supportsMimeType(mimeType: String) = true
            override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = error("unused")
            override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = error("unused")
        })

        val bitmap = loader.loadBitmap(Uri.fromFile(file)).get()

        assertEquals(40, bitmap.width)
        assertEquals(30, bitmap.height)
        assertEquals(Color.RED, bitmap.getPixel(20, 15))
    }
}
