package app.muzik.ui

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import android.content.SharedPreferences
import app.muzik.download.forgetFollowStatus
import app.muzik.download.followStatus
import app.muzik.download.FollowStatus
import app.muzik.download.FOLLOW_STATUS
import android.app.Application
import android.content.Context
import android.content.ComponentName
import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.muzik.BuildConfig
import app.muzik.MuzikApp
import app.muzik.data.AppUpdate
import app.muzik.data.Artist
import app.muzik.data.ArtistPage
import app.muzik.data.CHANNEL_ID
import app.muzik.data.DownloadState
import app.muzik.data.Hidden
import app.muzik.data.HiddenKind
import app.muzik.data.ImportReview
import app.muzik.data.LEARN_FROM_SKIPS
import app.muzik.data.Lyrics
import app.muzik.data.Mix
import app.muzik.data.MusicCollection
import app.muzik.data.NEW_ARTISTS
import app.muzik.data.Playlist
import app.muzik.data.PlaylistLink
import app.muzik.data.PreparedExport
import app.muzik.data.RECOMMENDATION_PREFS
import app.muzik.data.Recommendations
import app.muzik.data.SearchResults
import app.muzik.data.Seed
import app.muzik.data.Track
import app.muzik.data.TrackStats
import app.muzik.data.VIDEO_ID
import app.muzik.data.YouTube
import app.muzik.data.decodeBackup
import app.muzik.data.encode
import app.muzik.data.exportFilename
import app.muzik.data.matchImport
import app.muzik.data.ImportProgress
import app.muzik.data.matches
import app.muzik.data.parsePlaylistLink
import app.muzik.data.prepareExport
import app.muzik.data.publishExport
import app.muzik.data.readPlaylistCsv
import app.muzik.data.readSpotifyPlaylist
import app.muzik.data.recentSearchHistory
import app.muzik.data.recentSearchText
import app.muzik.data.recommend
import app.muzik.data.recommendationSeeds
import app.muzik.data.toHidden
import app.muzik.playback.toMediaItem
import app.muzik.playback.toTrack
import app.muzik.playback.PlaybackService
import app.muzik.playback.Sleep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException

sealed interface Loadable<out T> {
    data object Idle : Loadable<Nothing>
    data object Loading : Loadable<Nothing>
    data class Ready<T>(val value: T) : Loadable<T>
    data class Failed(val message: String) : Loadable<Nothing>
}

sealed interface UpdateState {
    data object None : UpdateState
    data class Available(val update: AppUpdate) : UpdateState
    data class Downloading(val update: AppUpdate, val progress: Float) : UpdateState
    data class Failed(val update: AppUpdate) : UpdateState
}

private const val UPDATE_CHECK_INTERVAL_MS = 12 * 60 * 60 * 1000L
private const val SUGGESTIONS_MAX_AGE_MS = 60 * 60 * 1000L
private val ARTIST_WHITESPACE = Regex("[\\p{Z}\\s]+")
private val ARTIST_CREDIT_SEPARATOR = Regex(", | & | x | feat\\. | ft\\. ", RegexOption.IGNORE_CASE)
private val ARTIST_AFFIX = Regex("^Official |(?: - (?:Topic|Official|Officiel)| Official|VEVO)+$", RegexOption.IGNORE_CASE)

private fun String.artistName() = replace(ARTIST_WHITESPACE, " ").trim()

data class PlayerState(
    val queue: List<Track> = emptyList(),
    val index: Int = -1,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val error: String? = null,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val hasNext: Boolean = false,
    val shuffled: Boolean = false,
    val step: Int = 0,
) {
    val current: Track? get() = queue.getOrNull(index)
}

data class PlaybackPosition(val trackId: String = "", val ms: Long = 0)

private suspend fun <T> load(block: suspend () -> T): Loadable<T> = try {
    Loadable.Ready(block())
} catch (cause: CancellationException) {
    throw cause
} catch (cause: Exception) {
    val message = when (val detail = cause.message) {
        "Invalid artist.", "Invalid collection.", "Invalid video ID.",
        "YouTube asked for a CAPTCHA.", "Could not get playlist info", "timeout" -> detail
        else -> "Details omitted."
    }
    Log.w("MuzikLoad", "${cause.javaClass.name}: $message")
    Loadable.Failed("YouTube did not answer. Check your connection and try again.")
}

fun playbackMessage(error: Throwable): String {
    val causes = generateSequence(error) { it.cause }.toList()
    return when {
        causes.any { it is SignInConfirmNotBotException } ->
            "YouTube blocked this network. Try another network, such as mobile data."
        causes.any { it is ContentNotAvailableException } -> "This track is not available."
        else -> "Could not play this track. Check your connection and try again."
    }
}

private const val MAX_LYRICS_OFFSET = 30_000L

