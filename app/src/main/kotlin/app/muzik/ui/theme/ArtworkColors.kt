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
import kotlin.math.hypot

private fun tone(seed: Color, lightness: Float, maxChroma: Float): Color {
    val lab = seed.convert(ColorSpaces.CieLab)
    val chroma = hypot(lab.green, lab.blue)
    val scale = if (chroma > maxChroma) maxChroma / chroma else 1f
    return Color(lightness, lab.green * scale, lab.blue * scale, 1f, ColorSpaces.CieLab).convert(ColorSpaces.Srgb)
}

fun artworkScheme(seed: Color, base: ColorScheme): ColorScheme =
    if (base.surface.luminance() < 0.5f) {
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

private fun seedOf(bitmap: Bitmap): Color =
    if (Build.VERSION.SDK_INT >= 27) {
        Color(WallpaperColors.fromBitmap(bitmap).primaryColor.toArgb())
    } else {
        Color(bitmap.scale(1, 1)[0, 0])
    }

@VisibleForTesting
internal var artworkColorContext: CoroutineContext = Dispatchers.Default

private suspend fun artworkSeed(context: Context, url: String): Color? {
    val loader = SingletonImageLoader.get(context)
    val image = artworkCandidates(url, 128).firstNotNullOfOrNull { candidate ->
        val request = artworkRequest(context, candidate, size = 128).newBuilder().allowHardware(false).build()
        (loader.execute(request) as? SuccessResult)?.image
    } ?: return null
    return withContext(artworkColorContext) { seedOf(image.toBitmap()) }
}

@Composable
fun rememberArtworkScheme(url: String?): ColorScheme {
    val base = MaterialTheme.colorScheme
    val context = LocalContext.current
    var seed by remember { mutableStateOf<Color?>(null) }
    LaunchedEffect(url) { seed = url?.let { artworkSeed(context, it) } }
    val target = seed?.let { artworkScheme(it, base) } ?: base
    val spec = MaterialTheme.motionScheme.slowEffectsSpec<Color>()
    @Composable
    fun animate(color: Color) = animateColorAsState(color, spec, label = "artwork color").value
    return target.copy(
        primary = animate(target.primary),
        onPrimary = animate(target.onPrimary),
        primaryContainer = animate(target.primaryContainer),
        onPrimaryContainer = animate(target.onPrimaryContainer),
        secondaryContainer = animate(target.secondaryContainer),
        onSecondaryContainer = animate(target.onSecondaryContainer),
        tertiaryContainer = animate(target.tertiaryContainer),
        onTertiaryContainer = animate(target.onTertiaryContainer),
    )
}
