package app.muzik.ui.theme

import android.app.WallpaperColors
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.annotation.VisibleForTesting
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.get
import androidx.core.graphics.scale
import app.muzik.data.artwork.artworkCandidates
import app.muzik.ui.components.artwork.artworkRequest
import coil3.SingletonImageLoader
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val GLASS_ALPHA = 0.32f
private const val MIN_SHARE = 0.03f
internal const val DARK_SCRIM = 0.55f

private val Color.lab get() = convert(ColorSpaces.CieLab)
private val Color.lightness get() = lab.red
private val Color.chroma get() = lab.let { hypot(it.green, it.blue) }

internal val ColorScheme.isDark get() = surface.luminance() < 0.5f

private fun tint(seed: Color, lightness: Float, chroma: Float): Color {
    val lab = seed.lab
    val scale = chroma / seed.chroma.coerceAtLeast(0.01f)
    return Color(lightness, lab.green * scale, lab.blue * scale, 1f, ColorSpaces.CieLab).convert(ColorSpaces.Srgb)
}

private fun tone(seed: Color, lightness: Float, maxChroma: Float) = tint(seed, lightness, minOf(seed.chroma, maxChroma))

fun artworkScheme(seed: Color, base: ColorScheme): ColorScheme =
    if (base.isDark) {
        base.copy(
            primary = tone(seed, 82f, 48f),
            onPrimary = tone(seed, 18f, 40f),
            primaryContainer = tone(seed, 26f, 36f),
            onPrimaryContainer = tone(seed, 94f, 12f),
            secondaryContainer = tone(seed, 36f, 20f),
            onSecondaryContainer = tone(seed, 94f, 12f),
            tertiaryContainer = tone(seed, 40f, 44f),
            onTertiaryContainer = tone(seed, 94f, 12f),
        )
    } else {
        base.copy(
            primary = tone(seed, 38f, 48f),
            onPrimary = Color.White,
            primaryContainer = tone(seed, 90f, 24f),
            onPrimaryContainer = tone(seed, 12f, 24f),
            secondaryContainer = tone(seed, 80f, 20f),
            onSecondaryContainer = tone(seed, 12f, 24f),
            tertiaryContainer = tone(seed, 76f, 36f),
            onTertiaryContainer = tone(seed, 12f, 24f),
        )
    }

class CoverColors(val main: Color, val second: Color, val strength: Float, val behindPlay: Color)

private class Spot(val lab: Color) {
    val chroma = lab.chroma
    val hue = (Math.toDegrees(atan2(lab.blue, lab.green).toDouble()) / 10).roundToInt().mod(36)
}

private fun List<Spot>.mean(): Color {
    val total = sumOf { it.chroma + 0.01 }
    fun part(value: (Color) -> Float) = (sumOf { value(it.lab) * (it.chroma + 0.01) } / total).toFloat()
    return Color(part { it.red }, part { it.green }, part { it.blue }, 1f, ColorSpaces.CieLab)
}

fun coverColors(pixels: IntArray): CoverColors {
    val spots = pixels.map { Spot(Color(it).lab) }
    val hues = spots.filter { it.chroma > 10f }.groupBy { it.hue }
    fun near(hue: Int) = (-2..2).flatMap { hues[(hue + it).mod(36)].orEmpty() }
    fun List<Spot>.isVisible() = size > spots.size * MIN_SHARE
    val strong = (0 until 36).map { hue -> near(hue).filter { it.chroma > 15f } }
        .filter { it.isVisible() }
        .maxByOrNull { group -> group.sumOf { it.chroma.toDouble() } }
    val counted = if (strong == null) spots.filter { it.chroma <= 15f } else spots
    val main = (strong ?: counted).mean()
    val center = Spot(main).hue
    val second = (9..27).map { near(center + it) }.maxBy { it.size }
    fun band(from: Int, to: Int): Color {
        val band = pixels.slice(pixels.size * from / 10 until pixels.size * to / 10).map(::Color)
        fun average(channel: (Color) -> Float) = band.map(channel).average().toFloat()
        return Color(average { it.red }, average { it.green }, average { it.blue })
    }
    return CoverColors(
        main,
        if (second.isVisible()) second.mean() else main,
        counted.map { it.chroma }.average().toFloat(),
        listOf(band(0, 2), band(6, 9)).maxBy { it.luminance() },
    )
}