fun nextRepeatMode(mode: Int): Int = when (mode) {
    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
    else -> Player.REPEAT_MODE_OFF
}

fun restoreOrder(current: List<String>, original: List<String>): List<Int> {
    val rank = original.withIndex().groupBy({ it.value }, { it.index })
    val used = mutableMapOf<String, Int>()
    val keys = current.mapIndexed { index, id ->
        val seen = used.merge(id, 1, Int::plus)!! - 1
        rank[id]?.getOrNull(seen) ?: (original.size + index)
    }
    return current.indices.sortedBy { keys[it] }
}

private val UI_ONLY = SharingStarted.WhileSubscribed(5_000)

class MuzikViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MuzikApp
    private val dao = app.dao
    private var controller: MediaController? = null
    private var unshuffled: List<String>? = null

    private val _player = MutableStateFlow(PlayerState())
    val player: StateFlow<PlayerState> = _player.asStateFlow()
    private val _position = MutableStateFlow(PlaybackPosition())
    val position: StateFlow<PlaybackPosition> = _position.asStateFlow()

    private val _search = MutableStateFlow<Loadable<SearchResults>>(Loadable.Idle)
    val search: StateFlow<Loadable<SearchResults>> = _search.asStateFlow()
    private var searchJob: Job? = null
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val searchPreferences = app.getSharedPreferences("search", Context.MODE_PRIVATE)
    private val _recentSearches = MutableStateFlow(recentSearchHistory(runCatching {
        Json.decodeFromString<List<String>>(searchPreferences.getString("recent", null) ?: "[]")
    }.getOrDefault(emptyList())))
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()
    private val _searchPreview = MutableStateFlow(SearchPreviewState())
    internal val searchPreview = _searchPreview.asStateFlow()
    private var suggestJob: Job? = null

    private val _collection = MutableStateFlow<Loadable<List<Track>>>(Loadable.Idle)
    val collection: StateFlow<Loadable<List<Track>>> = _collection.asStateFlow()
    private var collectionJob: Job? = null

    private val _artist = MutableStateFlow<Loadable<ArtistPage>>(Loadable.Idle)
    val artist: StateFlow<Loadable<ArtistPage>> = _artist.asStateFlow()
    private var artistJob: Job? = null
    private val artistCache = object : LinkedHashMap<String, Artist?>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Artist?>) = size > 64
    }

    private val _suggestions = MutableStateFlow<Loadable<Recommendations>>(Loadable.Idle)
    val suggestions: StateFlow<Loadable<Recommendations>> = _suggestions.asStateFlow()
    private var suggestionsLoadedAt: Long? = null
    private var suggestionsJob: Job? = null
    private var lastRecent: List<Track> = emptyList()
    private var lastSeeds: List<Seed> = emptyList()
    private val _mix = MutableStateFlow<Loadable<Mix>>(Loadable.Idle)
    val mix: StateFlow<Loadable<Mix>> = _mix.asStateFlow()
    private var mixJob: Job? = null
    private val recommendationPreferences = app.getSharedPreferences(RECOMMENDATION_PREFS, Context.MODE_PRIVATE)
    private val _learnFromSkips = MutableStateFlow(recommendationPreferences.getBoolean(LEARN_FROM_SKIPS, true))
    val learnFromSkips: StateFlow<Boolean> = _learnFromSkips.asStateFlow()
    private val _newArtists = MutableStateFlow(recommendationPreferences.getBoolean(NEW_ARTISTS, true))
    val newArtists: StateFlow<Boolean> = _newArtists.asStateFlow()
    private val radioCache = object : LinkedHashMap<String, List<Track>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Track>>) = size > 32
    }

    private val _lyrics = MutableStateFlow<Loadable<Lyrics?>>(Loadable.Idle)
    val lyrics: StateFlow<Loadable<Lyrics?>> = _lyrics.asStateFlow()
    private var lyricsFor: String? = null
    private val offsets = app.getSharedPreferences("lyrics_offsets", Context.MODE_PRIVATE)
    private val _lyricsOffset = MutableStateFlow(0L)
    val lyricsOffset: StateFlow<Long> = _lyricsOffset.asStateFlow()

    @VisibleForTesting internal var searchMusic: suspend (String) -> SearchResults = YouTube::search
    @VisibleForTesting internal var searchAlbums: suspend (String) -> List<MusicCollection> = YouTube::searchAlbums
    @VisibleForTesting internal var suggestSearch: suspend (String) -> List<String> = YouTube::suggestions
    @VisibleForTesting internal var collectionTracks: suspend (MusicCollection) -> List<Track> = YouTube::tracks
    @VisibleForTesting internal var artistPage: suspend (Artist) -> ArtistPage = YouTube::artist
    @VisibleForTesting internal var findArtists: suspend (String) -> List<Artist> = YouTube::searchArtists
    @VisibleForTesting internal var now: () -> Long = SystemClock::elapsedRealtime
    @VisibleForTesting internal var relatedTracks: suspend (Track) -> List<Track> = YouTube::radio
    @VisibleForTesting internal var findLyrics: suspend (Track) -> Lyrics? = app.lyrics::lyrics
    @VisibleForTesting internal var importYouTube: suspend (String) -> ImportReview = YouTube::importPlaylist
    @VisibleForTesting internal var searchSongs: suspend (String) -> List<Track> = YouTube::searchSongs

    @VisibleForTesting internal fun showPlayer(state: PlayerState) {
        _player.value = state
    }

    val likes = dao.likes().stateIn(viewModelScope, UI_ONLY, emptyList())
    val likedIds = dao.likedIds().map { it.toSet() }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val playlists = dao.playlists().stateIn(viewModelScope, UI_ONLY, emptyList())
    private val followPreferences = app.getSharedPreferences(FOLLOW_STATUS, Context.MODE_PRIVATE)
    val followStatuses: StateFlow<Map<String, FollowStatus>> = callbackFlow {
        val read = { trySend(followStatus(followPreferences.all, System.currentTimeMillis())) }
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> read() }
        read()
        followPreferences.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { followPreferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }.stateIn(viewModelScope, UI_ONLY, emptyMap())
    val downloads = dao.downloads().map { rows -> rows.associate { it.trackId to it.state } }
        .stateIn(viewModelScope, UI_ONLY, emptyMap<String, DownloadState>())
    val downloadedTracks = dao.downloadedTracks().stateIn(viewModelScope, UI_ONLY, emptyList())
    val downloadMatches: StateFlow<List<Track>> = combine(_search, _searchQuery, downloadedTracks) { search, query, tracks ->
        if (search !is Loadable.Failed || query.isBlank()) emptyList() else tracks.filter { it.matches(query) }
    }.stateIn(viewModelScope, UI_ONLY, emptyList())
    val follows = dao.follows().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val _backup = MutableStateFlow<Loadable<String>>(Loadable.Idle)
    val backup = _backup.asStateFlow()

    fun clearBackupStatus() {
        if (_backup.value != Loadable.Loading) _backup.value = Loadable.Idle
    }

    fun saveBackup(uri: Uri) = runBackup(uri, "Could not save the backup.") {
        val bytes = dao.backupLibrary().encode()
        checkNotNull(app.contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
        "Backup saved."
    }

    fun restoreBackup(uri: Uri) = runBackup(uri, "Could not restore this backup.") {
        val backup = checkNotNull(app.contentResolver.openInputStream(uri)).decodeBackup()
        dao.restoreLibrary(backup.library)
        withContext(Dispatchers.Main) { refreshRecommendations() }
        when (backup.skipped) {
            0 -> "Backup merged into your library."
            1 -> "Backup merged. Skipped one invalid or duplicate entry."
            else -> "Backup merged. Skipped ${backup.skipped} invalid or duplicate entries."
        }
    }

    private fun runBackup(uri: Uri, error: String, action: suspend () -> String) {
        if (_backup.value == Loadable.Loading) return
        _backup.value = Loadable.Loading
        viewModelScope.launch {
            _backup.value = try {
                require(uri.scheme == ContentResolver.SCHEME_CONTENT)
                Loadable.Ready(withContext(Dispatchers.IO) { action() })
            } catch (cause: CancellationException) {
                throw cause
            } catch (_: Exception) {
                Loadable.Failed(error)
            }
        }
    }
    private val _recentlyPlayed = MutableStateFlow<List<Track>>(emptyList())
    val recentlyPlayed: StateFlow<List<Track>> = _recentlyPlayed.asStateFlow()
    private val _historyLoaded = MutableStateFlow(false)
    val historyLoaded: StateFlow<Boolean> = _historyLoaded.asStateFlow()
    val mostPlayed = dao.mostPlayed().stateIn(viewModelScope, UI_ONLY, emptyList())
    val playedArtists = dao.playedArtists().stateIn(viewModelScope, UI_ONLY, emptyList())
    val hidden = dao.hidden().stateIn(viewModelScope, UI_ONLY, emptyList())

    init {
        viewModelScope.launch {
            dao.recentlyPlayed().collect {
                _recentlyPlayed.value = it
                _historyLoaded.value = true
            }
        }
        viewModelScope.launch { likedIds.drop(1).collect { refreshRecommendations() } }
    }

    val sleep: StateFlow<Sleep> = app.sleep.asStateFlow()

    fun setSleep(sleep: Sleep) {
        app.sleep.value = sleep
    }

    fun playlistTracks(id: Long) = dao.playlistTracks(id)

    private var connection: Job? = null

    fun connect() {
        if (connection != null) return
        connection = viewModelScope.launch {
            val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
            val future = MediaController.Builder(app, token).buildAsync()
            try {
                val connected = future.await()
                controller = connected
                connected.addListener(object : Player.Listener {
                    override fun onEvents(player: Player, events: Player.Events) = sync()
                    override fun onPlayerError(error: PlaybackException) {
                        _player.value = _player.value.copy(error = playbackMessage(error))
                    }
                })
                sync()
                _player.map { it.playing }.distinctUntilChanged().collectLatest { playing ->
                    while (playing) {
                        delay(500)
                        _position.value = PlaybackPosition(connected.currentMediaItem?.mediaId.orEmpty(), connected.currentPosition)
                    }
                }
            } finally {
                controller = null
                MediaController.releaseFuture(future)
            }
        }
    }

    fun disconnect() {
        connection?.cancel()
        connection = null
    }

    override fun onCleared() {
        pendingExport?.file?.delete()
    }

    private fun sync() {
        val player = controller ?: return
        val queue = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toTrack() }
        val index = if (queue.isEmpty()) -1 else player.currentMediaItemIndex
        val before = _player.value
        val step = when {
            index == before.index -> before.step
            now() - skip.second < 1_000 -> skip.first
            else -> 0
        }
        if (index != before.index) skip = 0 to 0L
        _player.value = PlayerState(
            queue = queue,
            index = index,
            playing = player.isPlaying,
            buffering = player.playbackState == Player.STATE_BUFFERING,
            positionMs = player.currentPosition,
            durationMs = player.duration.takeIf { it > 0 } ?: (queue.getOrNull(player.currentMediaItemIndex)?.durationSeconds ?: 0) * 1000,
            error = player.playerError?.let(::playbackMessage),
            repeatMode = player.repeatMode,
            hasNext = player.hasNextMediaItem(),
            shuffled = unshuffled != null,
            step = step,
        )
        _position.value = PlaybackPosition(queue.getOrNull(index)?.id.orEmpty(), player.currentPosition)
    }

    fun search(query: String) {
        val text = query.trim()
        if (text.isEmpty()) return
        val complete = _search.value is Loadable.Ready && _searchQuery.value == text
        suggest("")
        saveRecentSearches(recentSearchHistory(listOf(text) + _recentSearches.value))
        if (complete) return
        searchJob?.cancel()
        _search.value = Loadable.Loading
        _searchQuery.value = text
        searchJob = viewModelScope.launch {
            val result = load { searchMusic(text) }
            ensureActive()
            _search.value = result
        }
    }

    fun clearSearch() {
        suggest("")
        searchJob?.cancel()
        _searchQuery.value = ""
        _search.value = Loadable.Idle
    }

    fun removeRecentSearch(query: String) {
        val text = query.recentSearchText()
        saveRecentSearches(_recentSearches.value.filterNot { it.equals(text, ignoreCase = true) })
    }

    fun clearRecentSearches() {
        saveRecentSearches(emptyList())
    }

    private fun saveRecentSearches(queries: List<String>) {
        if (queries.isNotEmpty() && queries == _recentSearches.value) return
        searchPreferences.edit {
            if (queries.isEmpty()) remove("recent") else putString("recent", Json.encodeToString(queries))
        }
        _recentSearches.value = queries
    }

    fun suggest(query: String) {
        val text = query.recentSearchText()
        if (_searchPreview.value.query == text) return
        suggestJob?.cancel()
        if (text.isEmpty()) {
            _searchPreview.value = SearchPreviewState()
            return
        }
        val complete = (_search.value as? Loadable.Ready)?.value?.takeIf { _searchQuery.value == text }
        _searchPreview.value = SearchPreviewState(
            query = text,
            library = Loadable.Loading,
            songs = complete?.let { Loadable.Ready(it.songs) } ?: Loadable.Loading,
            albums = complete?.let { Loadable.Ready(it.albums) } ?: Loadable.Loading,
            artists = complete?.let { Loadable.Ready(it.artists) } ?: Loadable.Loading,
            terms = Loadable.Loading,
        )
        suggestJob = viewModelScope.launch {
            launch {
                val library = load { dao.searchLibrary(text).take(3) }
                ensureActive()
                _searchPreview.update { it.copy(library = library) }
            }
            delay(250)
            if (complete == null) {
                launch {
                    val songs = load { searchSongs(text) }
                    ensureActive()
                    _searchPreview.update { it.copy(songs = songs) }
                }
                launch {
                    val albums = load { searchAlbums(text) }
                    ensureActive()
                    _searchPreview.update { it.copy(albums = albums) }
                }
                launch {
                    val artists = load { findArtists(text) }
                    ensureActive()
                    _searchPreview.update { it.copy(artists = artists) }
                }
            }
            val terms = load { suggestSearch(text) }
            ensureActive()
            _searchPreview.update { it.copy(terms = terms) }
        }
    }

    fun openCollection(collection: MusicCollection) {
        collectionJob?.cancel()
        collectionJob = viewModelScope.launch {
            _collection.value = Loadable.Loading
            _collection.value = load { collectionTracks(collection) }
        }
    }

    fun openArtist(artist: Artist) {
        artistJob?.cancel()
        artistJob = viewModelScope.launch {
            _artist.value = Loadable.Loading
            _artist.value = load { artistPage(artist) }
        }
    }

    suspend fun artistOf(track: Track): Artist? {
        val name = track.artist.artistName()
        if (name.isEmpty()) return null
        val key = name.lowercase()
        synchronized(artistCache) {
            if (key in artistCache) return artistCache[key]
        }

        val firstCredit = ARTIST_CREDIT_SEPARATOR.split(name, limit = 2).first()
        val names = listOf(name, firstCredit)
        val queries = (names + names.map { it.replace(ARTIST_AFFIX, "").trim() })
            .filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        val result = load {
            var fallback: Artist? = null
            for (query in queries) {
                val normalizedQuery = query.lowercase()
                val results = findArtists(query).filter { CHANNEL_ID.matches(it.id) }
                results.firstOrNull { it.name.artistName().lowercase() == normalizedQuery }?.let { return@load it }
                if (fallback == null) {
                    fallback = results.firstOrNull()?.takeIf {
                        val candidate = it.name.artistName().lowercase()
                        candidate.isNotEmpty() && (candidate.contains(normalizedQuery) || normalizedQuery.contains(candidate))
                    }
                }
            }
            fallback
        } as? Loadable.Ready ?: return null
        synchronized(artistCache) { artistCache[key] = result.value }
        return result.value
    }

    fun loadSuggestions(recent: List<Track>, force: Boolean = false) {
        lastRecent = recent
        val latest = recent.firstOrNull() ?: return
        if (!force && suggestionsJob?.isActive == true) return
        val loadedAt = suggestionsLoadedAt
        if (!force && loadedAt != null && now() - loadedAt <= SUGGESTIONS_MAX_AGE_MS) return
        val played = recent.map { it.id }.toSet()
        suggestionsJob?.cancel()
        suggestionsJob = viewModelScope.launch {
            if (_suggestions.value !is Loadable.Ready) _suggestions.value = Loadable.Loading
            val result = load {
                val input = recommendationInput()
                val seeds = withContext(Dispatchers.Default) { recommendationSeeds(latest, input.stats, input.now) }
                recommendFrom(seeds, input, played).also {
                    ensureActive()
                    lastSeeds = seeds
                }
            }
            ensureActive()
            if (result is Loadable.Ready) suggestionsLoadedAt = now()
            if (result is Loadable.Ready || _suggestions.value !is Loadable.Ready) _suggestions.value = result
        }
    }

    fun openMix(seed: Seed) {
        mixJob?.cancel()
        mixJob = viewModelScope.launch {
            if ((_mix.value as? Loadable.Ready)?.value?.seed?.track?.id != seed.track.id) _mix.value = Loadable.Loading
            _mix.value = load {
                val seeds = (listOf(seed) + lastSeeds).distinctBy { it.track.id }
                recommendFrom(seeds, recommendationInput(), emptySet(), requireFirst = true).mixes.first { it.seed.track.id == seed.track.id }
            }
        }
    }

    fun hide(track: Track, kind: HiddenKind): Hidden {
        val item = track.toHidden(kind, System.currentTimeMillis())
        viewModelScope.launch {
            dao.hide(item)
            refreshRecommendations()
        }
        return item
    }

    fun unhide(item: Hidden) = viewModelScope.launch {
        dao.unhide(item.kind, item.key)
        refreshRecommendations()
    }

    fun clearSkips() = viewModelScope.launch {
        dao.clearSkips()
        refreshRecommendations()
    }

    fun setLearnFromSkips(on: Boolean) {
        recommendationPreferences.edit { putBoolean(LEARN_FROM_SKIPS, on) }
        _learnFromSkips.value = on
        refreshRecommendations()
    }

    fun setNewArtists(on: Boolean) {
        recommendationPreferences.edit { putBoolean(NEW_ARTISTS, on) }
        _newArtists.value = on
        refreshRecommendations()
    }

    suspend fun artistPlaysThisMonth(artist: String): Int =
        dao.artistPlayCount(artist, System.currentTimeMillis() - 30 * 86_400_000L)

    private fun refreshRecommendations() {
        loadSuggestions(lastRecent, force = true)
        (_mix.value as? Loadable.Ready)?.value?.let { openMix(it.seed) }
    }

    private class RecommendationInput(val stats: List<TrackStats>, val hidden: List<Hidden>, val now: Long)

    private suspend fun recommendationInput(): RecommendationInput {
        val learn = _learnFromSkips.value
        val now = System.currentTimeMillis()
        val stats = dao.trackStats(now, learn)
        return RecommendationInput(if (learn) stats else stats.map { it.copy(skipCount = 0) }, dao.hiddenList(), now)
    }

    private suspend fun recommendFrom(seeds: List<Seed>, input: RecommendationInput, exclude: Set<String>, requireFirst: Boolean = false): Recommendations {
        val radios = radios(seeds, requireFirst)
        val newArtists = _newArtists.value
        return withContext(Dispatchers.Default) { recommend(radios, input.stats, input.hidden, exclude, newArtists) }
    }

    private suspend fun radios(seeds: List<Seed>, requireFirst: Boolean): List<Pair<Seed, List<Track>>> = coroutineScope {
        val results = seeds.map { seed ->
            async {
                radioCache[seed.track.id]?.let { return@async Result.success(it) }
                try {
                    Result.success(relatedTracks(seed.track).also { radioCache[seed.track.id] = it })
                } catch (cause: CancellationException) {
                    throw cause
                } catch (cause: Exception) {
                    Log.w("MuzikLoad", "${cause.javaClass.name}: One mix could not load.")
                    Result.failure(cause)
                }
            }
        }.awaitAll()
        if (requireFirst) results.first().exceptionOrNull()?.let { throw it }
        seeds.zip(results).mapNotNull { (seed, result) -> result.getOrNull()?.let { seed to it } }
            .ifEmpty { throw checkNotNull(results.first().exceptionOrNull()) }
    }

    fun loadLyrics(track: Track) {
        if (lyricsFor == track.id && _lyrics.value !is Loadable.Failed) return
        lyricsFor = track.id
        _lyricsOffset.value = offsets.getLong(track.id, 0)
        viewModelScope.launch {
            _lyrics.value = Loadable.Loading
            val result = load { findLyrics(track) }
            if (lyricsFor == track.id) _lyrics.value = result
        }
    }

    fun shiftLyrics(deltaMs: Long) {
        val id = lyricsFor ?: return
        val offset = (_lyricsOffset.value + deltaMs).coerceIn(-MAX_LYRICS_OFFSET, MAX_LYRICS_OFFSET)
        _lyricsOffset.value = offset
        offsets.edit().apply { if (offset == 0L) remove(id) else putLong(id, offset) }.apply()
    }

    fun resetLyricsOffset() = shiftLyrics(-_lyricsOffset.value)

    fun play(tracks: List<Track>, index: Int = 0) {
        val player = controller ?: return
        if (tracks.isEmpty()) return
        unshuffled = null
        player.setMediaItems(tracks.map { it.toMediaItem() }, index.coerceIn(tracks.indices), 0)
        player.prepare()
        player.play()
    }

    fun playNext(track: Track) {
        val player = controller ?: return
        if (player.mediaItemCount == 0) return play(listOf(track))
        player.addMediaItem(player.currentMediaItemIndex + 1, track.toMediaItem())
    }

    fun enqueue(tracks: List<Track>) {
        val player = controller ?: return
        if (player.mediaItemCount == 0) return play(tracks)
        player.addMediaItems(tracks.map { it.toMediaItem() })
    }

    fun toggle() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else {
            if (player.playerError != null || player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
    }

    fun retry() {
        val player = controller ?: return
        _player.value = _player.value.copy(error = null)
        player.prepare()
        player.play()
    }

    private var skip = 0 to 0L

    private fun hintSkip(step: Int) {
        skip = step to now()
    }

    fun next() {
        hintSkip(1)
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        hintSkip(-1)
        controller?.seekToPrevious()
    }

    fun previousSong() {
        hintSkip(-1)
        controller?.seekToPreviousMediaItem()
    }
    fun seek(positionMs: Long) = controller?.seekTo(positionMs)
    fun select(index: Int) = controller?.run { seekTo(index, 0); prepare(); play() }
    fun removeFromQueue(index: Int) = controller?.removeMediaItem(index)
    fun moveInQueue(from: Int, to: Int) = controller?.run {
        if (from in 0 until mediaItemCount && to in 0 until mediaItemCount && from != to) moveMediaItem(from, to)
    }

    fun cycleRepeat() = controller?.run { repeatMode = nextRepeatMode(repeatMode) }
    fun clearUpNext() = controller?.run { if (currentMediaItemIndex + 1 < mediaItemCount) removeMediaItems(currentMediaItemIndex + 1, mediaItemCount) }

    fun toggleShuffle() {
        val player = controller ?: return
        val start = player.currentMediaItemIndex + 1
        val upNext = (start until player.mediaItemCount).map { player.getMediaItemAt(it) }
        val original = unshuffled
        unshuffled = if (original == null) upNext.map { it.mediaId } else null
        val order = if (original == null) upNext.shuffled() else restoreOrder(upNext.map { it.mediaId }, original).map { upNext[it] }
        if (upNext.size > 1) player.replaceMediaItems(start, player.mediaItemCount, order)
        sync()
    }

    fun toggleLike(track: Track) = viewModelScope.launch {
        if (track.id in likedIds.value) dao.unlike(track.id) else dao.like(track)
    }

    fun createPlaylist(name: String, tracks: List<Track> = emptyList()) = viewModelScope.launch {
        val id = dao.createPlaylist(Playlist(name = name.trim().take(100)))
        if (tracks.isNotEmpty()) dao.addToPlaylist(id, tracks)
    }

    fun deletePlaylist(id: Long) = viewModelScope.launch { dao.deletePlaylist(id) }
    fun addToPlaylist(id: Long, tracks: List<Track>) = viewModelScope.launch { dao.addToPlaylist(id, tracks) }
    fun removeFromPlaylist(id: Long, track: Track) = viewModelScope.launch { dao.removeFromPlaylist(id, track.id) }
    fun savePlaylist(id: Long, name: String, tracks: List<Track>) = viewModelScope.launch {
        if (name.isNotBlank()) dao.savePlaylist(id, name.trim().take(100), tracks.map { it.id })
    }

    private val _playlistImport = MutableStateFlow<Loadable<ImportReview>>(Loadable.Idle)
    internal val playlistImport = _playlistImport.asStateFlow()
    private val _importSave = MutableStateFlow<Loadable<Long>>(Loadable.Idle)
    internal val importSave = _importSave.asStateFlow()
    private val _importProgress = MutableStateFlow<ImportProgress?>(null)
    internal val importProgress = _importProgress.asStateFlow()
    private var importJob: Job? = null

    internal fun resetPlaylistImport() {
        if (_importSave.value == Loadable.Loading) return
        importJob?.cancel()
        _playlistImport.value = Loadable.Idle
        _importProgress.value = null
        _importSave.value = Loadable.Idle
    }

    internal fun loadPlaylistLink(link: String) {
        when (val source = parsePlaylistLink(link)) {
            null -> {
                importJob?.cancel()
                _playlistImport.value = Loadable.Failed("Use a YouTube or public Spotify playlist link.")
            }
            is PlaylistLink.YouTube -> loadImport("Could not load this YouTube playlist.") { importYouTube(source.id) }
            is PlaylistLink.Spotify -> loadImport("Could not read this public Spotify playlist.") {
                matchImport(readSpotifyPlaylist(app.http, source.id), ::showImportProgress, YouTube::searchSongs)
            }
        }
    }

    internal fun loadPlaylistCsv(uri: Uri) = loadImport("Could not read this CSV file. Check that it has title and artist columns.") {
        val source = withContext(Dispatchers.IO) {
            require(uri.scheme == ContentResolver.SCHEME_CONTENT)
            checkNotNull(app.contentResolver.openInputStream(uri)).readPlaylistCsv()
        }
        matchImport(source, ::showImportProgress, YouTube::searchSongs)
    }

    private fun showImportProgress(progress: ImportProgress) {
        _importProgress.value = progress
    }

    private fun loadImport(error: String, block: suspend () -> ImportReview) {
        importJob?.cancel()
        _importProgress.value = null
        _playlistImport.value = Loadable.Loading
        importJob = viewModelScope.launch {
            _playlistImport.value = try {
                Loadable.Ready(block())
            } catch (cause: CancellationException) {
                throw cause
            } catch (_: Exception) {
                Loadable.Failed(error)
            }
        }
    }

    internal suspend fun findSongs(query: String): Loadable<List<Track>> = load { searchSongs(query.trim().take(200)) }

    internal fun setImportMatch(index: Int, track: Track) {
        val review = (_playlistImport.value as? Loadable.Ready)?.value ?: return
        if (index !in review.matches.indices || !VIDEO_ID.matches(track.id)) return
        val matches = review.matches.toMutableList()
        matches[index] = matches[index].copy(track = track, searchFailed = false)
        _playlistImport.value = Loadable.Ready(review.copy(matches = matches))
    }

    internal fun saveImportedPlaylist(name: String, tracks: List<Track>) {
        if (_importSave.value == Loadable.Loading) return
        _importSave.value = Loadable.Loading
        viewModelScope.launch {
            _importSave.value = try {
                Loadable.Ready(dao.createImportedPlaylist(name.trim().take(100), tracks))
            } catch (cause: CancellationException) {
                throw cause
            } catch (_: Exception) {
                Loadable.Failed("Could not save the playlist.")
            }
        }
    }

    fun download(tracks: List<Track>) = viewModelScope.launch { app.queueDownloads(tracks) }
    fun removeDownload(track: Track) = viewModelScope.launch { app.removeDownload(track.id) }
    fun removeDownloads(tracks: List<Track>) = viewModelScope.launch { tracks.forEach { app.removeDownload(it.id) } }
    suspend fun downloadBytes(tracks: List<Track>): Long = withContext(Dispatchers.IO) { tracks.sumOf { app.downloadFile(it.id).length() } }

    private val _exportStatus = MutableStateFlow<Loadable<String>>(Loadable.Idle)
    internal val exportStatus = _exportStatus.asStateFlow()
    private val _exportDocument = MutableStateFlow<String?>(null)
    internal val exportDocument = _exportDocument.asStateFlow()
    private var pendingExport: PreparedExport? = null

    internal fun exportSong(id: String) {
        if (_exportStatus.value == Loadable.Loading) return
        runExport {
            val prepared = app.prepareExport(id)
            if (Build.VERSION.SDK_INT >= 29) {
                Loadable.Ready(app.publishExport(prepared, null))
            } else {
                pendingExport = prepared
                _exportDocument.value = exportFilename(prepared.track)
                Loadable.Loading
            }
        }
    }

    internal fun exportPickerOpened() {
        _exportDocument.value = null
    }

    internal fun finishExport(uri: Uri?) {
        val prepared = pendingExport ?: return
        pendingExport = null
        if (uri == null) {
            prepared.file.delete()
            _exportStatus.value = Loadable.Idle
        } else {
            runExport { Loadable.Ready(app.publishExport(prepared, uri)) }
        }
    }

    private fun runExport(action: suspend () -> Loadable<String>) {
        _exportStatus.value = Loadable.Loading
        viewModelScope.launch {
            _exportStatus.value = try {
                action()
            } catch (cause: CancellationException) {
                throw cause
            } catch (_: Exception) {
                Loadable.Failed("Could not export this song.")
            }
        }
    }

    internal fun clearExportStatus() {
        if (_exportStatus.value != Loadable.Loading) _exportStatus.value = Loadable.Idle
    }

    private val _update = MutableStateFlow<UpdateState>(UpdateState.None)
    val update: StateFlow<UpdateState> = _update.asStateFlow()
    private var updateJob: Job? = null
    private val updatePreferences = app.getSharedPreferences("updates", Context.MODE_PRIVATE)
    @VisibleForTesting internal var latestUpdate: suspend () -> AppUpdate? = { app.updates.latest(BuildConfig.VERSION_NAME) }
    @VisibleForTesting internal var downloadUpdate: suspend (AppUpdate, suspend (Float) -> Unit) -> File = app.updates::download

    private val _updateCheck = MutableStateFlow<Loadable<Long>>(
        updatePreferences.getLong("succeeded", 0).let { if (it > 0) Loadable.Ready(it) else Loadable.Idle },
    )
    val updateCheck: StateFlow<Loadable<Long>> = _updateCheck.asStateFlow()

    fun checkForUpdate(now: Long = System.currentTimeMillis(), force: Boolean = false) {
        if (_updateCheck.value == Loadable.Loading) return
        if (!force && now - updatePreferences.getLong("checked", 0) in 0 until UPDATE_CHECK_INTERVAL_MS) return
        updatePreferences.edit { putLong("checked", now) }
        _updateCheck.value = Loadable.Loading
        viewModelScope.launch {
            when (val result = load { latestUpdate() }) {
                is Loadable.Ready -> {
                    updatePreferences.edit { putLong("succeeded", now) }
                    _updateCheck.value = Loadable.Ready(now)
                    val update = result.value
                    if (update != null && _update.value == UpdateState.None) _update.value = UpdateState.Available(update)
                }
                else -> _updateCheck.value = Loadable.Failed("Could not check for updates.")
            }
        }
    }

    fun installUpdate() {
        val update = when (val state = _update.value) {
            is UpdateState.Available -> state.update
            is UpdateState.Failed -> state.update
            else -> return
        }
        _update.value = UpdateState.Downloading(update, 0f)
        updateJob = viewModelScope.launch {
            var pending: File? = null
            try {
                val file = downloadUpdate(update) { progress ->
                    withContext(Dispatchers.Main.immediate) {
                        this@launch.ensureActive()
                        _update.value = UpdateState.Downloading(update, progress)
                    }
                }
                pending = file
                ensureActive()
                app.updates.install(file)
                pending = null
                _update.value = UpdateState.None
            } catch (cause: CancellationException) {
                throw cause
            } catch (cause: Exception) {
                ensureActive()
                Log.w("MuzikUpdate", cause.javaClass.name)
                _update.value = UpdateState.Failed(update)
            } finally {
                pending?.delete()
            }
        }
    }

    fun dismissUpdate() {
        updateJob?.cancel()
        _update.value = UpdateState.None
    }

    fun toggleFollow(collection: MusicCollection) = viewModelScope.launch {
        if (follows.value.any { it.id == collection.id }) {
            dao.unfollow(collection.id)
            forgetFollowStatus(app, collection.id)
        } else {
            app.follow(collection)
        }
    }
}
