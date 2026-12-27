package app.muzik.ui.fixtures

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import app.muzik.ui.theme.artworkColorContext
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import kotlinx.coroutines.Dispatchers
import java.io.File
import kotlin.coroutines.EmptyCoroutineContext

private val coverDir = File(System.getProperty("java.io.tmpdir"), "muzik-test-covers")

private class Cover(val name: String, val from: Int, val to: Int, val accent: Int)

private val covers = listOf(
    Cover("dawn", 0xFFF2994A.toInt(), 0xFFB23A48.toInt(), 0xFFFFE29A.toInt()),
    Cover("tide", 0xFF1B6F8A.toInt(), 0xFF0B2545.toInt(), 0xFF8EE3EF.toInt()),
    Cover("paper", 0xFFE9D8A6.toInt(), 0xFF94A65A.toInt(), 0xFF2F4B26.toInt()),
    Cover("lantern", 0xFF4A1C6F.toInt(), 0xFF12051F.toInt(), 0xFFFF7A59.toInt()),
    Cover("portrait", 0xFF5C6B73.toInt(), 0xFF253237.toInt(), 0xFFE0E0E0.toInt()),
)

fun coverUrl(name: String): String = File(coverDir, "$name.png").toURI().toString().replace("file:/", "file:///")

internal fun prepareTestImages(context: Context) {
    coverDir.mkdirs()
    for (cover in covers) {
        val file = File(coverDir, "${cover.name}.png")
        if (file.exists()) continue
        val bitmap = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, 600f, 600f, cover.from, cover.to, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, 600f, 600f, paint)
        paint.shader = null
        paint.color = cover.accent
        canvas.drawCircle(410f, 210f, 120f, paint)
        paint.color = 0x40FFFFFF
        for (row in 0 until 5) canvas.drawRect(0f, 390f + row * 36f, 600f, 404f + row * 36f, paint)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    SingletonImageLoader.setUnsafe(
        ImageLoader.Builder(context)
            .coroutineContext(Dispatchers.Main.immediate)
            .interceptorCoroutineContext(EmptyCoroutineContext)
            .fetcherCoroutineContext(EmptyCoroutineContext)
            .decoderCoroutineContext(EmptyCoroutineContext)
            .memoryCache { MemoryCache.Builder().maxSizeBytes(64L * 1024 * 1024).build() }
            .build(),
    )
    artworkColorContext = EmptyCoroutineContext
}
