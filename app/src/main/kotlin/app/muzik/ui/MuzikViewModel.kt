package app.muzik.ui

import android.app.Application
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.work.WorkManager
import app.kit.theme.ThemeMode
import app.kit.theme.setAppNightMode
import app.kit.update.UpdateController
import app.kit.update.UpdateSource
import app.muzik.BuildConfig
import app.muzik.MuzikApp
import app.muzik.data.discovery.BLOCK_WINDOW_MS
import app.muzik.data.discovery.FUSION
import app.muzik.data.discovery.LEARN_FROM_SKIPS
import app.muzik.data.discovery.MIX_TARGET
import app.muzik.data.discovery.NEW_ARTISTS
import app.muzik.data.discovery.RECOMMENDATION_PREFS
import app.muzik.data.discovery.SHOWN_WINDOW_MS
import app.muzik.data.discovery.SHOW_KEEP_MS
import app.muzik.data.discovery.dayBlock
import app.muzik.data.discovery.recommend
import app.muzik.data.discovery.recommendationSeeds
import app.muzik.data.discovery.sessionSkips
import app.muzik.data.discovery.toHidden
import app.muzik.data.model.Artist
import app.muzik.data.model.BlockPlays
import app.muzik.data.model.CHANNEL_ID
import app.muzik.data.model.DownloadState
import app.muzik.data.model.Fusion
import app.muzik.data.model.Hidden
import app.muzik.data.model.HiddenKind
import app.muzik.data.model.HitRate
import app.muzik.data.model.ImportReview
import app.muzik.data.model.Mix
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.NEW_ARTIST_REASON
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Playlist
import app.muzik.data.model.Recommendations
import app.muzik.data.model.Seed
import app.muzik.data.model.Show
import app.muzik.data.model.ShownPick
import app.muzik.data.model.SourceStat
import app.muzik.data.model.Track
import app.muzik.data.model.TrackStats
import app.muzik.data.remote.Lyrics
import app.muzik.data.remote.youtube.ARTIST_AFFIX
import app.muzik.data.remote.youtube.ArtistPage
import app.muzik.data.remote.youtube.SearchResults
import app.muzik.data.remote.youtube.YouTube
import app.muzik.data.transfer.PreparedExport
import app.muzik.data.transfer.decodeBackup
import app.muzik.data.transfer.encode
import app.muzik.data.transfer.exportFilename
import app.muzik.data.transfer.prepareExport
import app.muzik.data.transfer.publishExport
import app.muzik.download.DownloadWorker
import app.muzik.download.FOLLOW_STATUS
import app.muzik.download.FollowStatus
import app.muzik.download.followStatus
import app.muzik.download.forgetFollowStatus
import app.muzik.playback.PlaybackService
import app.muzik.playback.queue.radioTracks
import app.muzik.playback.queue.toMediaItem
import app.muzik.playback.queue.toTrack
import app.muzik.playback.session.PlaybackFailure
import app.muzik.playback.session.Sleep
import app.muzik.playback.session.playbackFailure
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.tracks.DownloadBatch
import app.muzik.ui.components.tracks.DownloadInfo
import app.muzik.ui.components.tracks.downloadInfo
import app.muzik.ui.components.tracks.nextBatch
import app.muzik.ui.library.imports.PlaylistImportModel
import app.muzik.ui.search.SearchModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.TimeZone
import kotlin.random.Random

sealed interface Loadable<out T> {
    data object Idle : Loadable<Nothing>
    data object Loading : Loadable<Nothing>
    data class Ready<T>(val value: T) : Loadable<T>
    data class Failed(val message: String) : Loadable<Nothing>
}

private const val SUGGESTIONS_MAX_AGE_MS = 60 * 60 * 1000L
private val ARTIST_WHITESPACE = Regex("[\\p{Z}\\s]+")
private val ARTIST_CREDIT_SEPARATOR = Regex(", | & | x | feat\\. | ft\\. ", RegexOption.IGNORE_CASE)

private fun String.artistName() = replace(ARTIST_WHITESPACE, " ").trim()

data class PlayerState(
    val queue: List<Track> = emptyList(),
    val index: Int = -1,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val failure: PlaybackFailure? = null,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val hasNext: Boolean = false,
    val nextSuggestion: Track? = null,
    val shuffled: Boolean = false,
    val step: Int = 0,
) {
    val error: String? get() = failure?.message
    val current: Track? get() = queue.getOrNull(index)
}

