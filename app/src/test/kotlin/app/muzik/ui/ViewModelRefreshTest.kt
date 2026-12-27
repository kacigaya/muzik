package app.muzik.ui

import androidx.test.core.app.ApplicationProvider
import app.kit.theme.ThemeMode
import app.muzik.MuzikApp
import app.muzik.data.model.Artist
import app.muzik.data.model.Fusion
import app.muzik.data.model.HiddenKind
import app.muzik.data.model.HitRate
import app.muzik.data.model.MixReason
import app.muzik.data.model.NEW_ARTIST_REASON
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Recommendations
import app.muzik.data.model.Seed
import app.muzik.data.model.SourceStat
import app.muzik.data.model.Track
import app.muzik.data.remote.youtube.SearchResults
import app.muzik.ui.fixtures.keepFlowsActive
import app.muzik.ui.search.SearchPreviewState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import org.robolectric.shadows.ShadowLooper
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val SAMPLING_SEED = 1L

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ViewModelRefreshTest {
    private val app get() = ApplicationProvider.getApplicationContext<MuzikApp>()
    private val songs = (1..4).map { Track("aaaaaaaaaa$it", "Song $it", "Artist", null, null, 100) }
    private val radio = (0 until 40).map { Track("e%010d".format(it), "Radio $it", "Radio artist $it", null, null, 100) }

    private fun newModel() = MuzikViewModel(app).apply { nextDraw = { null } }

    private fun shows() = runBlocking { app.dao.unplayedShows(0) }

    private fun MuzikViewModel.showPicks() = recordShown((suggestions.value as Loadable.Ready).value)

    private fun reloadWithoutLastRadioSong(model: MuzikViewModel) {
        model.hide(radio.last(), HiddenKind.TRACK)
        await { (model.suggestions.value as? Loadable.Ready)?.value?.continuation?.contains(radio.last()) == false }
    }

    private fun await(condition: () -> Boolean) {
        repeat(100) {
            ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
            if (condition()) return
            Thread.sleep(10)
        }
        fail("Condition not met")
    }

    @Test
    fun mixesRadiosFromSeveralSeedsAndSkipsASeedThatFails() {
        val other = Track("bbbbbbbbbb1", "Other", "Other artist", null, null, 100)
        runBlocking { repeat(3) { app.dao.recordPlay(other) } }
        val model = newModel().apply {
            relatedTracks = { if (it == songs[0]) throw IOException("offline") else listOf(songs[3], songs[2]) }
        }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value.picked() == listOf(songs[3], songs[2]) }
    }

    @Test
    fun replacesAMixWhoseRadioFailsOrIsEmptyWithTheNextArtist() {
        val others = (1..6).map { Track("cccccccccc$it", "Other $it", "Artist $it", null, null, 100) }
        runBlocking { others.forEachIndexed { i, track -> repeat(10 - i) { app.dao.recordPlay(track) } } }
        val model = newModel().apply {
            relatedTracks = {
                when (it) {
                    others[0] -> throw IOException("offline")
                    others[1] -> emptyList()
                    else -> listOf(songs[2])
                }
            }
        }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value is Loadable.Ready }
        assertEquals(
            listOf(songs[0], others[2], others[3], others[4]),
            (model.suggestions.value as Loadable.Ready).value.mixes.map { it.seed.track },
        )
    }

    @Test
    fun mixFailsWithItsOwnSeedErrorWhenOnlyThatRadioFails() {
        val other = Track("bbbbbbbbbb3", "Other", "Other artist", null, null, 100)
        runBlocking { repeat(3) { app.dao.recordPlay(other) } }
        val model = newModel().apply {
            relatedTracks = { if (it == songs[0]) throw IOException("offline") else listOf(songs[3], songs[2]) }
        }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value is Loadable.Ready }
        ShadowLog.reset()
        model.openMix(Seed(songs[0], MixReason.LATEST))
        await { model.mix.value is Loadable.Failed }
        assertEquals("java.io.IOException: Details omitted.", ShadowLog.getLogsForTag("MuzikLoad").last().msg)
    }

    @Test
    fun likingASongAddsAMix() {
        val other = Track("bbbbbbbbbb2", "Other", "Other artist", null, null, 100)
        val model = newModel().apply { relatedTracks = { listOf(songs[2]) } }
        model.loadSuggestions(listOf(songs[0]))
        await { (model.suggestions.value as? Loadable.Ready)?.value?.mixes?.size == 1 }
        model.toggleLike(other)
        await { (model.suggestions.value as? Loadable.Ready)?.value?.mixes?.map { it.seed.track } == listOf(songs[0], other) }
    }

    @Test
    fun hidesASuggestionAndBringsItBackOnUndo() {
        val model = newModel().apply { relatedTracks = { listOf(songs[2], songs[3]) } }.keepFlowsActive()
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value.picked() == listOf(songs[2], songs[3]) }
        val hidden = model.hide(songs[2], HiddenKind.TRACK)
        await { model.suggestions.value.picked() == listOf(songs[3]) && model.hidden.value == listOf(hidden) }
        model.unhide(hidden)
        await { model.suggestions.value.picked() == listOf(songs[2], songs[3]) && model.hidden.value.isEmpty() }
    }

    @Test
    fun keepsSuggestionsForAnHourAfterLoading() {
        var time = 0L
        val seeds = mutableListOf<Track>()
        val model = newModel().apply {
            now = { time }
            relatedTracks = {
                seeds += it
                listOf(songs[3])
            }
        }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value.picked() == listOf(songs[3]) }

        time = TimeUnit.HOURS.toMillis(1)
        model.loadSuggestions(listOf(songs[1], songs[0]))
        time++
        model.loadSuggestions(listOf(songs[2], songs[1], songs[0]))
        await { (model.suggestions.value as? Loadable.Ready)?.value?.mixes?.single()?.seed?.track == songs[2] }
        assertEquals(listOf(songs[0], songs[2]), seeds)
    }

    @Test
    fun forcedRefreshUsesNewestHistoryAndKeepsReadyWhileLoading() {
        val started = CompletableDeferred<Unit>()
        val next = CompletableDeferred<List<Track>>()
        val model = newModel().apply {
            now = { 0L }
            relatedTracks = {
                if (it == songs[0]) listOf(songs[2]) else {
                    started.complete(Unit)
                    next.await()
                }
            }
        }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value.picked() == listOf(songs[2]) }
        model.loadSuggestions(listOf(songs[1], songs[0]))
        model.setNewArtists(false)
        await { started.isCompleted }
        assertEquals(listOf(songs[2]), model.suggestions.value.picked())
        next.complete(listOf(songs[3]))
        await { model.suggestions.value.picked() == listOf(songs[3]) }
    }

    @Test
    fun pullToRefreshReloadsWithinTheHourUntilTheNewestLoadEnds() {
        val gate = CompletableDeferred<Unit>()
        var waiting = false
        var gated = 0
        var radio = listOf(songs[2])
        val model = newModel().apply {
            now = { 0L }
            relatedTracks = {
                if (waiting) {
                    gated++
                    gate.await()
                }
                radio
            }
        }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value.picked() == listOf(songs[2]) }
        waiting = true
        radio = listOf(songs[3])
        model.refreshSuggestions()
        await { model.refreshing.value && gated == 1 }
        model.setNewArtists(false)
        await { gated == 2 }
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        assertTrue(model.refreshing.value)
        assertEquals(listOf(songs[2]), model.suggestions.value.picked())
        gate.complete(Unit)
        await { model.suggestions.value.picked() == listOf(songs[3]) && !model.refreshing.value }
    }

    @Test
    fun retriesFailedSuggestionsForTheSameSong() {
        val model = newModel().apply { relatedTracks = { throw IOException("offline") } }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value is Loadable.Failed }
        model.relatedTracks = { listOf(songs[2]) }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value.picked() == listOf(songs[2]) }
    }

    @Test
    fun forcedReloadsKeepTheSampledPicksOfTheSameSeed() {
        var draws = 0
        val model = MuzikViewModel(app).apply {
            nextDraw = { draws++; SAMPLING_SEED }
            relatedTracks = { radio }
        }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value is Loadable.Ready }
        val picks = model.suggestions.value.picked()
        reloadWithoutLastRadioSong(model)
        assertEquals(picks, model.suggestions.value.picked())
        assertEquals(1, draws)

        val other = MuzikViewModel(app).apply {
            nextDraw = { SAMPLING_SEED }
            relatedTracks = { radio }
        }
        other.loadSuggestions(listOf(songs[0]))
        await { other.suggestions.value is Loadable.Ready }
        assertEquals(picks, other.suggestions.value.picked())
    }

    @Test
    fun undoBringsBackAHiddenSampledPick() {
        val model = MuzikViewModel(app).apply {
            nextDraw = { SAMPLING_SEED }
            relatedTracks = { radio }
        }.keepFlowsActive()
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value is Loadable.Ready }
        val picks = model.suggestions.value.picked()!!
        val hidden = model.hide(picks.last(), HiddenKind.TRACK)
        await { model.suggestions.value.picked()?.contains(picks.last()) == false }
        model.unhide(hidden)
        await { model.suggestions.value.picked() == picks }
    }

    @Test
    fun startsANewDrawAfterAnHourEvenOnAForcedReload() {
        var time = 0L
        var draws = 0
        val model = MuzikViewModel(app).apply {
            now = { time }
            nextDraw = { draws++; null }
            relatedTracks = { radio }
        }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value is Loadable.Ready }
        time = TimeUnit.MINUTES.toMillis(50)
        reloadWithoutLastRadioSong(model)
        assertEquals(1, draws)
        time = TimeUnit.MINUTES.toMillis(61)
        model.setNewArtists(false)
        await { draws == 2 }
    }

    @Test
    fun recordsShownPicksOncePerDrawAndRanksThemLowerAfterARefresh() {
        val model = newModel().apply { relatedTracks = { radio } }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value.picked() == radio.take(3) }
        assertEquals(emptyList<Any>(), shows())
        model.showPicks()
        await { shows().size == 3 }
        reloadWithoutLastRadioSong(model)
        model.showPicks()
        model.refreshSuggestions()
        await { model.suggestions.value.picked() == radio.subList(3, 6) }
        assertEquals(radio.take(3).map { it.id to 1 }, shows().sortedBy { it.trackId }.map { it.trackId to it.shows })
        model.showPicks()
        await { shows().size == 6 }
    }

    @Test
    fun suggestionStatsCountOnlyUnskippedPlaysFromSuggestions() {
        val model = newModel().apply { relatedTracks = { radio } }
        model.loadSuggestions(listOf(songs[0]))
        await { model.suggestions.value is Loadable.Ready }
        model.showPicks()
        await { shows().size == 3 }
        val stats = runBlocking {
            app.dao.recordPlay(radio[0], source = PlaySource.SUGGESTION)
            app.dao.recordPlay(radio[1], source = PlaySource.SUGGESTION)
            app.dao.markSkipped(radio[1].id)
            app.dao.recordPlay(radio[2], source = PlaySource.SEARCH)
            model.suggestionStats()
        }
        assertEquals(listOf(HitRate("LATEST", 3, 1, 3), HitRate(NEW_ARTIST_REASON, 3, 1, 3)), stats.reasons)
        assertEquals(listOf(HitRate("RANK_SUM", 3, 1, 3)), stats.fusions)
        assertEquals(listOf(SourceStat(PlaySource.SUGGESTION, 2, 1), SourceStat(PlaySource.SEARCH, 1, 0)), stats.sources)
    }

    @Test
    fun keepsTheSavedRankingMethod() {
        assertEquals(Fusion.RANK_SUM, newModel().fusion.value)
        newModel().setFusion(Fusion.RECIPROCAL)
        assertEquals(Fusion.RECIPROCAL, newModel().fusion.value)
    }

    @Test
    fun historyLoadsEvenWhenRoomReturnsAnEmptyList() {
        val model = MuzikViewModel(app)
        assertFalse(model.historyLoaded.value)
        await { model.historyLoaded.value }
        assertEquals(emptyList<Track>(), model.recentlyPlayed.value)
        runBlocking { app.dao.recordPlay(songs[0]) }
        await { model.recentlyPlayed.value == listOf(songs[0]) }
    }

    @Test
    fun artistLookupPrefersExactNameAndCachesNormalizedName() = runBlocking {
        val exact = Artist("UC" + "1".repeat(22), "Artist\tName", null)
        val partial = Artist("UC" + "2".repeat(22), "Artist Name Tribute", null)
        val invalid = Artist("invalid", "Artist Name", null)
        val queries = mutableListOf<String>()
        val model = MuzikViewModel(app).apply {
            findArtists = {
                queries += it
                listOf(partial, invalid, exact)
            }
        }
        assertEquals(exact, model.artistOf(songs[0].copy(artist = " Artist  Name ")))
        assertEquals(exact, model.artistOf(songs[1].copy(artist = "artist name")))
        assertEquals(listOf("Artist Name"), queries)
    }

    @Test
    fun artistLookupTriesTheFirstCreditForEachSeparator() = runBlocking {
        val first = Artist("UC" + "1".repeat(22), "First Artist", null)
        val partial = Artist("UC" + "2".repeat(22), "First Artist and Guests", null)
        val queries = mutableListOf<String>()
        val model = MuzikViewModel(app).apply {
            findArtists = {
                queries += it
                if (it == first.name) listOf(first) else listOf(partial)
            }
        }
        for (separator in listOf(", ", " & ", " x ", " FEAT. ", " ft. ")) {
            val name = "First Artist${separator}Guest"
            assertEquals(first, model.artistOf(songs[0].copy(artist = name)))
            assertEquals(listOf(name, first.name), queries.takeLast(2))
        }
    }

    @Test
    fun artistLookupStripsCommonAffixes() = runBlocking {
        val artist = Artist("UC" + "1".repeat(22), "Artist", null)
        val model = MuzikViewModel(app).apply {
            findArtists = { if (it == artist.name) listOf(artist) else emptyList() }
        }
        for (name in listOf("Artist - topic", "Artist - Official", "Artist - Officiel", "OFFICIAL Artist", "Artist Official", "ArtistVEVO")) {
            assertEquals(artist, model.artistOf(songs[0].copy(artist = name)))
        }
        assertEquals(artist, model.artistOf(songs[0].copy(artist = "Artist - Topic feat. Guest")))
    }

    @Test
    fun artistLookupAcceptsARelatedFirstResultAndCachesUnrelatedMisses() = runBlocking {
        val related = Artist("UC" + "1".repeat(22), "The Artist", null)
        val unrelated = Artist("UC" + "2".repeat(22), "Other", null)
        val lowerRanked = Artist("UC" + "3".repeat(22), "Unknown Tribute", null)
        val queries = mutableListOf<String>()
        val model = MuzikViewModel(app).apply {
            findArtists = {
                queries += it
                if (it == "Artist") listOf(related) else listOf(unrelated, lowerRanked)
            }
        }
        assertEquals(related, model.artistOf(songs[0]))
        assertNull(model.artistOf(songs[0].copy(artist = "Unknown")))
        assertNull(model.artistOf(songs[1].copy(artist = " UNKNOWN ")))
        assertEquals(listOf("Artist", "Unknown"), queries)
    }

    @Test
    fun artistLookupReturnsNullOnNetworkErrorAndCanRetry() = runBlocking {
        val model = MuzikViewModel(app).apply { findArtists = { throw IOException("offline") } }
        assertNull(model.artistOf(songs[0]))
        val artist = Artist("UC" + "1".repeat(22), "Artist", null)
        model.findArtists = { listOf(artist) }
        assertEquals(artist, model.artistOf(songs[0]))
    }

    @Test
    fun previewsArtistsAndReusesCompleteResults() {
        var fullSearches = 0
        var songSearches = 0
        val artist = Artist("UC" + "1".repeat(22), "Artist", null)
        val results = SearchResults(songs, emptyList(), emptyList(), listOf(artist))
        val model = MuzikViewModel(app).apply {
            searchMusic = { fullSearches++; results }
            searchSongs = { songSearches++; songs.take(1) }
            searchAlbums = { emptyList() }
            findArtists = { listOf(artist) }
            suggestSearch = { emptyList() }
        }
        model.search.suggest("song")
        await { model.search.preview.value.songs == Loadable.Ready(songs.take(1)) }
        await { model.search.preview.value.artists == Loadable.Ready(listOf(artist)) }
        assertEquals(0, fullSearches)
        model.search.submit("song")
        await { model.search.results.value == Loadable.Ready(results) }
        assertEquals(SearchPreviewState(), model.search.preview.value)
        model.search.suggest("song")
        assertEquals(Loadable.Ready(songs), model.search.preview.value.songs)
        assertEquals(Loadable.Ready(listOf(artist)), model.search.preview.value.artists)
        model.search.submit("song")
        await { model.search.results.value == Loadable.Ready(results) }
        assertEquals(1, fullSearches)
        assertEquals(1, songSearches)
    }

    @Test
    fun albumFailureLeavesSongsAndTermsUsable() {
        val albumFinished = CompletableDeferred<Unit>()
        val model = MuzikViewModel(app).apply {
            searchSongs = { songs }
            searchAlbums = { albumFinished.await(); throw IOException("offline") }
            findArtists = { throw IOException("offline") }
            suggestSearch = { listOf("song live") }
        }
        model.search.suggest("song")
        await {
            val preview = model.search.preview.value
            preview.songs == Loadable.Ready(songs) && preview.terms == Loadable.Ready(listOf("song live")) &&
                preview.artists is Loadable.Failed
        }
        assertEquals(Loadable.Loading, model.search.preview.value.albums)
        albumFinished.complete(Unit)
        await { model.search.preview.value.albums is Loadable.Failed }
        assertEquals(Loadable.Ready(songs), model.search.preview.value.songs)
        assertEquals(listOf("song live"), model.search.preview.value.suggestions(emptyList()))
    }

    @Test
    fun canceledPreviewCannotPublishIntoARepeatedQuery() {
        val stale = CompletableDeferred<Unit>()
        val newer = CompletableDeferred<Unit>()
        var attempts = 0
        val model = MuzikViewModel(app).apply {
            searchSongs = {
                if (++attempts == 1) {
                    withContext(NonCancellable) { stale.await() }
                    songs.take(1)
                } else {
                    newer.await()
                    songs.drop(1)
                }
            }
            searchAlbums = { emptyList() }
            findArtists = { emptyList() }
            suggestSearch = { emptyList() }
        }
        model.search.suggest("song")
        await { attempts == 1 }
        model.search.suggest("another")
        assertEquals(Loadable.Loading, model.search.preview.value.songs)
        model.search.suggest("")
        assertEquals(SearchPreviewState(), model.search.preview.value)
        model.search.suggest("song")
        await { attempts == 2 }
        stale.complete(Unit)
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        assertEquals(Loadable.Loading, model.search.preview.value.songs)
        newer.complete(Unit)
        await { model.search.preview.value.songs == Loadable.Ready(songs.drop(1)) }
    }

    @Test
    fun keepsTheSavedThemeAndDynamicColor() {
        MuzikViewModel(app).apply {
            assertEquals(ThemeMode.System, themeMode.value)
            assertTrue(dynamicColor.value)
            assertFalse(tiltCover.value)
            setTiltCover(true)
            setThemeMode(ThemeMode.Dark)
            setDynamicColor(false)
        }
        MuzikViewModel(app).apply {
            assertEquals(ThemeMode.Dark, themeMode.value)
            assertFalse(dynamicColor.value)
            assertTrue(tiltCover.value)
        }
        app.getSharedPreferences("appearance", 0).edit().putString("theme_mode", "Amoled").commit()
        assertEquals(ThemeMode.System, MuzikViewModel(app).themeMode.value)
    }
}

internal fun Loadable<Recommendations>.picked(): List<Track>? = (this as? Loadable.Ready)?.value?.picks?.map { it.track }
