package app.muzik.ui.mockups

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.kit.theme.KitTheme
import app.kit.theme.ThemeMode
import app.muzik.MuzikBrand
import app.muzik.R
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.fixtures.MockupCase
import app.muzik.ui.fixtures.coverUrl
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private enum class PreviewPhase { Loading, LibraryMatch, Ready, Unavailable, Empty }

private const val QUERY = "dairy"
private const val FIRST_TERM = "dairy room"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchPreview(phase: PreviewPhase) {
    val hasLibraryMatch = phase == PreviewPhase.LibraryMatch || phase == PreviewPhase.Unavailable
    val hasMusic = phase == PreviewPhase.Ready || hasLibraryMatch
    val pending = phase == PreviewPhase.Loading || phase == PreviewPhase.LibraryMatch
    val text = rememberTextFieldState(QUERY)
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            color = SearchBarDefaults.colors().containerColor,
            shape = SearchBarDefaults.inputFieldShape,
        ) {
            SearchBarDefaults.InputField(
                text, {}, true, {},
                leadingIcon = { IconButton({}) { Icon(painterResource(R.drawable.ic_arrow_back), "Close search") } },
                trailingIcon = { IconButton({}) { Icon(painterResource(R.drawable.ic_close), "Clear search") } },
            )
        }
        LazyColumn(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        ) {
            item("music-heading") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Songs and albums",
                        Modifier.weight(1f).semantics {
                            heading()
                            liveRegion = LiveRegionMode.Polite
                            if (pending) stateDescription = "Loading songs and albums"
                        },
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                    TextButton(onClick = {}, modifier = Modifier.heightIn(min = 48.dp)) { Text("See all") }
                }
            }
            if (pending || hasMusic) {
                item("music-preview") {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (hasMusic) {
                                if (hasLibraryMatch) {
                                    MusicPreviewRow("Diary", "Downloaded · M!LK", "tide", "Play")
                                } else {
                                    MusicPreviewRow("Dairy Room Ambience", "Song · Digiffects Sound Effects Library", "dawn", "Play")
                                }
                            } else {
                                PreviewSkeleton()
                            }
                            if (phase == PreviewPhase.Ready) {
                                MusicPreviewRow("Dairy", "Album · MasamiWorld", "paper", "Open album")
                            } else if (pending) {
                                PreviewSkeleton()
                            }
                        }
                    }
                }
            }
            if (phase == PreviewPhase.Unavailable || phase == PreviewPhase.Empty) {
                item("music-status") {
                    Text(
                        if (phase == PreviewPhase.Unavailable) "Online matches unavailable" else "No songs or albums found",
                        modifier = Modifier.padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            item("term-heading") {
                Text(
                    "Suggestions", Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
            }
            val terms = if (phase == PreviewPhase.Unavailable) {
                listOf("dairy room", "dairy ambient")
            } else {
                listOf("dairy room", "diary of a ceo", "dairy ambient", "dairy milk", "dairy room ambience")
            }
            items(terms.size, key = { terms[it] }) { index ->
                val term = terms[index]
                val recent = index == 0 || phase == PreviewPhase.Unavailable
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = "Search") {},
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(if (recent) R.drawable.ic_history else R.drawable.ic_search), null, Modifier.padding(horizontal = 8.dp))
                    Text(term, Modifier.weight(1f).padding(horizontal = 8.dp), style = MaterialTheme.typography.bodyLarge)
                    IconButton({}) {
                        if (recent) {
                            Icon(painterResource(R.drawable.ic_close), "Remove $term from recent searches")
                        } else {
                            Icon(painterResource(R.drawable.ic_arrow_back), "Edit $term", Modifier.rotate(45f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun MusicPreviewRow(title: String, subtitle: String, cover: String, action: String) {
    val maxLines = if (LocalDensity.current.fontScale > 1.3f) 2 else 1
    PreviewRow(Modifier.clickable(role = Role.Button, onClickLabel = action) {}) {
        Artwork(coverUrl(cover), 40.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = maxLines, overflow = TextOverflow.Ellipsis,
            )
        }
        if (action == "Play") Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.padding(4.dp))
    }
}

@Composable
private fun PreviewSkeleton() {
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    val shape = MaterialTheme.shapes.small
    PreviewRow(Modifier.clearAndSetSemantics {}) {
        Box(Modifier.size(40.dp).background(color, shape))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.width(136.dp).height(12.dp).background(color, shape))
            Box(Modifier.width(96.dp).height(8.dp).background(color, shape))
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w822dp-h560dp-xxhdpi")
class SearchPreviewMockups : MockupCase() {
    override val folder = "search-preview-mockups"

    private fun phone(name: String, phase: PreviewPhase) =
        render(name, 411.dp, 560.dp, horizontal = true) { SearchPreview(phase) }

    @Test fun loading() {
        phone("1_loading", PreviewPhase.Loading)
        compose.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Loading songs and albums"),
        ).assertCountEquals(2)
    }

    @Test fun libraryMatch() = phone("2_library_match", PreviewPhase.LibraryMatch)

    @Test fun ready() {
        phone("3_ready", PreviewPhase.Ready)
        compose.onAllNodesWithText("Dairy").assertCountEquals(2)
        compose.onAllNodesWithText(FIRST_TERM).assertCountEquals(2)
    }

    @Test fun unavailable() = phone("4_unavailable", PreviewPhase.Unavailable)

    @Test fun empty() = phone("5_empty", PreviewPhase.Empty)

    @Test fun termsStayInPlaceWhenMusicArrives() {
        val phase = mutableStateOf(PreviewPhase.Loading)
        compose.setContent { KitTheme(MuzikBrand, ThemeMode.Light, dynamicColor = false) { Surface { SearchPreview(phase.value) } } }
        val term = compose.onNodeWithText(FIRST_TERM)
        val before = term.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { phase.value = PreviewPhase.Ready }
        val after = term.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(before, after)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w640dp-h560dp-xhdpi")
class LargeTextSearchPreviewMockups : MockupCase() {
    override val folder = "search-preview-mockups"

    @Test fun largeText() {
        render("6_large_text", 320.dp, 560.dp, horizontal = true) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                SearchPreview(PreviewPhase.Ready)
            }
        }
        compose.onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(3)
        compose.onNodeWithText(FIRST_TERM).assertIsDisplayed()
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w1024dp-h1200dp-xhdpi")
class WideSearchPreviewMockups : MockupCase() {
    override val folder = "search-preview-mockups"

    @Test fun wide() = render("7_wide", 1024.dp, 600.dp, horizontal = false) { SearchPreview(PreviewPhase.Ready) }
}
