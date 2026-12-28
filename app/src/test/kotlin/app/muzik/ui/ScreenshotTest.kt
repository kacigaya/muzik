package app.muzik.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import app.muzik.controls.ControlState
import app.muzik.controls.widgetViews
import java.io.File
import java.net.URI
import androidx.compose.material3.ExperimentalMaterial3Api
import kotlinx.serialization.json.Json
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performImeAction
import androidx.test.espresso.Espresso
import java.util.concurrent.TimeUnit
import org.robolectric.shadows.ShadowLooper
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import app.muzik.BuildConfig
import app.muzik.MuzikApp
import app.muzik.playback.PlaybackFailure
import app.muzik.download.FOLLOW_STATUS
import app.kit.theme.ThemeMode
import app.kit.update.AppUpdate
import app.kit.update.LastCheck
import app.kit.update.UpdateState
import app.muzik.data.Artist
import app.muzik.data.ArtistPage
import app.muzik.data.CollectionKind
import app.muzik.data.Download
import app.muzik.data.DownloadState
import app.muzik.data.ImportMatch
import app.muzik.data.ImportReview
import app.muzik.data.Lyrics
import app.muzik.data.MusicCollection
import app.muzik.data.Playlist
import app.muzik.data.SearchResults
import app.muzik.data.SongQuery
import app.muzik.data.Like
import app.muzik.data.Track
import app.muzik.playback.Sleep
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import app.muzik.data.Fusion
import app.muzik.data.HiddenKind
import app.muzik.data.MixReason
import app.muzik.data.NEW_ARTIST_REASON
import app.muzik.data.PlaySource
import app.muzik.data.Show
import app.muzik.data.toCollection
import app.muzik.data.toHidden
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import org.junit.Assert.assertTrue
import kotlin.math.abs
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private fun hasCustomAction(label: String) = SemanticsMatcher("has the $label action") { node ->
    node.config.getOrNull(SemanticsActions.CustomActions)?.any { it.label == label } == true
}

private val tracks = listOf(
    Track("aaaaaaaaaa1", "Morning Light", "The Harbor Lights", "Harbor Nights", coverUrl("dawn"), 215),
    Track("aaaaaaaaaa2", "Slow Tide", "The Harbor Lights", "Harbor Nights", coverUrl("tide"), 187),
    Track("aaaaaaaaaa3", "Paper Boats", "Mira Vale", null, coverUrl("paper"), 242),
    Track("aaaaaaaaaa4", "Lanterns", "Mira Vale", null, coverUrl("lantern"), 199),
)
private val mixSongs = listOf(
    Track("bbbbbbbbbb1", "Cold Water", "Ada Quinn", null, coverUrl("tide"), 201),
    Track("bbbbbbbbbb2", "Signal Fires", "Northbound", null, coverUrl("lantern"), 224),
    Track("bbbbbbbbbb3", "Glasshouse", "Juniper Row", null, coverUrl("paper"), 189),
    Track("bbbbbbbbbb4", "Undertow", "The Harbor Lights", null, coverUrl("tide"), 247),
)
private val album = MusicCollection("OLAK5uy_album0001", CollectionKind.ALBUM, "Harbor Nights", "The Harbor Lights · 2 songs", coverUrl("dawn"))
private val playlist = MusicCollection("PLplaylist000001", CollectionKind.PLAYLIST, "Quiet Evenings", "Muzik · 4 tracks", coverUrl("lantern"))
private val artist = Artist("UCharborlights00000000ab", "The Harbor Lights", coverUrl("portrait"))
private val results = SearchResults(tracks, listOf(album), listOf(playlist), listOf(artist))
private val sampleLyrics = Lyrics("[00:00.00]First light on the water\n[00:30.00]Boats leave the harbor\n[01:00.00]We sing the slow tide home\n[01:30.00]Lanterns on the shore\n[02:00.00]Огни гавани\n")

private fun chip(label: String) = hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

