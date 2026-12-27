package app.muzik.ui.search

import android.content.SharedPreferences
import androidx.core.content.edit
import app.muzik.data.database.MusicDao
import app.muzik.data.discovery.recentSearchHistory
import app.muzik.data.discovery.recentSearchText
import app.muzik.data.model.Artist
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.Track
import app.muzik.data.model.matches
import app.muzik.data.remote.youtube.SearchResults
import app.muzik.ui.Loadable
import app.muzik.ui.UI_ONLY
import app.muzik.ui.load
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

internal class SearchModel(
    private val scope: CoroutineScope,
    private val dao: MusicDao,
    private val preferences: SharedPreferences,
    downloadedTracks: Flow<List<Track>>,
    private val searchMusic: suspend (String) -> SearchResults,
    private val searchSongs: suspend (String) -> List<Track>,
    private val searchAlbums: suspend (String) -> List<MusicCollection>,
    private val findArtists: suspend (String) -> List<Artist>,
    private val suggestSearch: suspend (String) -> List<String>,
) {
    private val _results = MutableStateFlow<Loadable<SearchResults>>(Loadable.Idle)
    val results: StateFlow<Loadable<SearchResults>> = _results.asStateFlow()
    private var searchJob: Job? = null
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    private val _recent = MutableStateFlow(recentSearchHistory(runCatching {
        Json.decodeFromString<List<String>>(preferences.getString("recent", null) ?: "[]")
    }.getOrDefault(emptyList())))
    val recent: StateFlow<List<String>> = _recent.asStateFlow()
    private val _preview = MutableStateFlow(SearchPreviewState())
    val preview: StateFlow<SearchPreviewState> = _preview.asStateFlow()
    private var suggestJob: Job? = null

    val downloadMatches: StateFlow<List<Track>> = combine(_results, _query, downloadedTracks) { search, query, tracks ->
        if (search !is Loadable.Failed || query.isBlank()) emptyList() else tracks.filter { it.matches(query) }
    }.stateIn(scope, UI_ONLY, emptyList())

    fun submit(query: String) {
        val text = query.trim()
        if (text.isEmpty()) return
        val complete = _results.value is Loadable.Ready && _query.value == text
        suggest("")
        saveRecent(recentSearchHistory(listOf(text) + _recent.value))
        if (complete) return
        searchJob?.cancel()
        _results.value = Loadable.Loading
        _query.value = text
        searchJob = scope.launch {
            val result = load { searchMusic(text) }
            ensureActive()
            _results.value = result
        }
    }

    fun clear() {
        suggest("")
        searchJob?.cancel()
        _query.value = ""
        _results.value = Loadable.Idle
    }

    fun removeRecent(query: String) {
        val text = query.recentSearchText()
        saveRecent(_recent.value.filterNot { it.equals(text, ignoreCase = true) })
    }

    fun clearRecent() {
        saveRecent(emptyList())
    }

    private fun saveRecent(queries: List<String>) {
        if (queries.isNotEmpty() && queries == _recent.value) return
        preferences.edit {
            if (queries.isEmpty()) remove("recent") else putString("recent", Json.encodeToString(queries))
        }
        _recent.value = queries
    }

    fun suggest(query: String) {
        val text = query.recentSearchText()
        if (_preview.value.query == text) return
        suggestJob?.cancel()
        if (text.isEmpty()) {
            _preview.value = SearchPreviewState()
            return
        }
        val complete = (_results.value as? Loadable.Ready)?.value?.takeIf { _query.value == text }
        _preview.value = SearchPreviewState(
            query = text,
            library = Loadable.Loading,
            songs = complete?.let { Loadable.Ready(it.songs) } ?: Loadable.Loading,
            albums = complete?.let { Loadable.Ready(it.albums) } ?: Loadable.Loading,
            artists = complete?.let { Loadable.Ready(it.artists) } ?: Loadable.Loading,
            terms = Loadable.Loading,
        )
        suggestJob = scope.launch {
            launch {
                val library = load { dao.searchLibrary(text).take(3) }
                ensureActive()
                _preview.update { it.copy(library = library) }
            }
            delay(250)
            if (complete == null) {
                launch {
                    val songs = load { searchSongs(text) }
                    ensureActive()
                    _preview.update { it.copy(songs = songs) }
                }
                launch {
                    val albums = load { searchAlbums(text) }
                    ensureActive()
                    _preview.update { it.copy(albums = albums) }
                }
                launch {
                    val artists = load { findArtists(text) }
                    ensureActive()
                    _preview.update { it.copy(artists = artists) }
                }
            }
            val terms = load { suggestSearch(text) }
            ensureActive()
            _preview.update { it.copy(terms = terms) }
        }
    }
}
