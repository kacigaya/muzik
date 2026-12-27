package app.muzik.data.transfer

import android.content.ContentResolver
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import app.muzik.MuzikApp
import app.muzik.data.artwork.trustedArtworkUrl
import app.muzik.data.model.DownloadState
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.model.matches
import app.muzik.data.remote.youtube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jaudiotagger.audio.mp4.Mp4FileReader
import org.jaudiotagger.audio.mp4.Mp4FileWriter
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.mp4.Mp4Tag
import org.jaudiotagger.tag.mp4.field.Mp4TagCoverField
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

private val invalidFilename = Regex("""[\\/:*?"<>|\p{Cntrl}]""")
private const val MAX_COVER_BYTES = 4L * 1024 * 1024
internal data class PreparedExport(val track: Track, val file: File, val coverUnavailable: Boolean)

internal fun exportFilename(track: Track): String {
    val stem = "${track.title} - ${track.artist}".replace(invalidFilename, "_").take(65).trim(' ', '.')
    return "${stem.ifEmpty { "Muzik song" }}.m4a"
}

internal suspend fun MuzikApp.prepareExport(id: String): PreparedExport = withContext(Dispatchers.IO) {
    require(VIDEO_ID.matches(id))
    check(dao.download(id)?.state == DownloadState.DONE)
    val track = checkNotNull(dao.track(id))
    val cached = downloadFile(id)
    val copy = File.createTempFile("muzik-export-", ".m4a", cacheDir)
    var prepared = false
    try {
        cached.copyTo(copy, overwrite = true)
        val cover = exportCover(http, track.thumbnail)
        writeM4aTags(copy, track, cover)
        prepared = true
        PreparedExport(track, copy, cover == null && track.thumbnail != null)
    } finally {
        if (!prepared) copy.delete()
    }
}

internal suspend fun MuzikApp.publishExport(song: PreparedExport, destination: Uri?): String = withContext(Dispatchers.IO) {
    try {
        if (destination != null) {
            require(destination.scheme == ContentResolver.SCHEME_CONTENT)
            try {
                contentResolver.copySong(song.file, destination)
            } catch (cause: Exception) {
                if (DocumentsContract.isDocumentUri(this@publishExport, destination)) {
                    runCatching { DocumentsContract.deleteDocument(contentResolver, destination) }
                }
                throw cause
            }
        } else if (Build.VERSION.SDK_INT >= 29) {
            contentResolver.publishSong(song.file, song.track)
        } else {
            error("Choose a destination for this song.")
        }
        val saved = if (destination == null) "Song exported to Music/Muzik." else "Song exported."
        if (song.coverUnavailable) "$saved Cover art was unavailable." else saved
    } finally {
        song.file.delete()
    }
}

internal fun writeM4aTags(file: File, track: Track, cover: ByteArray?) {
    val audio = Mp4FileReader().read(file)
    val tag = audio.tag as? Mp4Tag ?: Mp4Tag()
    tag.setField(FieldKey.TITLE, track.title)
    tag.setField(FieldKey.ARTIST, track.artist)
    track.album?.let { tag.setField(FieldKey.ALBUM, it) }
    if (cover != null) tag.setField(Mp4TagCoverField(cover))
    audio.tag = tag
    Mp4FileWriter().write(audio)
}

private fun ContentResolver.copySong(file: File, destination: Uri) {
    checkNotNull(openOutputStream(destination, "wt")).use { output ->
        file.inputStream().use { input -> input.copyTo(output) }
    }
}

@RequiresApi(29)
private fun ContentResolver.publishSong(file: File, track: Track) {
    val values = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, exportFilename(track))
        put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
        put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Muzik")
        put(MediaStore.Audio.Media.IS_PENDING, 1)
    }
    val uri = checkNotNull(insert(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values))
    var published = false
    try {
        copySong(file, uri)
        val ready = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
        check(update(uri, ready, null, null) == 1)
        published = true
    } finally {
        if (!published) delete(uri, null, null)
    }
}

private fun exportCover(http: OkHttpClient, thumbnail: String?): ByteArray? {
    val url = trustedArtworkUrl(thumbnail) ?: return null
    val request = Request.Builder().url(url).header("User-Agent", YouTube.USER_AGENT).build()
    return try {
        http.newBuilder().followRedirects(false).build().newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val input = response.body.source()
            if (input.request(MAX_COVER_BYTES + 1)) return null
            val encoded = input.readByteArray()
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(encoded, 0, encoded.size, options)
            if (options.outWidth <= 0 || options.outHeight <= 0) return null
            var downsample = 1
            while (maxOf(options.outWidth, options.outHeight) / downsample > 512) downsample *= 2
            options.inSampleSize = downsample
            options.inJustDecodeBounds = false
            val bitmap = BitmapFactory.decodeByteArray(encoded, 0, encoded.size, options) ?: return null
            try {
                val cover = ByteArrayOutputStream()
                if (bitmap.compress(Bitmap.CompressFormat.JPEG, 90, cover)) cover.toByteArray() else null
            } finally {
                bitmap.recycle()
            }
        }
    } catch (_: IOException) {
        null
    }
}
