package app.muzik.ui.search

import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import app.muzik.MuzikApp
import app.muzik.data.remote.youtube.SearchResults
import app.muzik.ui.MuzikViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecentSearchesTest {
    @Test
    fun persistsSubmissionsAndUpdatesLocalSuggestionsOnRemoval() {
        val app = ApplicationProvider.getApplicationContext<MuzikApp>()
        val store = ViewModelStore()
        fun model(key: String) = MuzikViewModel(app).apply {
            store.put(key, this)
            searchMusic = { SearchResults(emptyList(), emptyList(), emptyList()) }
            suggestSearch = { emptyList() }
            searchSongs = { emptyList() }
            searchAlbums = { emptyList() }
            findArtists = { emptyList() }
        }

        try {
            val first = model("first")
            first.search.submit("  Daft Punk  ")
            first.search.submit("Daft Punk Live")
            first.search.submit("DAFT PUNK")
            first.search.submit("  ")
            assertEquals("DAFT PUNK", first.search.query.value)

            val reopened = model("reopened")
            assertEquals(listOf("DAFT PUNK", "Daft Punk Live"), reopened.search.recent.value)
            reopened.search.suggest("daf")
            assertEquals(reopened.search.recent.value, reopened.search.preview.value.suggestions(reopened.search.recent.value))
            reopened.search.removeRecent(" daft punk ")
            assertEquals(listOf("Daft Punk Live"), reopened.search.preview.value.suggestions(reopened.search.recent.value))
            assertEquals(listOf("Daft Punk Live"), model("after removal").search.recent.value)
            reopened.search.clearRecent()
            assertEquals(emptyList<String>(), reopened.search.preview.value.suggestions(reopened.search.recent.value))
            assertEquals(emptyList<String>(), model("after clear").search.recent.value)
        } finally {
            store.clear()
        }
    }
}
