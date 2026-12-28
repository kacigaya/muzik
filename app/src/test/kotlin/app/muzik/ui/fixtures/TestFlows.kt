package app.muzik.ui.fixtures

import androidx.lifecycle.viewModelScope
import app.muzik.ui.MuzikViewModel
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import org.junit.Assert.fail
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

internal fun MuzikViewModel.keepFlowsActive() = apply {
    viewModelScope.launch {
        merge(likes, playlists, followStatuses, downloads, downloadedTracks, search.downloadMatches, mostPlayed, playedArtists, hidden).collect {}
    }
}

internal fun await(condition: () -> Boolean) {
    repeat(100) {
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        if (condition()) return
        Thread.sleep(10)
    }
    fail("Condition not met")
}
