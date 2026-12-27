@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.muzik.R
import app.muzik.data.discovery.recentSearchText
import app.muzik.data.model.Artist
import app.muzik.data.model.MusicCollection
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.layout.LocalMiniPlayerInset
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.tracks.TrackActions

internal enum class SearchFilter(val label: String) { All("All"), Songs("Songs"), Albums("Albums"), Artists("Artists"), Playlists("Playlists") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchScreen(
    model: MuzikViewModel,
    actions: TrackActions,
    text: TextFieldState,
    query: String,
    taps: Int,
    isCurrent: Boolean,
    open: (MusicCollection) -> Unit,
    openArtist: (Artist) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val fieldFocus = remember { FocusRequester() }
    var fieldFocused by remember { mutableStateOf(false) }
    var previewFocused by remember { mutableStateOf(false) }
    val focused = fieldFocused || previewFocused
    val search by model.search.results.collectAsStateWithLifecycle()
    val recent by model.search.recent.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(SearchFilter.All) }
    val idle = search is Loadable.Idle
    val typed = if (focused) text.text.toString() else ""
    val previewQuery = typed.recentSearchText()
    val editing = previewQuery.isNotEmpty()
    val covered = if (editing) {
        Modifier.clearAndSetSemantics {}.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()
    } else {
        Modifier
    }
    DisposableEffect(model) {
        onDispose { model.search.suggest("") }
    }
    LaunchedEffect(text) {
        snapshotFlow { if (fieldFocused || previewFocused) text.text.toString().recentSearchText() else "" }.collect(model.search::suggest)
    }
    var handledTaps by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(taps) {
        if (taps != handledTaps) {
            handledTaps = taps
            fieldFocus.requestFocus()
            keyboard?.show()
        }
    }
    val submit: (String) -> Unit = { typed ->
        val clean = typed.trim()
        if (clean.isNotEmpty()) {
            text.setTextAndPlaceCursorAtEnd(clean)
            keyboard?.hide()
            focusManager.clearFocus()
            filter = SearchFilter.All
            model.search.submit(clean)
        }
    }
    val back = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        back,
        isBackEnabled = focused || (isCurrent && !idle),
        onBackCompleted = {
            when {
                focused -> focusManager.clearFocus()
                filter != SearchFilter.All -> filter = SearchFilter.All
                else -> {
                    text.clearText()
                    model.search.clear()
                }
            }
        },
    )
    val backProgress = if (focused) 0f else (back.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent?.progress ?: 0f
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).imePadding()) {
        AnimatedVisibility(idle && !editing) {
            Text(
                "Search",
                style = MaterialTheme.typography.displaySmallEmphasized,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
            )
        }
        Surface(
            modifier = Modifier.align(Alignment.CenterHorizontally)
                .onFocusChanged { fieldFocused = it.hasFocus }.focusGroup()
                .then(if (editing) Modifier.widthIn(max = SearchPreviewWidth) else Modifier)
                .fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            shape = SearchBarDefaults.inputFieldShape,
            color = SearchBarDefaults.colors().containerColor,
        ) {
            SearchBarDefaults.InputField(
                text,
                submit,
                focused,
                { expand: Boolean -> if (!expand) focusManager.clearFocus() },
                modifier = Modifier.focusRequester(fieldFocus),
                placeholder = { Text("Songs, artists, albums") },
                leadingIcon = {
                    if (focused) {
                        WithTooltip("Close search", below = true) { IconButton({ focusManager.clearFocus() }) { Icon(painterResource(R.drawable.ic_arrow_back), "Close search") } }
                    } else {
                        Icon(painterResource(R.drawable.ic_search), null)
                    }
                },
                trailingIcon = {
                    if (text.text.isNotEmpty()) WithTooltip("Clear search", below = true) { IconButton({ text.clearText() }) { Icon(painterResource(R.drawable.ic_close), "Clear search") } }
                },
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)) {
            if (idle || (backProgress > 0f && filter == SearchFilter.All)) {
                Box(covered.fillMaxSize().background(MaterialTheme.colorScheme.surface)) { SearchBrowse(model, recent, submit) }
            }
            if (backProgress > 0f) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f * (1f - backProgress))))
            }
            if (!idle) {
                SearchResultList(
                    model,
                    search,
                    query,
                    filter,
                    onFilter = { filter = it },
                    actions = actions,
                    open = open,
                    openArtist = openArtist,
                    modifier = covered
                        .graphicsLayer {
                            val scale = 1f - 0.1f * backProgress
                            scaleX = scale
                            scaleY = scale
                            shape = RoundedCornerShape(32.dp * backProgress)
                            clip = backProgress > 0f
                        }
                        .background(MaterialTheme.colorScheme.surface),
                )
            }
            if (editing) {
                val bottomInset = if (WindowInsets.ime.getBottom(LocalDensity.current) > 0) 0.dp else LocalMiniPlayerInset.current
                val closePreview = {
                    keyboard?.hide()
                    focusManager.clearFocus()
                    model.search.suggest("")
                }
                key(previewQuery) {
                    SearchPreview(
                        model, previewQuery, typed.trim(), recent, bottomInset, submit,
                        open = { album ->
                            closePreview()
                            open(album)
                        },
                        openArtist = { artist ->
                            closePreview()
                            openArtist(artist)
                        },
                        edit = {
                            text.setTextAndPlaceCursorAtEnd(it)
                            fieldFocus.requestFocus()
                            keyboard?.show()
                        },
                        hideKeyboard = { keyboard?.hide() },
                        modifier = Modifier.onFocusChanged { previewFocused = it.hasFocus }.focusGroup(),
                    )
                }
            }
        }
    }
}
