package app.muzik.playback.library

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SquareArtworkLoaderTest {
    @Test
    fun cropsLetterboxedVideoFrameToCover() {
        val frame = Bitmap.createBitmap(480, 360, Bitmap.Config.ARGB_8888)
        frame.eraseColor(Color.BLACK)
        for (y in 46 until 314) for (x in 0 until 480) frame.setPixel(x, y, if (x in 106 until 374) Color.BLUE else Color.RED)
        val loader = SquareArtworkLoader(object : BitmapLoader {
            override fun supportsMimeType(mimeType: String) = true
            override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = Futures.immediateFuture(frame)
            override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = Futures.immediateFuture(frame)
        })
        val metadata = MediaMetadata.Builder().setArtworkUri(Uri.parse("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg")).build()
        val cover = loader.loadBitmapFromMetadata(metadata)!!.get()
        assertEquals(268, cover.width)
        assertEquals(268, cover.height)
        assertEquals(Color.BLUE, cover.getPixel(0, 0))
        assertEquals(Color.BLUE, cover.getPixel(267, 267))
    }
}
