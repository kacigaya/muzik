package app.muzik.ui.library.imports

import android.content.ContentResolver
import android.net.Uri
import app.muzik.MuzikApp
import app.muzik.data.model.ImportReview
import app.muzik.data.model.Track
import app.muzik.data.model.VIDEO_ID
import app.muzik.data.remote.youtube.YouTube
import app.muzik.data.transfer.ImportProgress
import app.muzik.data.transfer.PlaylistLink
import app.muzik.data.transfer.matchImport
import app.muzik.data.transfer.parsePlaylistLink
import app.muzik.data.transfer.readPlaylistCsv
import app.muzik.data.transfer.readSpotifyPlaylist
import app.muzik.ui.Loadable
import app.muzik.ui.load
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class PlaylistImportModel(
    private val scope: CoroutineScope,
    private val app: MuzikApp,
    private val importYouTube: suspend (String) -> ImportReview,
    private val searchSongs: suspend (String) -> List<Track>,
) {
    private val _review = MutableStateFlow<Loadable<ImportReview>>(Loadable.Idle)
    val review: StateFlow<Loadable<ImportReview>> = _review.asStateFlow()
    private val _saved = MutableStateFlow<Loadable<Long>>(Loadable.Idle)
    val saved: StateFlow<Loadable<Long>> = _saved.asStateFlow()
    private val _progress = MutableStateFlow<ImportProgress?>(null)
    val progress: StateFlow<ImportProgress?> = _progress.asStateFlow()
    private var job: Job? = null

    fun reset() {
        if (_saved.value == Loadable.Loading) return
        job?.cancel()
        _review.value = Loadable.Idle
        _progress.value = null
        _saved.value = Loadable.Idle
    }

    fun loadLink(link: String) {
        when (val source = parsePlaylistLink(link)) {
            null -> {
                job?.cancel()
                _review.value = Loadable.Failed("Use a YouTube or public Spotify playlist link.")
            }
            is PlaylistLink.YouTube -> load("Could not load this YouTube playlist.") { importYouTube(source.id) }
            is PlaylistLink.Spotify -> load("Could not read this public Spotify playlist.") {
                matchImport(readSpotifyPlaylist(app.http, source.id), ::showProgress, YouTube::searchSongs)
            }
        }
    }

    fun loadCsv(uri: Uri) = load("Could not read this CSV file. Check that it has title and artist columns.") {
        val source = withContext(Dispatchers.IO) {
            require(uri.scheme == ContentResolver.SCHEME_CONTENT)
            checkNotNull(app.contentResolver.openInputStream(uri)).readPlaylistCsv()
        }
        matchImport(source, ::showProgress, YouTube::searchSongs)
    }

    private fun showProgress(progress: ImportProgress) {
        _progress.value = progress
    }

    private fun load(error: String, block: suspend () -> ImportReview) {
        job?.cancel()
        _progress.value = null
        _review.value = Loadable.Loading
        job = scope.launch {
            _review.value = try {
                Loadable.Ready(block())
            } catch (cause: CancellationException) {
                throw cause
            } catch (_: Exception) {
                Loadable.Failed(error)
            }
        }
    }

    suspend fun findSongs(query: String): Loadable<List<Track>> = load { searchSongs(query.trim().take(200)) }

    fun setMatch(index: Int, track: Track) {
        val review = (_review.value as? Loadable.Ready)?.value ?: return
        if (index !in review.matches.indices || !VIDEO_ID.matches(track.id)) return
        val matches = review.matches.toMutableList()
        matches[index] = matches[index].copy(track = track, searchFailed = false)
        _review.value = Loadable.Ready(review.copy(matches = matches))
    }

    fun save(name: String, tracks: List<Track>) {
        if (_saved.value == Loadable.Loading) return
        _saved.value = Loadable.Loading
        scope.launch {
            _saved.value = try {
                Loadable.Ready(app.dao.createImportedPlaylist(name.trim().take(100), tracks))
            } catch (cause: CancellationException) {
                throw cause
            } catch (_: Exception) {
                Loadable.Failed("Could not save the playlist.")
            }
        }
    }
}
