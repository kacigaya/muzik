package app.muzik.ui

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal fun MuzikViewModel.keepFlowsActive() = apply {
    viewModelScope.launch {
        merge(likes, playlists, followStatuses, downloads, downloadedTracks, search.downloadMatches, mostPlayed, playedArtists, hidden).collect {}
    }
}
