package app.muzik.ui.fixtures

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.test.core.app.ApplicationProvider
import app.kit.theme.ThemeMode
import app.muzik.MuzikApp
import app.muzik.data.model.Artist
import app.muzik.data.model.CollectionKind
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.Track
import app.muzik.data.remote.Lyrics
import app.muzik.data.remote.youtube.ArtistPage
import app.muzik.data.remote.youtube.SearchResults
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.navigation.MuzikRoot
import app.muzik.ui.theme.MuzikTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

internal val tracks = listOf(
    Track("aaaaaaaaaa1", "Morning Light", "The Harbor Lights", "Harbor Nights", coverUrl("dawn"), 215),
    Track("aaaaaaaaaa2", "Slow Tide", "The Harbor Lights", "Harbor Nights", coverUrl("tide"), 187),
    Track("aaaaaaaaaa3", "Paper Boats", "Mira Vale", null, coverUrl("paper"), 242),
    Track("aaaaaaaaaa4", "Lanterns", "Mira Vale", null, coverUrl("lantern"), 199),
)

internal val mixSongs = listOf(
    Track("bbbbbbbbbb1", "Cold Water", "Ada Quinn", null, coverUrl("tide"), 201),
    Track("bbbbbbbbbb2", "Signal Fires", "Northbound", null, coverUrl("lantern"), 224),
    Track("bbbbbbbbbb3", "Glasshouse", "Juniper Row", null, coverUrl("paper"), 189),
    Track("bbbbbbbbbb4", "Undertow", "The Harbor Lights", null, coverUrl("tide"), 247),
)

internal val album = MusicCollection("OLAK5uy_album0001", CollectionKind.ALBUM, "Harbor Nights", "The Harbor Lights · 2 songs", coverUrl("dawn"))
internal val playlist = MusicCollection("PLplaylist000001", CollectionKind.PLAYLIST, "Quiet Evenings", "Muzik · 4 tracks", coverUrl("lantern"))
internal val artist = Artist("UCharborlights00000000ab", "The Harbor Lights", coverUrl("portrait"))
private val results = SearchResults(tracks, listOf(album), listOf(playlist), listOf(artist))
private val sampleLyrics = Lyrics("[00:00.00]First light on the water\n[00:30.00]Boats leave the harbor\n[01:00.00]We sing the slow tide home\n[01:30.00]Lanterns on the shore\n[02:00.00]Огни гавани\n")

internal fun chip(label: String) = hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

internal val openPlayer = SemanticsMatcher("opens the player") { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Open player" }

@OptIn(ExperimentalMaterial3Api::class)
abstract class ScreenshotCase {
    @get:Rule val compose = createComposeRule()
    protected val app: MuzikApp get() = ApplicationProvider.getApplicationContext()
    protected val dao get() = app.dao
    protected lateinit var model: MuzikViewModel
    protected var dark by mutableStateOf(false)
    private lateinit var navigation: NavigationEventDispatcher
    private val homeShown = CompletableDeferred<Unit>()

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
            nextDraw = {
                homeShown.await()
                null
            }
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
        compose.waitForIdle()
        homeShown.complete(Unit)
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

    protected fun search(query: String = "harbor", done: () -> Boolean = { model.search.results.value is Loadable.Ready }) {
        openSearch()
        compose.waitUntil(5_000) { compose.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasSetTextAction() and isFocused()).onLast().run {
            performTextInput(query)
            performImeAction()
        }
        compose.waitUntil(5_000) { done() }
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
