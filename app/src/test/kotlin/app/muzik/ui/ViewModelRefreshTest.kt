package app.muzik.ui

import androidx.test.core.app.ApplicationProvider
import app.muzik.MuzikApp
import app.muzik.data.AppUpdate
import app.muzik.data.SearchResults
import app.muzik.data.Track
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.IOException
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ViewModelRefreshTest {
    private val app get() = ApplicationProvider.getApplicationContext<MuzikApp>()
    private val songs = (1..4).map { Track("aaaaaaaaaa$it", "Song $it", "Artist", null, null, 100) }

    private fun await(condition: () -> Boolean) {
        repeat(100) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            if (condition()) return
            Thread.sleep(10)
        }
        fail("Condition not met")
    }

    @Test
    fun keepsSuggestionsWhileTheNextSongLoads() {
        val next = CompletableDeferred<List<Track>>()
        val model = MuzikViewModel(app).apply { relatedTracks = { if (it == songs[0]) listOf(songs[2]) else next.await() } }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value == Loadable.Ready(listOf(songs[2])) }
        model.loadSuggestions(listOf(songs[1], songs[0]))
        ShadowLooper.idleMainLooper()
        assertEquals(Loadable.Ready(listOf(songs[2])), model.suggestions.value)
        next.complete(listOf(songs[3]))
        await { model.suggestions.value == Loadable.Ready(listOf(songs[3])) }
    }

    @Test
    fun submittingTheTypedTextReusesItsPreview() {
        var searches = 0
        val results = SearchResults(songs, emptyList(), emptyList())
        val model = MuzikViewModel(app).apply {
            searchMusic = { searches++; results }
            suggestSearch = { emptyList() }
        }
        model.suggest("song")
        await { model.typedResults.value == results }
        model.search("song")
        await { model.search.value == Loadable.Ready(results) }
        assertEquals(1, searches)
        model.suggest("")
        assertEquals(null, model.typedResults.value)
    }

    @Test
    fun clearsOldPreviewAndSubmitsTheNewQuery() {
        val first = SearchResults(listOf(songs[0]), emptyList(), emptyList())
        val second = SearchResults(listOf(songs[1]), emptyList(), emptyList())
        val model = MuzikViewModel(app).apply {
            searchMusic = { if (it == "first") first else second }
            suggestSearch = { emptyList() }
        }
        model.suggest("first")
        await { model.typedResults.value == first }
        model.suggest("second")
        assertNull(model.typedResults.value)
        model.search("second")
        await { model.search.value == Loadable.Ready(second) }
    }

    @Test
    fun canceledDownloadCannotPublishLateProgressOrFailure() {
        val update = AppUpdate("0.9.0", "", "", "")
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        val finished = CompletableDeferred<Unit>()
        val model = MuzikViewModel(app).apply {
            latestUpdate = { update }
            downloadUpdate = { _, progress ->
                try {
                    withContext(NonCancellable) {
                        started.complete(Unit)
                        finish.await()
                        progress(0.5f)
                        throw IOException("Download failed")
                    }
                } finally {
                    finished.complete(Unit)
                }
            }
        }
        model.checkForUpdate()
        await { model.update.value == UpdateState.Available(update) }
        model.installUpdate()
        await { started.isCompleted }
        model.dismissUpdate()
        finish.complete(Unit)
        await { finished.isCompleted }
        ShadowLooper.idleMainLooper()
        assertEquals(UpdateState.None, model.update.value)
    }

    @Test
    fun checksForUpdatesAtMostTwiceADay() {
        var checks = 0
        val model = MuzikViewModel(app).apply { latestUpdate = { checks++; null } }
        val start = 1_000_000_000L
        model.checkForUpdate(start)
        model.checkForUpdate(start + TimeUnit.HOURS.toMillis(11))
        await { checks == 1 }
        model.checkForUpdate(start + TimeUnit.HOURS.toMillis(12))
        await { checks == 2 }
        assertEquals(UpdateState.None, model.update.value)
    }
}
