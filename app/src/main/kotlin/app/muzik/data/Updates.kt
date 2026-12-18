package app.muzik.data

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.security.MessageDigest

data class AppUpdate(val version: String, val notes: String, val apkUrl: String, val sumsUrl: String)

private const val RELEASES = "https://api.github.com/repos/kacigaya/muzik/releases?per_page=20"
private const val DOWNLOADS = "https://github.com/kacigaya/muzik/releases/download/"
private const val MAX_APK_BYTES = 200L * 1024 * 1024
private val RELEASE_TAG = Regex("""v?(\d{1,5})\.(\d{1,5})\.(\d{1,5})(?:-(alpha|beta|rc)\.(\d{1,5}))?""")
private val SHA256 = Regex("[0-9a-f]{64}")

private fun versionKey(version: String): List<Int>? {
    val (major, minor, patch, stage, number) = RELEASE_TAG.matchEntire(version)?.destructured ?: return null
    val rank = when (stage) {
        "alpha" -> 0
        "beta" -> 1
        "rc" -> 2
        else -> 3
    }
    return listOf(major.toInt(), minor.toInt(), patch.toInt(), rank, number.toIntOrNull() ?: 0)
}

private val keyOrder = Comparator<List<Int>> { a, b -> a.zip(b).map { (x, y) -> x.compareTo(y) }.firstOrNull { it != 0 } ?: 0 }

fun newestUpdate(releasesJson: String, current: String): AppUpdate? {
    val installed = versionKey(current) ?: return null
    val releases = JSONArray(releasesJson)
    return (0 until releases.length()).asSequence().map { releases.getJSONObject(it) }
        .filter { !it.optBoolean("draft") }
        .mapNotNull { release ->
            val tag = release.optString("tag_name")
            val key = versionKey(tag)?.takeIf { tag.startsWith("v") } ?: return@mapNotNull null
            if (installed[3] == 3 && key[3] != 3) return@mapNotNull null
            if (keyOrder.compare(key, installed) <= 0) return@mapNotNull null
            val assets = release.optJSONArray("assets") ?: return@mapNotNull null
            fun asset(name: String) = (0 until assets.length()).map { assets.getJSONObject(it) }
                .firstOrNull { it.optString("name") == name }?.optString("browser_download_url")
                ?.takeIf { it == "$DOWNLOADS$tag/$name" }
            val version = tag.removePrefix("v")
            val apk = asset("muzik-$version.apk") ?: return@mapNotNull null
            val sums = asset("SHA256SUMS.txt") ?: return@mapNotNull null
            val notes = release.optString("body").lines().filterNot { it.startsWith("Requires Android") }.joinToString("\n").trim()
            key to AppUpdate(version, notes.take(4_000), apk, sums)
        }
        .maxWithOrNull(compareBy(keyOrder) { it.first })?.second
}

fun expectedSha256(sums: String, file: String): String? = sums.lineSequence()
    .map { it.trim().split(Regex("\\s+")) }
    .firstOrNull { it.size == 2 && it[1].removePrefix("*") == file }
    ?.get(0)?.lowercase()?.takeIf(SHA256::matches)

class UpdateFileProvider : FileProvider()

/** Reads GitHub releases and hands a verified APK to the system installer. Android refuses an update signed with another key. */
class Updates(private val context: Context, client: OkHttpClient, private val userAgent: String) {
    private val client = client.newBuilder().followRedirects(false).build()
    private val dir get() = File(context.cacheDir, "updates")

    suspend fun latest(current: String): AppUpdate? = withContext(Dispatchers.IO) {
        dir.deleteRecursively()
        var page = 1
        var newest: AppUpdate? = null
        do {
            ensureActive()
            val more = get("$RELEASES&page=$page", "application/vnd.github+json", asset = false).use { response ->
                val candidate = newestUpdate(response.peekBody(1024 * 1024).string(), current)
                if (candidate != null && isNewer(candidate, newest)) newest = candidate
                response.headers("Link").any { it.contains("rel=\"next\"") }
            }
            page++
        } while (more && page <= 10)
        newest
    }

