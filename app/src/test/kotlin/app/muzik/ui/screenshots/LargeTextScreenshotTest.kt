package app.muzik.ui.screenshots

import androidx.compose.foundation.layout.size
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.muzik.ui.Loadable
import app.muzik.ui.PlayerState
import app.muzik.ui.fixtures.ScreenshotCase
import app.muzik.ui.fixtures.tracks
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi", fontScale = 2f)
class LargeTextScreenshotTest : ScreenshotCase() {
    @Test
    fun searchBrowse() {
        show()
        openSearch()
        capture("large-text/large_text_search_browse")
    }

    @Test
    fun albumWithMiniPlayer() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        search()
        capture("large-text/large_text_search_results")
        openAlbum()
        capture("large-text/large_text_album")
    }

    @Test
    fun homeMixes() {
        seedMixes()
        show()
        awaitRoom { (model.suggestions.value as? Loadable.Ready)?.value?.mixes?.size == 2 }
        capture("large-text/large_text_home_mixes")
    }

    @Test
    fun nowPlaying() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        compose.onNodeWithText("Morning Light").performClick()
        capture("large-text/large_text_now_playing", wholeScreen = true)
    }
}
