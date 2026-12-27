package app.muzik.download.fetch

import app.muzik.data.remote.youtube.YouTube
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

private const val CHUNK_BYTES = 4L * 1024 * 1024

private const val MAX_BYTES = 300L * 1024 * 1024

internal class FileTooLargeException : IOException("The file is too large.")

internal const val ALTERNATE_SUFFIX = ".alternate.m4a"

internal fun alternateFile(target: File) = File(target.parentFile, target.nameWithoutExtension + ALTERNATE_SUFFIX)

fun partialFile(target: File) = File(target.parentFile, target.name.replace(ALTERNATE_SUFFIX, ".m4a") + ".part")

// Small ranges keep googlevideo from throttling one long response.
suspend fun fetchInChunks(client: OkHttpClient, url: String, target: File, maxBytes: Long = MAX_BYTES, onProgress: suspend (Float) -> Unit = {}) {
    val partial = partialFile(target)
    partial.delete()
    var position = 0L
    var total = -1L
    partial.outputStream().use { output ->
        while (total < 0 || position < total) {
            currentCoroutineContext().ensureActive()
            val request = Request.Builder().url(url)
                .header("User-Agent", YouTube.mediaUserAgent)
                .header("Range", "bytes=$position-${position + CHUNK_BYTES - 1}")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code != 206 && !(response.code == 200 && position == 0L)) throw IOException("Media request failed (${response.code}).")
                val written = response.body.byteStream().copyTo(output, maxBytes - position + 1)
                if (written == 0L) throw IOException("Empty media response.")
                position += written
                total = if (response.code == 200) position else contentRangeTotal(response.header("Content-Range")) ?: throw IOException("Missing Content-Range.")
                if (total > maxBytes || position > maxBytes) throw FileTooLargeException()
                if (position > total) throw IOException("Invalid media length.")
            }
            onProgress(position.toFloat() / total)
        }
    }
    if (!partial.renameTo(target)) throw IOException("Could not save the file.")
}

private fun InputStream.copyTo(output: OutputStream, limit: Long): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var copied = 0L
    while (copied < limit) {
        val read = read(buffer, 0, minOf(buffer.size.toLong(), limit - copied).toInt())
        if (read < 0) break
        output.write(buffer, 0, read)
        copied += read
    }
    return copied
}

fun contentRangeTotal(header: String?): Long? = header?.substringAfterLast('/', "")?.toLongOrNull()
