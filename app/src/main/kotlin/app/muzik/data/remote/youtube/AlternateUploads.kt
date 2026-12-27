package app.muzik.data.remote.youtube

import app.muzik.data.model.Pick
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.model.matches
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType

private const val MAX_ALTERNATE_TRIES = 6

/** Whole albums can be YouTube Music Premium only; play a matching public upload instead. */
private val ALTERNATE_REJECTS = setOf(
    "slowed", "reverb", "nightcore", "sped", "hour", "hours", "live", "cover", "covers",
    "remix", "instrumental", "karaoke", "reaction", "concert", "festival", "tour", "fancam",
)

private const val MAX_ALTERNATE_DRIFT = 60L

internal fun alternateQuery(track: Track): String =
    listOf(track.artist.takeUnless { it.isBlank() || it == "Unknown artist" }, track.title)
        .filterNotNull().joinToString(" ")

internal fun videoSearch(query: String): List<StreamInfoItem> {
    val service = ServiceList.YouTube
    return SearchInfo.getInfo(service, service.searchQHFactory.fromQuery(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), ""))
        .relatedItems.filterIsInstance<StreamInfoItem>()
}

internal fun alternatePicks(track: Track, items: List<StreamInfoItem>): List<String> {
    val words = normalizedWords(track.title)
    if (words.isEmpty() || (words.size <= 2 && track.durationSeconds == 0L)) return emptyList()
    val artist = track.artist.takeUnless { it.isBlank() || it == "Unknown artist" }?.let(::normalizedWords)
    val rejects = ALTERNATE_REJECTS - words - (artist ?: emptySet())
    val wanted = track.durationSeconds
    data class Pick(
        val id: String,
        val verifiedArtist: Boolean,
        val fromArtist: Boolean,
        val version: Int,
        val views: Long,
        val diff: Long,
    )
    val priority = compareBy<Pick>({ !it.verifiedArtist }, { !it.fromArtist }, { it.version })
        .thenByDescending { it.views }
        .thenBy { it.diff }
    return items.mapNotNull item@{ item ->
        if (item.streamType == StreamType.LIVE_STREAM) return@item null
        val id = item.url?.toHttpUrlOrNull()?.queryParameter("v")?.takeIf { VIDEO_ID.matches(it) } ?: return@item null
        if (id == track.id) return@item null
        val name = normalizedWords(item.name)
        val channel = item.uploaderName.orEmpty()
        val uploader = normalizedWords(channel)
        val fromArtist = artist != null && (artist == uploader || artist == normalizedWords(channel.replace(ARTIST_AFFIX, "")))
        if (words.any { it !in name }) return@item null
        if (!fromArtist && artist?.any { it !in name && it !in uploader } == true) return@item null
        if ((name + uploader).any { it in rejects }) return@item null
        val duration = item.duration.coerceAtLeast(0)
        val diff = if (wanted > 0 && duration > 0) {
            val drift = kotlin.math.abs(duration - wanted)
            if (drift > MAX_ALTERNATE_DRIFT || duration !in wanted * 7 / 10..wanted * 14 / 10) return@item null
            drift
        } else {
            Long.MAX_VALUE
        }
        val version = when {
            "audio" in name -> 0
            "lyric" in name || "lyrics" in name -> 1
            "paroles" in name -> 2
            else -> 3
        }
        Pick(id, fromArtist && item.isUploaderVerified, fromArtist, version, item.viewCount.coerceAtLeast(0), diff)
    }.sortedWith(priority).take(MAX_ALTERNATE_TRIES).map { it.id }
}