data class PlaybackPosition(val trackId: String = "", val ms: Long = 0)

internal suspend fun <T> load(block: suspend () -> T): Loadable<T> = try {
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

fun playbackMessage(error: Throwable): String = playbackFailure(error).message

private const val MAX_LYRICS_OFFSET = 30_000L
private const val APPEARANCE_PREFS = "appearance"
private const val THEME_MODE = "theme_mode"
private const val DYNAMIC_COLOR = "dynamic_color"
private const val TILT_COVER = "tilt_cover"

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

internal val UI_ONLY = SharingStarted.WhileSubscribed(5_000)

data class SuggestionStats(val reasons: List<HitRate>, val fusions: List<HitRate>, val sources: List<SourceStat>)

data class PlaySelection(val tracks: List<Track>, val index: Int, val message: String?)

const val NOT_DOWNLOADED = "Not downloaded. Connect to the internet to play it."

fun offlinePlay(tracks: List<Track>, index: Int, all: Boolean, downloaded: (String) -> Boolean): PlaySelection {
    if (!all && tracks.getOrNull(index)?.let { downloaded(it.id) } != true) return PlaySelection(emptyList(), 0, NOT_DOWNLOADED)
    val ready = tracks.filter { downloaded(it.id) }
    if (ready.isEmpty()) return PlaySelection(emptyList(), 0, "Nothing here is downloaded yet.")
    if (!all) return PlaySelection(ready, tracks.take(index).count { downloaded(it.id) }, null)
    val message = if (ready.size < tracks.size) "Playing the ${count(ready.size, "song")} you downloaded." else null
    return PlaySelection(ready, 0, message)
}

class MuzikViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MuzikApp
    internal val playback = app.playback
    private val dao = app.dao
    private var controller: MediaController? = null
    private var unshuffled: List<String>? = null

    private val _player = MutableStateFlow(PlayerState())
    val player: StateFlow<PlayerState> = _player.asStateFlow()
    private val _position = MutableStateFlow(PlaybackPosition())
    val position: StateFlow<PlaybackPosition> = _position.asStateFlow()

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
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()
    private var suggestionsLoadedAt: Long? = null
    private var suggestionsJob: Job? = null
    private var lastRecent: List<Track> = emptyList()
    private var lastSeeds: List<Seed> = emptyList()
    private var draw: Draw? = null
    private var redraw = false
    private var draws = 0
    private var shownIds = emptySet<String>()
    private val _mix = MutableStateFlow<Loadable<Mix>>(Loadable.Idle)
    val mix: StateFlow<Loadable<Mix>> = _mix.asStateFlow()
    private var mixJob: Job? = null
    private val recommendationPreferences = app.getSharedPreferences(RECOMMENDATION_PREFS, Context.MODE_PRIVATE)
    private val _learnFromSkips = MutableStateFlow(recommendationPreferences.getBoolean(LEARN_FROM_SKIPS, true))
    val learnFromSkips: StateFlow<Boolean> = _learnFromSkips.asStateFlow()
    private val _newArtists = MutableStateFlow(recommendationPreferences.getBoolean(NEW_ARTISTS, true))
    val newArtists: StateFlow<Boolean> = _newArtists.asStateFlow()
    private val _fusion = MutableStateFlow(Fusion.entries.firstOrNull { it.name == recommendationPreferences.getString(FUSION, null) } ?: Fusion.RANK_SUM)
    val fusion: StateFlow<Fusion> = _fusion.asStateFlow()
    private val appearance = app.getSharedPreferences(APPEARANCE_PREFS, Context.MODE_PRIVATE)
    private val _themeMode = MutableStateFlow(ThemeMode.entries.firstOrNull { it.name == appearance.getString(THEME_MODE, null) } ?: ThemeMode.System)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()
    private val _dynamicColor = MutableStateFlow(appearance.getBoolean(DYNAMIC_COLOR, true))
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()
    private val _tiltCover = MutableStateFlow(appearance.getBoolean(TILT_COVER, false))
    val tiltCover: StateFlow<Boolean> = _tiltCover.asStateFlow()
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
    @VisibleForTesting internal var nextDraw: () -> Long? = { Random.nextLong() }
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
    private val downloadRows = dao.downloads().stateIn(viewModelScope, UI_ONLY, emptyList())
    val downloads = downloadRows.map { rows -> rows.associate { it.trackId to it.state } }
        .stateIn(viewModelScope, UI_ONLY, emptyMap<String, DownloadState>())
    val downloadedTracks = dao.downloadedTracks().stateIn(viewModelScope, UI_ONLY, emptyList())
    val downloadQueue = dao.unfinishedDownloads().stateIn(viewModelScope, UI_ONLY, emptyList())
    private val downloadBatch = downloads.runningFold(null as DownloadBatch?) { batch, states ->
        val active = states.filterValues { it == DownloadState.QUEUED }.keys
        nextBatch(batch?.copy(ids = batch.ids.intersect(states.keys)), active)
    }
    val downloadInfo = combine(
        WorkManager.getInstance(app).getWorkInfosByTagFlow(DownloadWorker::class.java.name), app.online, downloadBatch, downloadRows,
    ) { infos, online, batch, rows -> downloadInfo(infos, online, batch, rows) }.stateIn(viewModelScope, UI_ONLY, DownloadInfo())
    val follows = dao.follows().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val online: StateFlow<Boolean> = app.online
    val offlineCollections = dao.offlineCollections().stateIn(viewModelScope, UI_ONLY, emptyList())
    internal val search = SearchModel(
        viewModelScope, dao, app.getSharedPreferences("search", Context.MODE_PRIVATE), downloadedTracks,
        searchMusic = { searchMusic(it) },
        searchSongs = { searchSongs(it) },
        searchAlbums = { searchAlbums(it) },
        findArtists = { findArtists(it) },
        suggestSearch = { suggestSearch(it) },
    )
    internal val imports = PlaylistImportModel(viewModelScope, app, importYouTube = { importYouTube(it) }, searchSongs = { searchSongs(it) })
    val updates = UpdateController(
        app,
        viewModelScope,
        UpdateSource("kacigaya", "muzik", userAgent = "Muzik/${BuildConfig.VERSION_NAME}") { "muzik-$it.apk" },
        BuildConfig.VERSION_NAME,
    )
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
        viewModelScope.launch {
            online.drop(1).collect { connected ->
                if (!connected) suggestionsJob?.cancel()
                else if (_suggestions.value !is Loadable.Ready) loadSuggestions(lastRecent, force = true)
            }
        }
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
                    override fun onEvents(player: Player, events: Player.Events) =
                        sync(events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_METADATA_CHANGED))
                })
                launch { playback.suggestions.collect { sync() } }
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
        radioJob?.cancel()
        connection?.cancel()
        connection = null
    }

    override fun onCleared() {
        pendingExport?.file?.delete()
    }

    private fun sync(timelineChanged: Boolean = true) {
        val player = controller ?: return
        val queue = _player.value.queue.takeUnless { timelineChanged || it.size != player.mediaItemCount }
            ?: (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toTrack() }
        val index = if (queue.isEmpty()) -1 else player.currentMediaItemIndex
        val before = _player.value
        val step = when {
            index == before.index -> before.step
            now() - skip.second < 1_000 -> skip.first
            else -> 0
        }
        if (index != before.index) skip = 0 to 0L
        val suggestion = playback.suggestions.value?.firstOrNull()?.takeIf {
            player.repeatMode == Player.REPEAT_MODE_OFF && index == queue.lastIndex && index >= 0 &&
                playback.autoplay.value && online.value && queue.none { song -> song.id == it.id }
        }
        val failure = player.playerError?.let { playback.failure.value ?: playbackFailure(it) }
        _player.value = PlayerState(
            queue = queue,
            index = index,
            playing = player.isPlaying,
            buffering = player.playbackState == Player.STATE_BUFFERING || failure == PlaybackFailure.RETRYING,
            positionMs = player.currentPosition,
            durationMs = player.duration.takeIf { it > 0 } ?: (queue.getOrNull(player.currentMediaItemIndex)?.durationSeconds ?: 0) * 1000,
            failure = failure,
            repeatMode = player.repeatMode,
            hasNext = player.hasNextMediaItem() || suggestion != null,
            nextSuggestion = suggestion,
            shuffled = unshuffled != null,
            step = step,
        )
        _position.value = PlaybackPosition(queue.getOrNull(index)?.id.orEmpty(), player.currentPosition)
    }

    fun openCollection(collection: MusicCollection) {
        collectionJob?.cancel()
        collectionJob = viewModelScope.launch {
            _collection.value = Loadable.Loading
            _collection.value = if (online.value) {
                load { collectionTracks(collection) }
            } else {
                val saved = dao.followTracks(collection.id)
                if (saved.isEmpty()) Loadable.Failed("No saved copy. Connect to load this collection.") else Loadable.Ready(saved)
            }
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

    fun loadSuggestions(recent: List<Track>, force: Boolean = false, fresh: Boolean = !force) {
        lastRecent = recent
        if (!online.value) return
        val latest = recent.firstOrNull() ?: return
        if (!force && suggestionsJob?.isActive == true) return
        val loadedAt = suggestionsLoadedAt
        if (!force && loadedAt != null && now() - loadedAt <= SUGGESTIONS_MAX_AGE_MS) return
        if (fresh || draw?.let { now() - it.createdAt > SUGGESTIONS_MAX_AGE_MS } == true) redraw = true
        val played = recent.map { it.id }.toSet()
        val previous = suggestionsJob
        val next = viewModelScope.launch(start = CoroutineStart.LAZY) {
            if (_suggestions.value !is Loadable.Ready) _suggestions.value = Loadable.Loading
            val result = load {
                val current = currentDraw()
                val input = recommendationInput()
                val random = current.seed?.let { Random(it) }
                val seeds = withContext(Dispatchers.Default) { recommendationSeeds(latest, input.stats, input.now, input.block, random, current.seeds) }
                recommendFrom(seeds, input, played, current).copy(draw = current.id).also {
                    ensureActive()
                    lastSeeds = it.mixes.map { mix -> mix.seed }
                    current.seeds = (current.seeds + lastSeeds.map { seed -> seed.track.id }).distinct()
                    current.picks = (current.picks + it.picks.map { pick -> pick.track.id }).distinct()
                }
            }
            ensureActive()
            if (result is Loadable.Ready) suggestionsLoadedAt = now()
            if (result is Loadable.Ready || _suggestions.value !is Loadable.Ready) _suggestions.value = result
        }
        suggestionsJob = next
        previous?.cancel()
        next.start()
    }

    fun refreshSuggestions() {
        radioCache.clear()
        loadSuggestions(lastRecent, force = true, fresh = true)
        viewModelScope.launch {
            _refreshing.value = true
            while (true) {
                val job = suggestionsJob ?: break
                job.join()
                if (suggestionsJob === job) break
            }
            _refreshing.value = false
        }
    }

    fun openMix(seed: Seed) {
        mixJob?.cancel()
        mixJob = viewModelScope.launch {
            if ((_mix.value as? Loadable.Ready)?.value?.seed?.track?.id != seed.track.id) _mix.value = Loadable.Loading
            _mix.value = load {
                val seeds = (listOf(seed) + lastSeeds).distinctBy { it.track.id }
                recommendFrom(seeds, recommendationInput(), emptySet(), draw, requireFirst = true).mixes.firstOrNull { it.seed.track.id == seed.track.id } ?: Mix(seed, emptyList())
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

    fun setFusion(fusion: Fusion) {
        recommendationPreferences.edit { putString(FUSION, fusion.name) }
        _fusion.value = fusion
        redraw = true
        refreshRecommendations()
    }

    private val _stats = MutableStateFlow<SuggestionStats?>(null)
    val stats: StateFlow<SuggestionStats?> = _stats.asStateFlow()

    suspend fun suggestionStats() =
        SuggestionStats(dao.hitRateByReason(), dao.hitRateByFusion(), dao.sourceStats(System.currentTimeMillis() - SHOW_KEEP_MS))

    fun loadStats() = viewModelScope.launch { _stats.value = suggestionStats() }

    fun setThemeMode(mode: ThemeMode) {
        appearance.edit { putString(THEME_MODE, mode.name) }
        _themeMode.value = mode
        setAppNightMode(app, mode)
    }

    fun setDynamicColor(on: Boolean) {
        appearance.edit { putBoolean(DYNAMIC_COLOR, on) }
        _dynamicColor.value = on
    }

    fun setTiltCover(on: Boolean) {
        appearance.edit { putBoolean(TILT_COVER, on) }
        _tiltCover.value = on
    }

    suspend fun artistPlaysThisMonth(artist: String): Int =
        dao.artistPlayCount(artist, System.currentTimeMillis() - 30 * 86_400_000L)

    private fun refreshRecommendations() {
        loadSuggestions(lastRecent, force = true)
        (_mix.value as? Loadable.Ready)?.value?.let { openMix(it.seed) }
    }

    private class Draw(val id: Int, val seed: Long?, val shown: List<ShownPick>, val createdAt: Long) {
        var seeds = emptyList<String>()
        var picks = emptyList<String>()
    }

    private suspend fun currentDraw(): Draw {
        draw?.takeUnless { redraw }?.let { return it }
        val next = Draw(++draws, nextDraw(), dao.unplayedShows(System.currentTimeMillis() - SHOWN_WINDOW_MS), now())
        draw = next
        redraw = false
        shownIds = emptySet()
        return next
    }

    fun recordShown(shown: Recommendations) {
        val fresh = shown.picks.filter { it.track.id !in shownIds }
        if (shown.draw != draw?.id || fresh.isEmpty()) return
        shownIds = shownIds + fresh.map { it.track.id }
        val at = System.currentTimeMillis()
        val rows = fresh.flatMap { pick ->
            (pick.reasons.map { it.name } + listOfNotNull(NEW_ARTIST_REASON.takeIf { pick.newArtist })).map { Show(pick.track.id, at, it, shown.fusion) }
        }
        viewModelScope.launch { dao.recordShows(rows, at - SHOW_KEEP_MS) }
    }

    private suspend fun sessionSkips(now: Long) = if (_learnFromSkips.value) dao.sessionSkips(now) else emptySet()

    private class RecommendationInput(
        val stats: List<TrackStats>,
        val hidden: List<Hidden>,
        val now: Long,
        val block: List<BlockPlays>,
        val sessionSkipped: Set<String>,
        val fusion: Fusion,
    )

    private suspend fun recommendationInput(): RecommendationInput {
        val learn = _learnFromSkips.value
        val now = System.currentTimeMillis()
        val stats = dao.trackStats(now, learn)
        val offset = TimeZone.getDefault().getOffset(now).toLong()
        val block = dao.blockPlays(now - BLOCK_WINDOW_MS, offset, dayBlock(((now + offset) / 3_600_000 % 24).toInt()))
        return RecommendationInput(if (learn) stats else stats.map { it.copy(skipCount = 0) }, dao.hiddenList(), now, block, sessionSkips(now), _fusion.value)
    }

    private suspend fun recommendFrom(seeds: List<Seed>, input: RecommendationInput, exclude: Set<String>, draw: Draw?, requireFirst: Boolean = false): Recommendations {
        val radios = radios(seeds, requireFirst)
        val newArtists = _newArtists.value
        val random = draw?.seed?.let { Random(it + 1) }
        return withContext(Dispatchers.Default) {
            recommend(radios, input.stats, input.hidden, exclude, newArtists, shown = draw?.shown.orEmpty(), now = input.now, sessionSkipped = input.sessionSkipped, fusion = input.fusion, random = random, keep = draw?.picks.orEmpty())
        }
    }

    private suspend fun radios(seeds: List<Seed>, requireFirst: Boolean): List<Pair<Seed, List<Track>>> {
        val found = mutableListOf<Pair<Seed, List<Track>>>()
        val errors = mutableListOf<Throwable>()
        var next = 0
        while (found.size < MIX_TARGET && next < seeds.size) {
            val batch = seeds.subList(next, minOf(seeds.size, next + MIX_TARGET - found.size))
            val results = coroutineScope { batch.map { async { radio(it) } }.awaitAll() }
            if (requireFirst && next == 0) results.first().exceptionOrNull()?.let { throw it }
            batch.zip(results).forEach { (seed, result) ->
                result.onSuccess { if (it.isNotEmpty()) found += seed to it }.onFailure { errors += it }
            }
            next += batch.size
        }
        if (found.isEmpty()) errors.firstOrNull()?.let { throw it }
        return found
    }

    private suspend fun radio(seed: Seed): Result<List<Track>> {
        radioCache[seed.track.id]?.let { return Result.success(it) }
        return try {
            Result.success(relatedTracks(seed.track).also { radioCache[seed.track.id] = it })
        } catch (cause: CancellationException) {
            throw cause
        } catch (cause: Exception) {
            Log.w("MuzikLoad", "${cause.javaClass.name}: One mix could not load.")
            Result.failure(cause)
        }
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

    private var radioJob: Job? = null

    fun startRadio(track: Track) {
        radioJob?.cancel()
        if (!online.value) {
            playback.notices.tryEmit("Radio needs a connection")
            return
        }
        radioJob = viewModelScope.launch {
            val result = load { radioTracks(listOf(track), relatedTracks(track), dao.hiddenList(), sessionSkips(System.currentTimeMillis())) }
            if (result !is Loadable.Ready || result.value.isEmpty() || !online.value) {
                playback.notices.tryEmit("Couldn’t load radio for ${track.title}")
                return@launch
            }
            radioJob = null
            play(listOf(track) + result.value, source = PlaySource.RADIO)
            playback.notices.tryEmit("Radio from ${track.title}")
        }
    }

    fun play(tracks: List<Track>, index: Int? = null, source: PlaySource) {
        radioJob?.cancel()
        if (tracks.isEmpty()) return
        val selection = if (online.value) {
            PlaySelection(tracks, index ?: 0, null)
        } else {
            val done = downloads.value
            offlinePlay(tracks, index ?: 0, index == null) { done[it] == DownloadState.DONE }
        }
        selection.message?.let { playback.notices.tryEmit(it) }
        if (selection.tracks.isEmpty()) return
        val player = controller ?: return
        unshuffled = null
        player.setMediaItems(selection.tracks.map { it.toMediaItem(source) }, selection.index.coerceIn(selection.tracks.indices), 0)
        player.prepare()
        player.play()
    }

    fun playNext(track: Track, source: PlaySource = PlaySource.QUEUE) = playNext(listOf(track), source)

    fun playNext(tracks: List<Track>, source: PlaySource = PlaySource.QUEUE) {
        val player = controller ?: return
        if (player.mediaItemCount == 0) return play(tracks, source = source)
        player.addMediaItems(player.currentMediaItemIndex + 1, tracks.map { it.toMediaItem(source) })
    }

    fun enqueue(tracks: List<Track>) {
        val player = controller ?: return
        if (player.mediaItemCount == 0) return play(tracks, source = PlaySource.QUEUE)
        player.addMediaItems(tracks.map { it.toMediaItem(PlaySource.QUEUE) })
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
        _player.value = _player.value.copy(failure = null)
        player.prepare()
        player.play()
    }

    private var skip = 0 to 0L

    private fun hintSkip(step: Int) {
        skip = step to now()
    }

    fun next() {
        hintSkip(1)
        val player = controller ?: return
        if (!player.hasNextMediaItem() && player.repeatMode == Player.REPEAT_MODE_OFF &&
            playback.autoplay.value && online.value && _player.value.nextSuggestion != null
        ) {
            val more = playback.suggestions.value.orEmpty()
            if (more.isNotEmpty()) player.addMediaItems(more.map { it.toMediaItem(PlaySource.RADIO) })
        }
        player.seekToNextMediaItem()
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

    fun renamePlaylist(id: Long, name: String) = viewModelScope.launch {
        if (name.isNotBlank()) dao.renamePlaylist(id, name.trim().take(100))
    }

    fun deletePlaylist(id: Long) = viewModelScope.launch { dao.deletePlaylist(id) }
    fun addToPlaylist(id: Long, tracks: List<Track>) = viewModelScope.launch { dao.addToPlaylist(id, tracks) }
    fun removeFromPlaylist(id: Long, track: Track) = viewModelScope.launch { dao.removeFromPlaylist(id, track.id) }
    fun savePlaylist(id: Long, name: String, tracks: List<Track>) = viewModelScope.launch {
        if (name.isNotBlank()) dao.savePlaylist(id, name.trim().take(100), tracks.map { it.id })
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

    fun toggleFollow(collection: MusicCollection) = viewModelScope.launch {
        if (follows.value.any { it.id == collection.id }) {
            dao.unfollow(collection.id)
            forgetFollowStatus(app, collection.id)
        } else {
            app.follow(collection)
        }
    }
}
