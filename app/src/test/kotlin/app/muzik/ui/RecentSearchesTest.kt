package app.muzik.ui

import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import app.muzik.MuzikApp
import app.muzik.data.SearchResults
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
            first.search("  Daft Punk  ")
            first.search("Daft Punk Live")
            first.search("DAFT PUNK")
            first.search("  ")
            assertEquals("DAFT PUNK", first.searchQuery.value)

            val reopened = model("reopened")
            assertEquals(listOf("DAFT PUNK", "Daft Punk Live"), reopened.recentSearches.value)
            reopened.suggest("daf")
            assertEquals(reopened.recentSearches.value, reopened.searchPreview.value.suggestions(reopened.recentSearches.value))
            reopened.removeRecentSearch(" daft punk ")
            assertEquals(listOf("Daft Punk Live"), reopened.searchPreview.value.suggestions(reopened.recentSearches.value))
            assertEquals(listOf("Daft Punk Live"), model("after removal").recentSearches.value)
            reopened.clearRecentSearches()
            assertEquals(emptyList<String>(), reopened.searchPreview.value.suggestions(reopened.recentSearches.value))
            assertEquals(emptyList<String>(), model("after clear").recentSearches.value)
        } finally {
            store.clear()
        }
    }
}
