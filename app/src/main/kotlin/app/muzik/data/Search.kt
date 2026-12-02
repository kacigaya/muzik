package app.muzik.data

import java.text.Normalizer

sealed interface TopResult {
    data class ArtistResult(val artist: Artist) : TopResult
    data class AlbumResult(val album: MusicCollection) : TopResult
    data class SongResult(val track: Track) : TopResult
}

private val ACCENTS = Regex("\\p{M}+")

private fun String.searchKey(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD).replace(ACCENTS, "")

fun topResult(query: String, results: SearchResults): TopResult? {
    val key = query.searchKey()
    return results.artists.firstOrNull { it.name.searchKey().equals(key, ignoreCase = true) }?.let(TopResult::ArtistResult)
        ?: results.albums.firstOrNull { it.title.searchKey().equals(key, ignoreCase = true) }?.let(TopResult::AlbumResult)
        ?: results.songs.firstOrNull()?.let(TopResult::SongResult)
        ?: results.albums.firstOrNull()?.let(TopResult::AlbumResult)
        ?: results.artists.firstOrNull()?.let(TopResult::ArtistResult)
}

fun Track.matches(query: String): Boolean = "$title $artist ${album.orEmpty()}".lowercase().contains(query.trim().lowercase())

fun songsBy(artist: String, songs: List<Track>): List<Track> {
    val key = Regex.escape(artist.searchKey().lowercase())
    val credit = Regex("(^|[,&])\\s*$key\\s*([,&]|$)")
    return songs.filter { credit.containsMatchIn(it.artist.searchKey().lowercase()) }
}

internal fun String.recentSearchText(): String = trim().let { text ->
    val limit = if (text.length > 100 && text[99].isHighSurrogate()) 99 else 100
    text.take(limit).trimEnd()
}

internal fun recentSearchHistory(queries: List<String>): List<String> = buildList {
    for (query in queries) {
        val text = query.recentSearchText()
        if (text.isNotEmpty() && none { it.equals(text, ignoreCase = true) }) add(text)
        if (size == 10) break
    }
}

internal fun mergeSearchSuggestions(query: String, recent: List<String>, remote: List<String>): List<String> {
    val text = query.trim()
    if (text.isEmpty()) return emptyList()
    return buildList {
        val matchingRecent = recent.filter { it.startsWith(text, ignoreCase = true) }
        for (suggestion in matchingRecent + remote) {
            val value = suggestion.trim()
            if (value.isNotEmpty() && none { it.equals(value, ignoreCase = true) }) add(value)
            if (size == 8) break
        }
    }
}