internal val openPlayer = SemanticsMatcher("opens the player") { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Open player" }

@OptIn(ExperimentalMaterial3Api::class)
abstract class ScreenshotCase {
    @get:Rule val compose = createComposeRule()
    protected val app: MuzikApp get() = ApplicationProvider.getApplicationContext()
    protected lateinit var model: MuzikViewModel
    protected var dark by mutableStateOf(false)
    private lateinit var navigation: NavigationEventDispatcher

    @Before
    fun setUp() {
        prepareTestImages(app)
        model = newModel()
    }

    protected fun seedRecentSearches(vararg queries: String) {
        app.getSharedPreferences("search", Context.MODE_PRIVATE).edit().putString("recent", Json.encodeToString(queries.toList())).commit()
        model = newModel()
    }

    private fun newModel() =
        MuzikViewModel(app).apply {
            searchMusic = { results }
            searchSongs = { results.songs }
            searchAlbums = { results.albums }
            findArtists = { results.artists }
            suggestSearch = { emptyList() }
            collectionTracks = { tracks.take(2) }
            findLyrics = { sampleLyrics }
            artistPage = { ArtistPage(tracks.take(2), listOf(album)) }
            relatedTracks = { tracks.drop(2) }
            nextDraw = { null }
        }.keepFlowsActive()

    protected fun show(overlay: @Composable () -> Unit = {}) {
        compose.setContent {
            MuzikTheme(if (dark) ThemeMode.Dark else ThemeMode.Light, dynamicColor = false) {
                // Press ripples fade on the platform clock, which would make captures flaky.
                CompositionLocalProvider(LocalRippleConfiguration provides null) {
                    navigation = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
                    MuzikRoot(model)
                    overlay()
                }
            }
        }
        awaitRoom { model.historyLoaded.value }
    }

    protected fun backGesture(vararg steps: Float): DirectNavigationEventInput {
        val input = DirectNavigationEventInput()
        compose.runOnUiThread {
            navigation.addInput(input)
            input.backStarted(NavigationEvent(NavigationEvent.EDGE_RIGHT, 0f, 400f, 900f))
            for (progress in steps) input.backProgressed(NavigationEvent(NavigationEvent.EDGE_RIGHT, progress, 400f, 900f))
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        return input
    }

    protected fun awaitRoom(condition: () -> Boolean) = compose.waitUntil(5_000) {
        ShadowLooper.idleMainLooper(100, TimeUnit.MILLISECONDS)
        condition()
    }

    protected fun seedMixes() {
        val dao = app.dao
        val now = System.currentTimeMillis()
        runBlocking {
            dao.recordPlay(tracks[2], now - 3_000)
            dao.recordPlay(tracks[2], now - 2_000)
            dao.like(tracks[3])
            dao.recordPlay(tracks[0], now - 1_000)
        }
        model.relatedTracks = { seed -> if (seed.id == tracks[0].id) mixSongs else listOf(mixSongs[0], mixSongs[3], tracks[1]) }
    }

    protected fun openTab(label: String) = compose.onNode((hasContentDescription(label) or hasText(label)) and hasClickAction() and !hasSetTextAction()).performClick()

    protected fun openSearch() = openTab("Search")

    protected fun search(query: String = "harbor") {
        openSearch()
        compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasSetTextAction() and isFocused()).onLast().run {
            performTextInput(query)
            performImeAction()
        }
        compose.waitUntil(5_000) { model.search.results.value is Loadable.Ready }
        compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
    }

    protected fun openAlbum() {
        compose.onNode(chip("Albums")).performClick()
        compose.onNodeWithText("Harbor Nights").performClick()
        compose.waitForIdle()
        compose.waitUntil(5_000) { model.collection.value is Loadable.Ready }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    protected fun capture(name: String, wholeScreen: Boolean = false) {
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(outputDirectoryPath = "build/outputs/roborazzi", changeThreshold = 0.0001f))
        for (theme in listOf("light", "dark")) {
            val switched = dark != (theme == "dark")
            dark = theme == "dark"
            compose.waitForIdle()
            if (switched && !compose.mainClock.autoAdvance) compose.mainClock.advanceTimeBy(1_000)
            assertNamedActions()
            val path = "src/test/screenshots/${name}_$theme.png"
            if (wholeScreen) captureScreenRoboImage(path, options) else compose.onRoot().captureRoboImage(path, roborazziOptions = options)
        }
    }

    private fun assertNamedActions() {
        val unnamed = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() &&
                node.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty() &&
                node.config.getOrNull(SemanticsProperties.EditableText) == null
        }
        assertTrue("Clickable nodes without a name: ${unnamed.map { it.config }}", unnamed.isEmpty())
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class ScreenshotTest : ScreenshotCase() {
    @Test
    fun searchIdle() {
        show()
        openSearch()
        assertTrue(compose.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty())
        capture("search_idle")
    }

    @Test
    fun searchRecent() {
        seedRecentSearches("mira vale", "harbor nights", "paper boats")
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking {
            dao.recordPlay(tracks[0], 1)
            dao.recordPlay(tracks[2], 2)
            dao.recordPlay(tracks[1], 3)
        }
        show()
        awaitRoom { model.playedArtists.value.size == 2 && model.suggestions.value is Loadable.Ready }
        compose.waitForIdle()
        openSearch()
        capture("search_recent")
    }

    @Test
    fun searchTabOpensTheKeyboardAfterRecreation() {
        val restorer = StateRestorationTester(compose)
        restorer.setContent { MuzikTheme(dynamicColor = false) { MuzikRoot(model) } }
        openSearch()
        compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty() }
        Espresso.pressBack()
        compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size == 1 }
        restorer.emulateSavedInstanceStateRestore()
        openSearch()
        compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun searchTabAndFieldStartPlatformTextInput() {
        var sessions = 0
        compose.setContent {
            InterceptPlatformTextInput(interceptor = { request, next ->
                sessions++
                next.startInputMethod(request)
            }) {
                MuzikTheme(dynamicColor = false) { MuzikRoot(model) }
            }
        }
        openSearch()
        compose.runOnIdle { assertEquals(1, sessions) }
        compose.onNodeWithContentDescription("Close search").performClick()
        compose.onNode(hasSetTextAction()).performTouchInput { click() }
        compose.runOnIdle { assertEquals(2, sessions) }
    }

    @Test
    fun recentSearchesWithKeyLikeTextShowOnce() {
        seedRecentSearches("recent-title", "0", "term-0")
        show()
        openSearch()
        compose.onAllNodes(hasText("recent-title")).fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
        compose.onAllNodes(hasText("term-0")).fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
    }

    @Test
    fun searchTopArtistAndFilters() {
        show()
        search("The Harbor Lights")
        capture("search_top_artist")
        compose.onNode(chip("Albums")).performClick()
        capture("search_albums")
    }

    @Test
    fun searchSuggestions() {
        seedRecentSearches("harbor nights")
        val albumResult = CompletableDeferred<List<MusicCollection>>()
        val artistResult = CompletableDeferred<List<Artist>>()
        model.searchAlbums = { albumResult.await() }
        model.findArtists = { artistResult.await() }
        model.suggestSearch = { listOf("harbor lights", "harbor nights live") }
        runBlocking { ApplicationProvider.getApplicationContext<MuzikApp>().dao.like(tracks[0]) }
        show()
        search("paper boats")
        openSearch()
        compose.onAllNodes(hasSetTextAction() and isFocused()).onLast().performTextReplacement("harbor")
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        awaitRoom {
            val preview = model.search.preview.value
            preview.terms is Loadable.Ready && preview.library is Loadable.Ready
        }
        compose.onNodeWithText("Liked · The Harbor Lights").assertExists()
        val term = compose.onNodeWithText("harbor lights")
        val before = term.fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { albumResult.complete(listOf(album)) }
        awaitRoom { model.search.preview.value.albums == Loadable.Ready(listOf(album)) }
        val albumPreview = compose.onNodeWithText("Album · ${album.subtitle}")
        albumPreview.assertExists()
        assertEquals(before, term.fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { artistResult.complete(listOf(artist)) }
        awaitRoom { model.search.preview.value.artists == Loadable.Ready(listOf(artist)) }
        val artistPreview = compose.onNodeWithText("Artist")
        artistPreview.assertExists()
        assertEquals(before, term.fetchSemanticsNode().boundsInRoot)
        capture("search_suggestions", wholeScreen = true)
        albumPreview.performClick()
        compose.waitUntil(5_000) { model.collection.value is Loadable.Ready }
        assertEquals("paper boats", model.search.query.value)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNode(hasSetTextAction() and hasText("harbor")).performTouchInput { click() }
        awaitRoom { model.search.preview.value.artists is Loadable.Ready }
        artistPreview.performClick()
        awaitRoom { model.artist.value is Loadable.Ready }
        assertEquals("paper boats", model.search.query.value)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNode(hasSetTextAction() and hasText("harbor")).performTouchInput { click() }
        awaitRoom { model.search.preview.value.terms is Loadable.Ready }
        term.performClick()
        compose.waitUntil(5_000) { model.search.results.value is Loadable.Ready }
        compose.onNodeWithText("harbor nights live").assertDoesNotExist()
    }

    @Test
    fun backClosesThePlayerBeforeThePage() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        search()
        openAlbum()
        capture("mini_player")
        compose.onNode(openPlayer).performClick()
        compose.onNodeWithContentDescription("Close player").assertExists()
        compose.onNodeWithContentDescription("Download all").assertDoesNotExist()
        Espresso.pressBack()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Close player").assertDoesNotExist()
        compose.onNodeWithContentDescription("Download all").assertExists()
        Espresso.pressBack()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Download all").assertDoesNotExist()
    }

    @Test
    fun backClosesThePlayerBeforeTheSearchResults() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, durationMs = 215_000, hasNext = true))
        show()
        search()
        backClosesOnlyThePlayer()
        assertTrue(model.search.results.value is Loadable.Ready)
    }

    @Test
    fun backClosesThePlayerBeforeThePlaylistEditor() {
        runBlocking { app.dao.addToPlaylist(app.dao.createPlaylist(Playlist(name = "Road trip")), tracks) }
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, durationMs = 215_000, hasNext = true))
        show()
        openTab("Library")
        awaitRoom { model.playlists.value.isNotEmpty() }
        compose.onNodeWithText("Road trip").performClick()
        awaitRoom { compose.onAllNodes(hasText("4 songs", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("More for Road trip").performClick()
        compose.onNodeWithText("Edit playlist").performClick()
        compose.waitForIdle()
        backClosesOnlyThePlayer()
        compose.onNodeWithContentDescription("Rename playlist").assertExists()
    }

    private fun backClosesOnlyThePlayer() {
        compose.onNode(openPlayer).performClick()
        compose.onNodeWithText("Lyrics").performClick()
        compose.waitForIdle()
        Espresso.pressBack()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Close player").assertExists()
        Espresso.pressBack()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Close player").assertDoesNotExist()
    }

    @Test
    fun coverDoesNotJumpWhenThePlayerLands() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        compose.onNode(openPlayer).performClick()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val landed = compose.onRoot().captureToImage().asAndroidBitmap()
        backGesture(0.0001f)
        val moving = compose.onRoot().captureToImage().asAndroidBitmap()
        val side = landed.width
        val before = IntArray(side * side).also { landed.getPixels(it, 0, side, 0, 0, side, side) }
        val after = IntArray(side * side).also { moving.getPixels(it, 0, side, 0, 0, side, side) }
        val changed = before.indices.count { i -> listOf(16, 8, 0).any { abs((before[i] shr it and 0xFF) - (after[i] shr it and 0xFF)) > 24 } }
        assertTrue("$changed of ${before.size} cover pixels changed", changed < before.size / 2_000)
    }

    @Test
    fun playButtonGrowsFromLyricsToThePlayer() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, durationMs = 215_000, hasNext = true))
        show()
        compose.onNode(openPlayer).performClick()
        compose.onNodeWithText("Lyrics").performClick()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Lyrics").performClick()
        enteringBounds(hasContentDescription("Previous track"))
        val growing = playButtonHeight()
        assertTrue("$growing", growing > 48.dp && growing < 90.dp)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(96f, playButtonHeight().value, 0.5f)
    }

    private fun playButtonHeight(): Dp = with(compose.density) {
        compose.onAllNodes(hasContentDescription("Pause") and hasClickAction()).fetchSemanticsNodes().maxOf { it.size.height }.toDp()
    }

    @Test
    fun backFromQueueAndLyricsReturnsToThePlayer() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, durationMs = 215_000, hasNext = true))
        show()
        compose.onNode(openPlayer).performClick()
        compose.onNodeWithText("Queue").performClick()
        compose.mainClock.autoAdvance = false
        val cancelled = backGesture(0.6f)
        compose.runOnUiThread { cancelled.backCancelled() }
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Clear").assertExists()
        for (view in listOf("Queue", "Lyrics")) {
            if (view == "Lyrics") compose.onNodeWithText(view).performClick()
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Previous track").assertDoesNotExist()
            Espresso.pressBack()
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Close player").assertExists()
            compose.onNodeWithContentDescription("Previous track").assertExists()
        }
        Espresso.pressBack()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Close player").assertDoesNotExist()
    }

    @Test
    fun backFromATabReturnsHome() {
        show()
        openTab("Library")
        compose.waitForIdle()
        compose.onNode(hasContentDescription("Library") and isSelectable()).assertIsSelected()
        Espresso.pressBack()
        compose.waitForIdle()
        compose.onNode(hasContentDescription("Home") and isSelectable()).assertIsSelected()
        compose.onNodeWithContentDescription("Settings").assertDoesNotExist()
    }

    @Test
    fun tabPagesEnterFromTheSideOfTheirTab() {
        show()
        compose.mainClock.autoAdvance = false
        openTab("Library")
        assertTrue(enteringBounds(hasContentDescription("Settings")).right > 411.dp)
        compose.mainClock.advanceTimeBy(1_000)
        openTab("Search")
        assertTrue(enteringBounds(hasSetTextAction()).left < 16.dp)
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun enteringBounds(matcher: SemanticsMatcher): DpRect {
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            if (compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()) {
                compose.mainClock.advanceTimeBy(48)
                return compose.onNode(matcher).getUnclippedBoundsInRoot()
            }
        }
        throw AssertionError("The page did not appear")
    }

    @Test
    fun dragDownClosesThePlayerSoItCanOpenAgain() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, durationMs = 215_000))
        show()
        compose.onNode(openPlayer).performClick()
        compose.onNodeWithText("Queue").performClick()
        compose.onRoot().performTouchInput { swipe(Offset(centerX, 1_000f), Offset(centerX, height + 3_000f), 2_000) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Close player").assertDoesNotExist()
        compose.onNode(openPlayer).performClick()
        compose.onNodeWithContentDescription("Close player").assertExists()
    }

    @Test
    fun failedSearchOffersMatchingDownloads() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking {
            dao.upsertTracks(tracks)
            dao.setDownload(Download(tracks[1].id, DownloadState.DONE, 1))
            dao.setDownload(Download(tracks[2].id, DownloadState.DONE, 1))
            dao.setDownload(Download(tracks[3].id, DownloadState.QUEUED, 1))
        }
        model.searchMusic = { error("offline") }
        show()
        awaitRoom { model.downloadedTracks.value.size == 2 }
        openSearch()
        compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasSetTextAction() and isFocused()).onLast().run {
            performTextInput("harbor")
            performImeAction()
        }
        awaitRoom { model.search.results.value is Loadable.Failed && model.search.downloadMatches.value.isNotEmpty() }
        assertEquals(listOf(tracks[1]), model.search.downloadMatches.value)
        capture("search_failed")
        runBlocking { dao.removeDownload(tracks[1].id) }
        awaitRoom { model.search.downloadMatches.value.isEmpty() }
        compose.onNodeWithText("Downloads that match").assertDoesNotExist()
    }

    @Test
    fun backClearsTheFilterThenTheResults() {
        show()
        search()
        compose.onNode(chip("Songs")).performClick()
        compose.onNodeWithText("Play all").assertExists()
        Espresso.pressBack()
        compose.waitForIdle()
        compose.onNodeWithText("Play all").assertDoesNotExist()
        assertTrue(model.search.results.value is Loadable.Ready)
        Espresso.pressBack()
        compose.waitForIdle()
        assertTrue(model.search.results.value is Loadable.Idle)
        compose.onNodeWithText("Moods and genres").assertExists()
        capture("search_browse")
    }

    @Test
    fun predictiveBackShrinksThePageIntoACard() {
        show()
        search()
        openAlbum()
        compose.mainClock.autoAdvance = false
        val cancelled = backGesture(0.4f)
        capture("predictive_back")
        compose.runOnUiThread { cancelled.backCancelled() }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithContentDescription("Download all").assertExists()
        val completed = backGesture(0.4f)
        compose.runOnUiThread { completed.backCompleted() }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithContentDescription("Download all").assertExists()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithContentDescription("Download all").assertDoesNotExist()
        compose.onNodeWithText("Harbor Nights").assertExists()
    }

    @Test
    fun searchResults() {
        show()
        search()
        capture("search_results")
        assertEquals(1, compose.onAllNodesWithText("Morning Light").fetchSemanticsNodes().size)
        compose.onNodeWithText("Play next").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Morning Light plays next").assertExists()
    }

    @Test
    fun swipeRightAddsASongToTheQueue() {
        show()
        search()
        compose.onAllNodesWithText("Slow Tide")[0].performTouchInput { swipeRight(startX = left + 10f, endX = right) }
        compose.waitForIdle()
        compose.onNodeWithText("Added Slow Tide to the queue").assertExists()
    }

    @Test
    fun albumPage() {
        show()
        search()
        openAlbum()
        capture("album")
    }

    @Test
    fun artistPage() {
        show()
        search()
        compose.onNode(chip("Artists")).performClick()
        compose.onNode(hasText("The Harbor Lights") and hasText("Artist")).performClick()
        compose.waitForIdle()
        compose.waitUntil(5_000) { model.artist.value is Loadable.Ready }
        capture("artist")
        compose.onNodeWithContentDescription("Follow").assertIsOff()
        runBlocking { app.dao.follow(artist.toCollection()) }
        awaitRoom { model.follows.value.isNotEmpty() }
        compose.onNodeWithContentDescription("Follow").assertIsOn()
        capture("artist_following")
    }

    @Test
    fun artistFailureKeepsFollow() {
        model.artistPage = { error("offline") }
        show()
        search()
        compose.onNode(chip("Artists")).performClick()
        compose.onNode(hasText("The Harbor Lights") and hasText("Artist")).performClick()
        compose.waitUntil(5_000) { model.artist.value is Loadable.Failed }
        compose.onNodeWithContentDescription("Follow").assertIsOff()
    }

    @Test
    fun artistLoading() {
        model.artistPage = { awaitCancellation() }
        show()
        search()
        compose.onNode(chip("Artists")).performClick()
        compose.onNode(hasText("The Harbor Lights") and hasText("Artist")).performClick()
        compose.waitUntil(5_000) { model.artist.value == Loadable.Loading }
        assertTrue(compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().isNotEmpty())
        capture("artist_loading")
    }

    @Test
    fun searchLoading() {
        model.searchMusic = { awaitCancellation() }
        show()
        openSearch()
        model.search.submit("harbor")
        compose.waitUntil(5_000) { model.search.results.value == Loadable.Loading }
        compose.onNodeWithContentDescription("See all songs").assertIsNotEnabled()
        capture("search_loading")
    }

    @Test
    fun searchPreviewLoading() {
        model.searchSongs = { awaitCancellation() }
        model.searchAlbums = { awaitCancellation() }
        model.findArtists = { awaitCancellation() }
        show()
        openSearch()
        compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasSetTextAction() and isFocused()).onLast().performTextInput("harbor")
        awaitRoom { model.search.preview.value.library is Loadable.Ready }
        capture("search_preview_loading")
    }

    @Test
    fun searchPreviewLoadsAgainAfterAReset() {
        show()
        openSearch()
        compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasSetTextAction() and isFocused()).onLast().performTextInput("harbor")
        awaitRoom { model.search.preview.value.songs is Loadable.Ready }
        compose.runOnIdle { model.search.suggest("") }
        awaitRoom { model.search.preview.value.run { query == "harbor" && songs is Loadable.Ready } }
    }

    @Test
    fun mixLoading() {
        seedMixes()
        show()
        awaitRoom { (model.suggestions.value as? Loadable.Ready)?.value?.mixes?.size == 2 }
        model.relatedTracks = { awaitCancellation() }
        model.refreshSuggestions()
        compose.onNodeWithText("Mix · Your last song").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(5_000) { model.mix.value == Loadable.Loading }
        capture("mix_loading")
    }

    @Test
    fun importLoading() {
        model.importYouTube = { awaitCancellation() }
        show()
        openTab("Library")
        compose.onNodeWithContentDescription("Import playlist").performClick()
        model.imports.loadLink("https://www.youtube.com/playlist?list=PLplaylist000001")
        compose.waitUntil(5_000) { model.imports.review.value == Loadable.Loading }
        capture("import_loading")
    }

    @Test
    fun lyricsLoading() {
        model.findLyrics = { awaitCancellation() }
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = false, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        compose.onNodeWithText("Morning Light").performClick()
        compose.onNodeWithText("Lyrics").performClick()
        compose.waitUntil(5_000) { model.lyrics.value == Loadable.Loading }
        capture("lyrics_loading", wholeScreen = true)
    }

    @Test
    fun albumLoading() {
        model.collectionTracks = { awaitCancellation() }
        show()
        search()
        compose.onNode(chip("Albums")).performClick()
        compose.onNodeWithText("Harbor Nights").performClick()
        compose.waitUntil(5_000) { model.collection.value == Loadable.Loading }
        capture("album_loading")
    }

    @Test
    fun home() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking {
            dao.recordPlay(tracks[0], 1)
            dao.recordPlay(tracks[1], 2)
            dao.recordPlay(tracks[0], 3)
        }
        show()
        awaitRoom { model.mostPlayed.value.isNotEmpty() && model.suggestions.value is Loadable.Ready }
        capture("home")
    }

    @Test
    fun pullToRefreshLeavesTheTopBarAlone() {
        runBlocking { app.dao.recordPlay(tracks[0], 1) }
        show()
        awaitRoom { model.suggestions.value is Loadable.Ready }
        fun barColor() = compose.onRoot().captureToImage().asAndroidBitmap().let { it.getPixel(it.width - 20, 20) }
        val logoTop = compose.onNodeWithContentDescription("Muzik").getUnclippedBoundsInRoot().top
        val color = barColor()
        compose.onRoot().performTouchInput {
            down(Offset(centerX, 900f))
            repeat(10) { moveBy(Offset(0f, 40f)) }
            repeat(10) { moveBy(Offset(0f, -30f)) }
            repeat(10) { moveBy(Offset(0f, 30f)) }
            up()
        }
        awaitRoom { !model.refreshing.value }
        compose.waitForIdle()
        assertEquals(logoTop, compose.onNodeWithContentDescription("Muzik").getUnclippedBoundsInRoot().top)
        assertEquals(color, barColor())
    }

    @Test
    fun homeMixes() {
        seedMixes()
        show()
        awaitRoom { (model.suggestions.value as? Loadable.Ready)?.value?.mixes?.size == 2 }
        capture("home_mixes")
        compose.onNodeWithText("Mix · Your last song").performSemanticsAction(SemanticsActions.OnClick)
        awaitRoom { model.mix.value is Loadable.Ready }
        capture("mix")
    }

    @Test
    fun scrollDownDocksTheBarBesideTheMiniPlayer() {
        seedMixes()
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        awaitRoom { (model.suggestions.value as? Loadable.Ready)?.value?.mixes?.size == 2 }
        compose.onRoot().performTouchInput { swipe(Offset(centerX, 1_500f), Offset(centerX, 1_000f), 300) }
        compose.waitForIdle()
        val tab = compose.onNodeWithContentDescription("Home. Show all tabs").getUnclippedBoundsInRoot()
        val mini = compose.onNode(openPlayer).getUnclippedBoundsInRoot()
        val toolbarPadding = 8.dp
        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        assertEquals(8f, (mini.left - tab.right - toolbarPadding).value, 0.5f)
        assertEquals(DOCKED_MINI_WIDTH.value, (mini.right - mini.left).value, 0.5f)
        assertEquals((tab.left - toolbarPadding).value, (screen.right - mini.right).value, 1f)
        capture("docked_bar")
    }

    @Test
    fun miniPlayerSwipeFadesAtItsEdges() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        compose.onNode(openPlayer).performTouchInput {
            down(Offset(width * 0.5f, centerY))
            moveBy(Offset(-viewConfiguration.touchSlop - 1f, 0f))
            moveBy(Offset(-width * 0.2f, 0f))
        }
        capture("mini_swipe")
        compose.onNode(openPlayer).performTouchInput { up() }
    }

    @Test
    fun suggestionMenuAndUndo() {
        seedMixes()
        show()
        awaitRoom { model.suggestions.value.picked()?.firstOrNull() == mixSongs[0] }
        compose.onNodeWithContentDescription("More for Cold Water").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Why you see this").fetchSemanticsNodes().isNotEmpty() }
        capture("suggestion_menu", wholeScreen = true)
        compose.onNodeWithText("Not interested").performClick()
        awaitRoom { model.suggestions.value.picked()?.contains(mixSongs[0]) == false }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Undo").fetchSemanticsNodes().isNotEmpty() }
        capture("suggestion_hidden")
        compose.onNodeWithText("Undo").performClick()
        awaitRoom { model.suggestions.value.picked()?.firstOrNull() == mixSongs[0] && model.hidden.value.isEmpty() }
    }

    @Test
    fun suggestionSettings() {
        runBlocking { app.dao.hide(mixSongs[1].toHidden(HiddenKind.TRACK, 2)) }
        runBlocking { app.dao.hide(mixSongs[0].toHidden(HiddenKind.ARTIST, 1)) }
        show()
        openTab("Library")
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Suggestions").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Mix in new artists").performClick()
        awaitRoom { !model.newArtists.value && model.hidden.value.size == 2 }
        capture("suggestion_settings")
        runBlocking {
            app.dao.recordShows(
                listOf(
                    Show(mixSongs[2].id, 1, MixReason.LIKED.name, Fusion.RANK_SUM),
                    Show(mixSongs[2].id, 1, NEW_ARTIST_REASON, Fusion.RANK_SUM),
                    Show(mixSongs[3].id, 1, MixReason.LIKED.name, Fusion.RANK_SUM),
                ),
                0,
            )
            app.dao.recordPlay(mixSongs[2], source = PlaySource.SUGGESTION)
        }
        compose.onNodeWithText("Suggestion stats").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Ranking method (experimental)").fetchSemanticsNodes().isNotEmpty() }
        awaitRoom { model.stats.value?.reasons?.size == 2 }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("You liked it: 1 of 2 songs played (50%), shown 2 times").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Suggested for you: 1 play, 0 skipped").assertExists()
        capture("suggestion_stats", wholeScreen = true)
    }

    @Test
    fun homeLoading() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking { tracks.take(2).forEachIndexed { index, track -> dao.recordPlay(track, index.toLong()) } }
        model.relatedTracks = { awaitCancellation() }
        show()
        awaitRoom { model.recentlyPlayed.value.size == 2 && model.suggestions.value == Loadable.Loading }
        assertTrue(compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().isNotEmpty())
        capture("home_loading")
    }

    @Test
    fun homeShowsTheNewSongAndKeepsSuggestions() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking { tracks.take(2).forEachIndexed { index, track -> dao.recordPlay(track, index.toLong()) } }
        show()
        awaitRoom { model.recentlyPlayed.value.size == 2 && model.suggestions.value.picked() == tracks.drop(2) }
        runBlocking { dao.recordPlay(tracks[2], 10) }
        awaitRoom { model.recentlyPlayed.value.firstOrNull() == tracks[2] }
        assertEquals(tracks.drop(2), model.suggestions.value.picked())
        compose.waitForIdle()
        capture("home_new_song")
    }

    @Test
    fun updateSheet() {
        val update = AppUpdate(
            "2.8.1",
            "- Bug fixes and small improvements.\n\nRequires Android 8.0 or later. Install `muzik-2.8.1.apk` over the previous version.",
            "https://github.com/kacigaya/muzik/releases/download/v2.8.1/muzik-2.8.1.apk",
            "https://github.com/kacigaya/muzik/releases/download/v2.8.1/SHA256SUMS.txt",
        )
        var state by mutableStateOf<UpdateState>(UpdateState.Available(update))
        var visible by mutableStateOf(true)
        show { UpdateOffer(state, visible, onUpdate = {}, onCancel = { state = UpdateState.Available(update) }, onHide = { visible = false }) }
        capture("update", wholeScreen = true)
        state = UpdateState.Downloading(update, 0.42f)
        capture("update_downloading", wholeScreen = true)
        compose.onNodeWithText("Cancel download").performClick()
        compose.onNodeWithText("Later").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Muzik 2.8.1 is ready").assertDoesNotExist()
    }

    @Test
    fun updateRowFollowsTheUpdate() {
        val update = AppUpdate("2.5.1", "", "", "")
        var state by mutableStateOf<UpdateState>(UpdateState.None)
        var shown = 0
        compose.setContent { MuzikTheme(ThemeMode.Light, dynamicColor = false) { UpdateRow(state, LastCheck.Failed, onCheck = {}, onShow = { shown++ }, index = 0, count = 1) } }
        compose.onNodeWithText("Could not check for updates.").assertExists()
        state = UpdateState.Available(update)
        compose.onNodeWithText("Version 2.5.1 is available").assertExists()
        compose.onNodeWithText("Update").performClick()
        state = UpdateState.Downloading(update, 0.42f)
        compose.onNodeWithText("Downloading… 42%").assertExists()
        state = UpdateState.Downloading(update, null)
        compose.onNodeWithText("Downloading…").assertExists()
        state = UpdateState.Downloading(update, null, verifying = true)
        compose.onNodeWithText("Checking the download…").assertExists()
        state = UpdateState.Ready(update, File("muzik-2.5.1.apk"))
        compose.onNodeWithText("Version 2.5.1 is ready to install").assertExists()
        compose.onNodeWithText("Install").performClick()
        assertEquals(2, shown)
    }

    @Test
    fun aboutReportsTheUpdateCheck() {
        var state by mutableStateOf<UpdateState>(UpdateState.None)
        var check by mutableStateOf<LastCheck>(LastCheck.Done(0))
        var checks = 0
        var shown = 0
        compose.setContent { MuzikTheme(ThemeMode.Light, dynamicColor = false) { AboutPage(state, check, { checks++ }, { shown++ }, {}, {}, {}) } }
        val version = "Version ${BuildConfig.VERSION_NAME}"
        fun checkForUpdates() {
            compose.onNodeWithContentDescription("More version options").performClick()
            compose.onNodeWithText("Check for updates").performClick()
        }
        compose.onNodeWithText(version).assertExists()
        checkForUpdates()
        compose.onNodeWithText("$version · Up to date").assertExists()
        check = LastCheck.Checking
        compose.onNodeWithText("$version · Checking for updates").assertExists()
        check = LastCheck.Failed
        compose.onNodeWithText("$version · Could not check for updates.").assertExists()
        state = UpdateState.Ready(AppUpdate("2.5.1", "", "", ""), File("muzik-2.5.1.apk"))
        checkForUpdates()
        assertEquals(1 to 1, checks to shown)
    }

    @Test
    fun homeEmpty() {
        show()
        capture("home_empty")
    }

    @Test
    fun library() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking {
            tracks.take(3).forEach { dao.like(it) }
            val id = dao.createPlaylist(Playlist(name = "Road trip"))
            dao.addToPlaylist(id, tracks)
            dao.setDownload(Download(tracks[0].id, DownloadState.DONE, 0))
            dao.follow(album)
            dao.follow(artist.toCollection())
        }
        app.getSharedPreferences(FOLLOW_STATUS, Context.MODE_PRIVATE).edit()
            .putLong("checked-${album.id}", System.currentTimeMillis() - 2 * 3_600_000).putInt("added-${album.id}", 1).commit()
        show()
        openTab("Library")
        awaitRoom { model.follows.value.size == 2 && model.playlists.value.isNotEmpty() && model.downloadedTracks.value.isNotEmpty() }
        capture("library")
    }

    @Test
    fun likedSongs() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking { dao.upsertTracks(tracks.take(3)); tracks.take(3).forEachIndexed { index, track -> dao.insertLike(Like(track.id, index.toLong())) } }
        show()
        openTab("Library")
        awaitRoom { model.likes.value.size == 3 }
        compose.onNodeWithText("Liked songs").performClick()
        capture("liked")
        compose.onNodeWithText("Title").performClick()
        compose.waitForIdle()
        val top = { title: String -> compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot.top }
        assertTrue(top("Morning Light") < top("Paper Boats") && top("Paper Boats") < top("Slow Tide"))
    }

    @Test
    fun localPlaylist() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking { dao.addToPlaylist(dao.createPlaylist(Playlist(name = "Road trip")), tracks) }
        show()
        openTab("Library")
        awaitRoom { compose.onAllNodes(hasText("4 songs · 14 min")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Road trip").performClick()
        awaitRoom { compose.onAllNodes(hasText("Lanterns")).fetchSemanticsNodes().isNotEmpty() }
        capture("playlist")
        compose.onNodeWithContentDescription("More for Road trip").performClick()
        capture("playlist_menu", wholeScreen = true)
    }

    @Test
    fun editsAPlaylist() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        val id = runBlocking { dao.createPlaylist(Playlist(name = "Road trip")).also { dao.addToPlaylist(it, tracks) } }
        show()
        openTab("Library")
        awaitRoom { model.playlists.value.isNotEmpty() }
        compose.onNodeWithText("Road trip").performClick()
        awaitRoom { compose.onAllNodes(hasText("4 songs", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("More for Road trip").performClick()
        compose.onNodeWithText("Edit playlist").performClick()
        compose.waitForIdle()
        capture("playlist_edit")
        compose.onNodeWithContentDescription("Rename playlist").assertExists()
        compose.onNodeWithContentDescription("Remove Slow Tide").performClick()
        val first = compose.onAllNodes(hasCustomAction("Move down"))[0].fetchSemanticsNode()
        compose.runOnUiThread { first.config[SemanticsActions.CustomActions].first { it.label == "Move down" }.action() }
        compose.onNodeWithText("Done").performClick()
        awaitRoom { runBlocking { dao.playlistTracks(id).first() }.map { it.title } == listOf("Paper Boats", "Morning Light", "Lanterns") }
    }

    @Test
    fun editPlaylistAsksBeforeItDropsChanges() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking { dao.addToPlaylist(dao.createPlaylist(Playlist(name = "Road trip")), tracks) }
        show()
        openTab("Library")
        awaitRoom { model.playlists.value.isNotEmpty() }
        compose.onNodeWithText("Road trip").performClick()
        awaitRoom { compose.onAllNodes(hasText("4 songs", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("More for Road trip").performClick()
        compose.onNodeWithText("Edit playlist").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Remove Slow Tide").performClick()
        Espresso.pressBack()
        compose.waitForIdle()
        compose.onNodeWithText("Discard changes?").assertExists()
        compose.onNodeWithText("Keep editing").performClick()
        compose.onNodeWithText("Done").assertExists()
        compose.onNodeWithContentDescription("Cancel").performClick()
        compose.onNodeWithText("Discard").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Done").assertDoesNotExist()
        compose.onAllNodes(hasText("4 songs", substring = true)).onLast().assertExists()
    }

    @Test
    fun libraryEmpty() {
        show()
        openTab("Library")
        compose.onNodeWithText("No playlists yet").assertExists()
        capture("library_empty")
    }

    @Test
    fun settings() {
        show()
        openTab("Library")
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Save backup").assertExists()
        compose.onNodeWithContentDescription("Check for updates").assertExists()
        capture("settings")
    }

    private fun openAbout() {
        show()
        openTab("Library")
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.waitForIdle()
        compose.onNode(hasText("About") and hasClickAction()).performClick()
        compose.waitForIdle()
    }

    @Test
    fun about() {
        openAbout()
        compose.onNodeWithText("Gaya KACI").assertExists()
        compose.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertExists()
        capture("about")
        compose.onNodeWithContentDescription("More version options").performClick()
        compose.onNodeWithText("Check for updates").assertExists()
        capture("about_menu", wholeScreen = true)
    }

    @Test
    fun licenses() {
        openAbout()
        compose.onNodeWithText("Open-source licenses").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Apache License 2.0", substring = true).assertExists()
        capture("licenses")
        compose.onNodeWithText("Accompanist Drawable Painter").performClick()
        capture("licenses_details")
        compose.onNodeWithText("Read license").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Apache License 2.0").assertExists()
        compose.onNodeWithText("TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION").assertExists()
    }

    @Test
    fun licensesSearch() {
        openAbout()
        compose.onNodeWithText("Open-source licenses").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Search components").run {
            performTextInput("rhino")
            performImeAction()
        }
        compose.waitForIdle()
        compose.onNodeWithText("3 of 53 components").assertExists()
        capture("licenses_search")
        compose.onNodeWithContentDescription("Search components").performTextReplacement("zzz")
        compose.onNodeWithText("No component found").assertExists()
        compose.onNode(hasText("Clear search") and hasClickAction()).performClick()
        compose.onNodeWithText("53 open-source components").assertExists()
    }

    @Test
    fun importPlaylist() {
        model.importYouTube = {
            ImportReview(
                "Summer evenings",
                listOf(
                    ImportMatch(SongQuery("Morning Light", "The Harbor Lights"), tracks[0]),
                    ImportMatch(SongQuery("After Dark", "Mira Vale"), null),
                ),
            )
        }
        model.searchSongs = { tracks.drop(2) }
        show()
        openTab("Library")
        compose.onNodeWithContentDescription("Import playlist").performClick()
        capture("import_playlist")
        model.imports.loadLink("https://www.youtube.com/playlist?list=PLplaylist000001")
        compose.waitUntil(5_000) { model.imports.review.value is Loadable.Ready }
        capture("import_review")
        compose.onNodeWithContentDescription("Find After Dark").performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasText("Lanterns")).fetchSemanticsNodes().isNotEmpty() }
        capture("import_find", wholeScreen = true)
        compose.onNodeWithText("Lanterns").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Save 2 songs").assertExists()
    }

    @Test
    fun downloadedSongMenu() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking {
            dao.upsertTracks(tracks.take(1))
            dao.setDownload(Download(tracks[0].id, DownloadState.DONE, 0))
        }
        show()
        openTab("Library")
        awaitRoom {
            model.downloadedTracks.value.isNotEmpty() && model.downloads.value[tracks[0].id] == DownloadState.DONE
        }
        compose.onNodeWithText("Downloads").performClick()
        compose.onNodeWithContentDescription("More for Morning Light").performClick()
        capture("download_menu", wholeScreen = true)
    }

    @Test
    fun removeAllDownloadsAsksFirst() {
        val dao = ApplicationProvider.getApplicationContext<MuzikApp>().dao
        runBlocking {
            dao.upsertTracks(tracks.take(2))
            tracks.take(2).forEach { dao.setDownload(Download(it.id, DownloadState.DONE, 0)) }
        }
        show()
        openTab("Library")
        awaitRoom { model.downloadedTracks.value.size == 2 }
        compose.onNodeWithText("Downloads").performClick()
        compose.onNodeWithContentDescription("More for downloads").performClick()
        compose.onNodeWithText("Remove all downloads").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        assertTrue(model.downloadedTracks.value.size == 2)
        compose.onNodeWithContentDescription("More for downloads").performClick()
        compose.onNodeWithText("Remove all downloads").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Remove all downloads?").assertExists()
        compose.onNodeWithText("Remove").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Remove all downloads?").assertDoesNotExist()
        awaitRoom { model.downloadedTracks.value.isEmpty() }
    }

    @Test
    fun nowPlaying() {
        ApplicationProvider.getApplicationContext<MuzikApp>().sleep.value = Sleep.EndOfTrack
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true, shuffled = true))
        show()
        compose.onNodeWithText("Morning Light").performClick()
        capture("now_playing", wholeScreen = true)
    }

    @Test
    fun sleepTimerMenu() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        compose.onNodeWithText("Morning Light").performClick()
        compose.onNodeWithContentDescription("More for Morning Light").performClick()
        capture("player_menu", wholeScreen = true)
        compose.onNodeWithText("Sleep timer").performClick()
        compose.waitForIdle()
        capture("sleep_menu", wholeScreen = true)
    }

    @Test
    fun nowPlayingLoading() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = false, buffering = true, durationMs = 215_000, hasNext = true))
        show()
        compose.onNodeWithText("Morning Light").performClick()
        compose.onNodeWithContentDescription("Close player").assertExists()
        capture("now_playing_loading", wholeScreen = true)
    }

    @Test
    fun lyrics() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        compose.onNodeWithText("Morning Light").performClick()
        compose.onNodeWithText("Lyrics").performClick()
        compose.waitForIdle()
        compose.waitUntil(5_000) { model.lyrics.value is Loadable.Ready }
        compose.onNodeWithContentDescription("Lyric timing").performClick()
        repeat(3) { compose.onNodeWithContentDescription("Show lines earlier").performClick() }
        capture("lyrics", wholeScreen = true)
    }

    @Test
    fun downloadManager() {
        runBlocking {
            app.dao.upsertTracks(tracks)
            app.dao.setDownload(Download(tracks[0].id, DownloadState.QUEUED, 1))
            app.dao.setDownload(Download(tracks[1].id, DownloadState.QUEUED, 2))
            app.dao.setDownload(Download(tracks[2].id, DownloadState.FAILED, 3))
        }
        show()
        openTab("Library")
        awaitRoom { model.downloadInfo.value.batch?.active?.size == 2 }
        compose.onNodeWithText("Downloads").performClick()
        awaitRoom { model.downloadQueue.value.size == 3 }
        compose.onNodeWithText("Retry all").assertExists()
        capture("download_manager")
        app.setOnline(false)
        awaitRoom { !model.downloadInfo.value.online }
        assertTrue(model.downloadInfo.value.label == "Waiting for a connection · 0 of 2 done")
    }

    @Test
    fun offlineLibrary() {
        app.setOnline(false)
        runBlocking {
            app.dao.follow(playlist)
            app.dao.saveFollowTracks(playlist.id, tracks)
            tracks.take(2).forEach { app.dao.setDownload(Download(it.id, DownloadState.DONE, 0)) }
        }
        show()
        awaitRoom { model.offlineCollections.value.isNotEmpty() && model.downloadedTracks.value.size == 2 }
        compose.onNodeWithText("2 of 4 downloaded").assertExists()
        capture("offline_home")
        compose.onNodeWithText(playlist.title).performClick()
        awaitRoom { model.collection.value is Loadable.Ready }
        capture("offline_playlist")
    }

    @Test
    fun blockedPlayback() {
        runBlocking {
            app.dao.upsertTracks(tracks)
            app.dao.setDownload(Download(tracks.last().id, DownloadState.DONE, 0))
        }
        model.showPlayer(PlayerState(queue = tracks, index = 0, failure = PlaybackFailure.BLOCKED))
        show()
        awaitRoom { model.downloadedTracks.value.isNotEmpty() }
        compose.onNodeWithText("Morning Light").performClick()
        compose.onNodeWithContentDescription("Play downloads", substring = true).assertExists()
        compose.onNodeWithText("Retry").assertDoesNotExist()
        capture("blocked", wholeScreen = true)
    }

    @Test
    fun queue() {
        model.playback.suggestions.value = mixSongs.take(2)
        model.showPlayer(PlayerState(queue = tracks, index = 1, playing = true, positionMs = 62_000, durationMs = 187_000, hasNext = true))
        show()
        compose.onNodeWithText("Slow Tide").performClick()
        compose.onNodeWithText("Queue").performClick()
        capture("queue", wholeScreen = true)
        compose.onNodeWithText("Cold Water").assertExists()
        compose.onNodeWithContentDescription("Autoplay").performClick()
        compose.onNodeWithText("Cold Water").assertDoesNotExist()
        assertTrue(!app.getSharedPreferences("playback", Context.MODE_PRIVATE).getBoolean("autoplay", true))
        compose.onNodeWithText("Morning Light").assertDoesNotExist()
        compose.onNodeWithText("History · 1 song").performClick()
        compose.onNodeWithText("Morning Light").assertExists()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun widget() {
        val artwork = BitmapFactory.decodeFile(File(URI(coverUrl("dawn"))).path)
        val playing = ControlState(tracks[0], playing = true, previous = true, next = true)
        val cases = listOf(
            Triple(playing, artwork, 360),
            Triple(playing.copy(playing = false), null, 200),
            Triple(ControlState(), null, 200),
        )
        compose.setContent {
            Column(Modifier.background(Color.Gray).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                for (night in listOf(Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES)) {
                    for ((state, art, width) in cases) {
                        AndroidView(
                            factory = { context ->
                                val themed = context.createConfigurationContext(Configuration().apply { uiMode = night })
                                widgetViews(themed, state, art, wide = width >= 300).apply(themed, FrameLayout(themed))
                            },
                            modifier = Modifier.size(width.dp, 72.dp),
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val options = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(outputDirectoryPath = "build/outputs/roborazzi", changeThreshold = 0.0001f))
        compose.onRoot().captureRoboImage("src/test/screenshots/widget.png", roborazziOptions = options)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w1280dp-h800dp-xhdpi")
class LargeScreenshotTest : ScreenshotCase() {
    @Test
    fun albumListDetail() {
        show()
        search()
        openAlbum()
        capture("album_large")
    }

    @Test
    fun mixListDetail() {
        seedMixes()
        show()
        awaitRoom { (model.suggestions.value as? Loadable.Ready)?.value?.mixes?.size == 2 }
        compose.onNodeWithText("Mix · Your last song").performSemanticsAction(SemanticsActions.OnClick)
        awaitRoom { model.mix.value is Loadable.Ready }
        capture("mix_large")
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi", fontScale = 2f)
class LargeTextScreenshotTest : ScreenshotCase() {
    @Test
    fun searchBrowse() {
        show()
        openSearch()
        capture("large_text_search_browse")
    }

    @Test
    fun albumWithMiniPlayer() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        search()
        capture("large_text_search_results")
        openAlbum()
        capture("large_text_album")
    }

    @Test
    fun homeMixes() {
        seedMixes()
        show()
        awaitRoom { (model.suggestions.value as? Loadable.Ready)?.value?.mixes?.size == 2 }
        capture("large_text_home_mixes")
    }

    @Test
    fun nowPlaying() {
        model.showPlayer(PlayerState(queue = tracks, index = 0, playing = true, positionMs = 62_000, durationMs = 215_000, hasNext = true))
        show()
        compose.onNodeWithText("Morning Light").performClick()
        capture("large_text_now_playing", wholeScreen = true)
    }
}
