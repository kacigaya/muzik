package app.muzik.data.artwork

import app.muzik.data.model.VIDEO_ID
import app.muzik.data.model.matches
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun trustedArtworkUrl(value: String?): String? {
    val url = value?.toHttpUrlOrNull() ?: return null
    if (!url.isHttps || url.port != 443 || url.username.isNotEmpty() || url.password.isNotEmpty()) return null
    return url.toString().takeIf {
        url.host.endsWith(".ytimg.com") || url.host in SIZED_ARTWORK_HOSTS
    }
}

private val SIZED_ARTWORK_HOSTS = setOf("lh3.googleusercontent.com", "yt3.googleusercontent.com", "yt3.ggpht.com")
private val SIZED_ARTWORK = Regex("=w(\\d{1,5})-h(\\d{1,5})([-a-z0-9]*)$")
private val SQUARE_ARTWORK = Regex("=s(\\d{1,5})([-a-z0-9]*)$")
private val ARTWORK_SIZES = listOf(226, 544, 1200)
private val VIDEO_ARTWORK = Regex("/vi/([^/]+)/(maxresdefault|hq720|sddefault|hqdefault|mqdefault|default)\\.jpg")

internal fun isSquareCover(url: String): Boolean {
    val parsed = url.toHttpUrlOrNull() ?: return false
    if (parsed.host !in SIZED_ARTWORK_HOSTS) return false
    val size = SIZED_ARTWORK.find(parsed.encodedPath)?.groupValues
    return size?.let { it[1] == it[2] } ?: SQUARE_ARTWORK.containsMatchIn(parsed.encodedPath)
}

private fun videoArtwork(url: HttpUrl): MatchResult? =
    VIDEO_ARTWORK.matchEntire(url.encodedPath)?.takeIf {
        url.host == "i.ytimg.com" && VIDEO_ID.matches(it.groupValues[1])
    }

private fun resizedArtworkPath(path: String, size: Int): String {
    SIZED_ARTWORK.find(path)?.let { match ->
        val (width, height, flags) = match.destructured
        val scaledHeight = (size.toLong() * height.toLong() / width.toLong().coerceAtLeast(1)).coerceIn(1L, size * 4L)
        return path.replaceRange(match.range, "=w$size-h$scaledHeight$flags")
    }
    return SQUARE_ARTWORK.find(path)?.let { path.replaceRange(it.range, "=s$size${it.groupValues[2]}") } ?: path
}

fun artworkCandidates(url: String?, px: Int): List<String> {
    if (url == null) return emptyList()
    val parsed = trustedArtworkUrl(url)?.toHttpUrlOrNull() ?: return listOf(url)
    if (parsed.host in SIZED_ARTWORK_HOSTS) {
        val size = ARTWORK_SIZES.firstOrNull { it >= px } ?: ARTWORK_SIZES.last()
        val path = parsed.encodedPath
        val resizedUrls = ARTWORK_SIZES.asReversed().filter { it <= size }.map {
            val resized = resizedArtworkPath(path, it)
            if (resized == path) url else parsed.newBuilder().encodedPath(resized).build().toString()
        }
        return (resizedUrls + url).distinct()
    }
    val id = videoArtwork(parsed)?.groupValues?.get(1) ?: return listOf(url)
    val variants = buildList {
        if (px > 360) addAll(listOf("maxresdefault", "hq720"))
        if (px > 268) add("sddefault")
        add("hqdefault")
    }
    return (variants.map { "https://i.ytimg.com/vi/$id/$it.jpg" } + url).distinct()
}

data class ArtworkCrop(val left: Float = 0f, val top: Float = 0f, val right: Float = 1f, val bottom: Float = 1f)

fun artworkCrop(url: String): ArtworkCrop {
    val parsed = trustedArtworkUrl(url)?.toHttpUrlOrNull() ?: return ArtworkCrop()
    if (parsed.queryParameter("sqp") != null) return ArtworkCrop()
    return when (videoArtwork(parsed)?.groupValues?.get(2)) {
        "sddefault" -> ArtworkCrop(top = 60f / 480, bottom = 420f / 480)
        "hqdefault" -> ArtworkCrop(top = 46f / 360, bottom = 314f / 360)
        else -> ArtworkCrop()
    }
}

fun isVideoFrame(url: String): Boolean = trustedArtworkUrl(url)?.toHttpUrlOrNull()?.let(::videoArtwork) != null

fun artworkUrl(url: String?, px: Int): String? =
    if (url?.toHttpUrlOrNull()?.host in SIZED_ARTWORK_HOSTS) artworkCandidates(url, px).firstOrNull() else url

internal fun mediaArtworkUrl(url: String?, px: Int): String? {
    val parsed = trustedArtworkUrl(url)?.toHttpUrlOrNull() ?: return null
    val artwork = videoArtwork(parsed) ?: return artworkUrl(url, px)
    val (id, variant) = artwork.destructured
    return when (variant) {
        "maxresdefault", "hq720", "sddefault" -> url
        else -> "https://i.ytimg.com/vi/$id/hqdefault.jpg"
    }
}
