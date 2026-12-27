package app.muzik.ui.fixtures

import androidx.lifecycle.viewModelScope
import app.muzik.ui.MuzikViewModel
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal fun MuzikViewModel.keepFlowsActive() = apply {
    viewModelScope.launch {
        merge(likes, playlists, followStatuses, downloads, downloadedTracks, search.downloadMatches, mostPlayed, playedArtists, hidden).collect {}
    }
}