    private fun isNewer(candidate: AppUpdate, previous: AppUpdate?): Boolean =
        previous == null || keyOrder.compare(
            requireNotNull(versionKey(candidate.version)),
            requireNotNull(versionKey(previous.version)),
        ) > 0

    suspend fun download(update: AppUpdate, progress: suspend (Float) -> Unit): File {
        var pending: File? = null
        try {
            return withContext(Dispatchers.IO) {
                val name = "muzik-${update.version}.apk"
                val base = "${DOWNLOADS}v${update.version}/"
                if (!RELEASE_TAG.matches("v${update.version}") ||
                    update.sumsUrl != "${base}SHA256SUMS.txt" || update.apkUrl != "$base$name"
                ) throw IOException("Invalid update.")
                val expected = expectedSha256(text(update.sumsUrl, "text/plain", asset = true), name)
                    ?: throw IOException("No checksum for $name.")
                ensureActive()
                val digest = MessageDigest.getInstance("SHA-256")
                val file = get(update.apkUrl, "application/octet-stream", asset = true).use { response ->
                    val total = response.body.contentLength()
                    if (total > MAX_APK_BYTES) throw IOException("The update is too large.")
                    ensureActive()
                    dir.mkdirs()
                    val target = File.createTempFile("muzik-", ".apk", dir).also { pending = it }
                    var read = 0L
                    response.body.byteStream().use { input ->
                        target.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var shown = -1
                            while (true) {
                                ensureActive()
                                val count = input.read(buffer)
                                ensureActive()
                                if (count < 0) break
                                read += count
                                if (read > MAX_APK_BYTES) throw IOException("The update is too large.")
                                digest.update(buffer, 0, count)
                                output.write(buffer, 0, count)
                                val percent = if (total > 0) (read * 100 / total).toInt().coerceAtMost(100) else 0
                                if (percent != shown) {
                                    shown = percent
                                    progress(percent / 100f)
                                }
                            }
                        }
                    }
                    target
                }
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (actual != expected) throw IOException("The downloaded update did not pass its checks.")
                val info = context.packageManager.getPackageArchiveInfo(file.path, 0)
                if (info == null || info.packageName != context.packageName || info.versionCode() <= installedVersionCode()) {
                    throw IOException("The downloaded update did not pass its checks.")
                }
                file
            }
        } catch (cause: Throwable) {
            pending?.delete()
            throw cause
        }
    }

    fun install(file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun installedVersionCode() = context.packageManager.getPackageInfo(context.packageName, 0).versionCode()

    @Suppress("DEPRECATION")
    private fun android.content.pm.PackageInfo.versionCode(): Long = if (Build.VERSION.SDK_INT >= 28) longVersionCode else versionCode.toLong()

    private fun request(url: String, accept: String) = Request.Builder().url(url).header("User-Agent", userAgent).header("Accept", accept).build()

    private fun get(url: String, accept: String, asset: Boolean): Response {
        val request = request(url, accept)
        var response = client.newCall(request).execute()
        if (asset && response.isRedirect) {
            val redirect = response.use { it.header("Location")?.let(request.url::resolve) }
            if (redirect == null || !redirect.isHttps || redirect.port != 443 ||
                redirect.username.isNotEmpty() || redirect.password.isNotEmpty() ||
                redirect.host !in setOf("objects.githubusercontent.com", "release-assets.githubusercontent.com")
            ) throw IOException("Invalid update redirect.")
            response = client.newCall(request.newBuilder().url(redirect).build()).execute()
        }
        if (!response.isSuccessful) {
            response.close()
            throw IOException("HTTP ${response.code}")
        }
        return response
    }

    private fun text(url: String, accept: String, asset: Boolean): String = get(url, accept, asset).use { response ->
        response.peekBody(1024 * 1024).string()
    }
}