fun playerScheme(cover: CoverColors, base: ColorScheme): ColorScheme {
    val tint = (cover.strength / 20f).coerceAtMost(1f)
    val vivid = ((cover.strength - 10f) / 10f).coerceIn(0f, 1f)
    val muted = tint(cover.main, cover.main.lightness, cover.main.chroma * tint)
    val pale = tone(muted, 92f, 20f * tint)
    val backdrop = Color.Black.copy(alpha = DARK_SCRIM).compositeOver(cover.behindPlay).luminance()
    val visible = 116f * cbrt(3f * (backdrop + 0.05f) - 0.05f) - 16f
    val own = cover.main.lightness.coerceIn(50f, 99f)
    val lifted = maxOf(own, visible)
    val play = lerp(pale, tint(cover.main, lifted, cover.main.chroma * (100f - lifted) / (100f - own)), vivid)
    val deep = play.lightness < 60f
    return artworkScheme(muted, base).copy(
        primary = play,
        onPrimary = if (deep) Color.White else tone(muted, 18f, 40f * tint),
        secondary = tone(muted, 82f, 48f),
        primaryContainer = tone(muted, if (deep) 18f else 26f, 36f),
        secondaryContainer = tint(cover.second, 78f, 42f * (cover.strength / 4f).coerceAtMost(1f)).copy(alpha = GLASS_ALPHA),
    )
}

private fun seedOf(bitmap: Bitmap): Color =
    if (Build.VERSION.SDK_INT >= 27) {
        Color(WallpaperColors.fromBitmap(bitmap).primaryColor.toArgb())
    } else {
        Color(bitmap.scale(1, 1)[0, 0])
    }

@VisibleForTesting
internal var artworkColorContext: CoroutineContext = Dispatchers.Default

private suspend fun <T> readCover(context: Context, url: String, read: (Bitmap) -> T): T? {
    val loader = SingletonImageLoader.get(context)
    val image = artworkCandidates(url, 128).firstNotNullOfOrNull { candidate ->
        val request = artworkRequest(context, candidate, size = 128).newBuilder().allowHardware(false).build()
        (loader.execute(request) as? SuccessResult)?.image
    } ?: return null
    return withContext(artworkColorContext) { read(image.toBitmap()) }
}

@Composable
fun rememberArtworkScheme(url: String?): ColorScheme = rememberCoverScheme(url, MaterialTheme.colorScheme, ::seedOf, ::artworkScheme)

@Composable
fun rememberPlayerScheme(url: String?): ColorScheme = rememberCoverScheme(
    url,
    MaterialTheme.colorScheme.run { copy(secondary = primary) },
    { seedOf(it) to coverColors(IntArray(it.width * it.height).also { pixels -> it.getPixels(pixels, 0, it.width, 0, 0, it.width, it.height) }) },
) { (seed, cover), base ->
    if (base.isDark) playerScheme(cover, base) else artworkScheme(seed, base).run { copy(secondary = primary) }
}

@Composable
private fun <T> rememberCoverScheme(url: String?, base: ColorScheme, read: (Bitmap) -> T, scheme: (T, ColorScheme) -> ColorScheme): ColorScheme {
    val context = LocalContext.current
    var cover by remember { mutableStateOf<T?>(null) }
    LaunchedEffect(url) { cover = url?.let { readCover(context, it, read) } }
    val target = cover?.let { scheme(it, base) } ?: base
    val spec = MaterialTheme.motionScheme.slowEffectsSpec<Color>()
    @Composable
    fun animate(color: Color) = animateColorAsState(color, spec, label = "artwork color").value
    return target.copy(
        primary = animate(target.primary),
        onPrimary = animate(target.onPrimary),
        secondary = animate(target.secondary),
        primaryContainer = animate(target.primaryContainer),
        onPrimaryContainer = animate(target.onPrimaryContainer),
        secondaryContainer = animate(target.secondaryContainer),
        onSecondaryContainer = animate(target.onSecondaryContainer),
        tertiaryContainer = animate(target.tertiaryContainer),
        onTertiaryContainer = animate(target.onTertiaryContainer),
    )
}
