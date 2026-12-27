@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.navigation

import android.content.ActivityNotFoundException
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import app.kit.ui.BackCardPage
import app.kit.ui.BackCardTransform
import app.kit.ui.rememberBackCard
import app.muzik.data.model.HiddenKind
import app.muzik.data.model.Track
import app.muzik.ui.AboutKey
import app.muzik.ui.ArtistKey
import app.muzik.ui.CollectionKey
import app.muzik.ui.DownloadsKey
import app.muzik.ui.HomeKey
import app.muzik.ui.ImportPlaylistKey
import app.muzik.ui.LibraryKey
import app.muzik.ui.LicenseTextKey
import app.muzik.ui.LicensesKey
import app.muzik.ui.LikedKey
import app.muzik.ui.Loadable
import app.muzik.ui.MixKey
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.PlaylistKey
import app.muzik.ui.SearchKey
import app.muzik.ui.SettingsKey
import app.muzik.ui.SuggestionsKey
import app.muzik.ui.collection.ArtistScreen
import app.muzik.ui.collection.CollectionScreen
import app.muzik.ui.components.dialogs.AddToPlaylistDialog
import app.muzik.ui.components.layout.LocalMiniPlayerInset
import app.muzik.ui.components.layout.Message
import app.muzik.ui.components.motion.LocalRecede
import app.muzik.ui.components.motion.RECEDE_CORNER
import app.muzik.ui.components.motion.Recede
import app.muzik.ui.components.motion.RecedePage
import app.muzik.ui.components.motion.rememberMotion
import app.muzik.ui.components.motion.stepBack
import app.muzik.ui.components.tracks.LocalDownloadInfo
import app.muzik.ui.components.tracks.TrackActions
import app.muzik.ui.home.HomeScreen
import app.muzik.ui.home.MixScreen
import app.muzik.ui.library.LibraryScreen
import app.muzik.ui.library.PlaylistScreen
import app.muzik.ui.library.TrackListScreen
import app.muzik.ui.library.imports.PlaylistImportScreen
import app.muzik.ui.player.MINI_PLAYER_HEIGHT
import app.muzik.ui.player.PlayerSheet
import app.muzik.ui.search.SearchScreen
import app.muzik.ui.settings.AboutPage
import app.muzik.ui.settings.LicenseTextPage
import app.muzik.ui.settings.LicensesPage
import app.muzik.ui.settings.SettingsContent
import app.muzik.ui.settings.SuggestionSettings
import app.muzik.ui.settings.UpdateOffer
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt
import kotlin.math.sign

private val TOP_LEVEL = listOf(HomeKey, SearchKey, LibraryKey)
private const val TAB_METADATA = "muzik.tab"

private fun Scene<NavKey>.tab(): Int? = (previousEntries + entries).lastOrNull { TAB_METADATA in it.metadata }?.metadata?.get(TAB_METADATA) as? Int

private fun AnimatedContentTransitionScope<Scene<NavKey>>.tabSide(): Int? {
    val from = initialState.tab() ?: return null
    val to = targetState.tab() ?: return null
    return (to - from).sign.takeIf { it != 0 }
}

private val TrackListSaver = Saver<List<Track>?, String>(
    save = { tracks -> tracks?.let { Json.encodeToString(it) } },
    restore = { Json.decodeFromString<List<Track>>(it) },
)

@Composable
fun MuzikRoot(model: MuzikViewModel) = CompositionLocalProvider(LocalRecede provides remember { Recede() }) { MuzikContent(model) }

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun MuzikContent(model: MuzikViewModel) {
    val backStack = rememberNavBackStack(HomeKey)
    val currentScreen = backStack.lastOrNull()
    val currentTab = backStack.lastOrNull { it in TOP_LEVEL }
    val showTab: (NavKey) -> Unit = { key ->
        backStack.clear()
        backStack.add(HomeKey)
        if (key != HomeKey) backStack.add(key)
    }
    LaunchedEffect(currentScreen) {
        if (currentScreen != ImportPlaylistKey) model.imports.reset()
    }
    val player by model.player.collectAsStateWithLifecycle()
    val playlists by model.playlists.collectAsStateWithLifecycle()
    var nowPlaying by rememberSaveable { mutableStateOf(false) }
    var addToPlaylist by rememberSaveable(stateSaver = TrackListSaver) { mutableStateOf<List<Track>?>(null) }
    val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/mp4"), model::finishExport)
    val exportName by model.exportDocument.collectAsStateWithLifecycle()
    LaunchedEffect(exportName) {
        exportName?.let { name ->
            model.exportPickerOpened()
            try {
                exportFile.launch(name)
            } catch (_: ActivityNotFoundException) {
                model.finishExport(null)
            }
        }
    }
    val exportStatus by model.exportStatus.collectAsStateWithLifecycle()
    val downloadInfo = model.downloadInfo.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(model) {
        model.playback.notices.collect { snackbar.showSnackbar(it) }
    }
    LaunchedEffect(exportStatus) {
        when (val status = exportStatus) {
            Loadable.Idle -> Unit
            Loadable.Loading -> snackbar.showSnackbar("Exporting song…", duration = SnackbarDuration.Indefinite)
            is Loadable.Ready -> {
                snackbar.showSnackbar(status.value)
                model.clearExportStatus()
            }
            is Loadable.Failed -> {
                snackbar.showSnackbar(status.message)
                model.clearExportStatus()
            }
        }
    }
    val online by model.online.collectAsStateWithLifecycle()
    val actions = remember(model, online) {
        TrackActions(
            online = online,
            onRadio = model::startRadio,
            onPlayNext = { track ->
                model.playNext(track)
                scope.launch { snackbar.showSnackbar("${track.title} plays next") }
            },
            onEnqueue = { track ->
                model.enqueue(listOf(track))
                scope.launch { snackbar.showSnackbar("Added ${track.title} to the queue") }
            },
            onLike = { model.toggleLike(it) },
            onAddToPlaylist = { addToPlaylist = listOf(it) },
            onDownload = { model.download(listOf(it)) },
            onRemoveDownload = { model.removeDownload(it) },
            onExport = { model.exportSong(it.id) },
            onNotInterested = { track ->
                val item = model.hide(track, HiddenKind.TRACK)
                scope.launch { if (snackbar.showSnackbar("${track.title} won't be suggested again.", "Undo") == SnackbarResult.ActionPerformed) model.unhide(item) }
            },
            onSuggestLess = { track ->
                val item = model.hide(track, HiddenKind.ARTIST)
                scope.launch { if (snackbar.showSnackbar("You'll see less from ${track.artist}.", "Undo") == SnackbarResult.ActionPerformed) model.unhide(item) }
            },
            artistPlays = model::artistPlaysThisMonth,
        )
    }
    val adaptive = currentWindowAdaptiveInfo()
    val directive = calculatePaneScaffoldDirective(adaptive)
    val suiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(adaptive)
    val floatingBar = suiteType == NavigationSuiteType.NavigationBar ||
        suiteType == NavigationSuiteType.ShortNavigationBarCompact ||
        suiteType == NavigationSuiteType.ShortNavigationBarMedium
    val barSpace = if (floatingBar) {
        FloatingToolbarDefaults.ContainerSize + FloatingToolbarDefaults.ScreenOffset + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }
    val miniSpace = if (player.current != null) MINI_PLAYER_HEIGHT + 16.dp else 0.dp
    val twoPane = directive.maxHorizontalPartitions > 1
    val strategy = rememberListDetailSceneStrategy<NavKey>(directive = directive)
    val openDetail: (NavKey) -> Unit = { key ->
        while (backStack.size > 1 && backStack.last() !in TOP_LEVEL) backStack.removeAt(backStack.lastIndex)
        backStack.add(key)
    }
    val pop: () -> Unit = { backStack.removeAt(backStack.lastIndex) }
    val back: (() -> Unit)? = pop.takeUnless { twoPane }
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val tabMetadata = remember {
        val list = ListDetailSceneStrategy.listPane(detailPlaceholder = {
            PaneCard { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Message("Pick something to see it here.") } }
        })
        TOP_LEVEL.mapIndexed { index, key -> key to list + (TAB_METADATA to index) }.toMap()
    }
    val pageSlide: (Int) -> ContentTransform = { side ->
        slideInHorizontally(slide) { it / 6 * side } + fadeIn(fade) togetherWith slideOutHorizontally(slide) { -it / 6 * side } + fadeOut(fade)
    }
    val detail = remember { ListDetailSceneStrategy.detailPane() }
    val backCard = rememberBackCard { backStack.size }
    val pageCard = remember(backCard) { NavEntryDecorator<NavKey> { entry -> BackCardPage(backCard) { entry.Content() } } }
    val paneCard = remember { NavEntryDecorator<NavKey> { entry -> PaneCard { entry.Content() } } }
    val paneColor = MaterialTheme.colorScheme.surfaceContainer
    var miniSlot by remember { mutableStateOf<Rect?>(null) }
    var searchTaps by rememberSaveable { mutableIntStateOf(0) }
    val submittedQuery by model.search.query.collectAsStateWithLifecycle()
    val searchDraft = rememberTextFieldState(submittedQuery)
    val openSearch = {
        if (currentTab != SearchKey) searchDraft.setTextAndPlaceCursorAtEnd(submittedQuery)
        searchTaps++
        showTab(SearchKey)
        Unit
    }
    val haptics = LocalHapticFeedback.current
    val selectTab: (NavKey) -> Unit = { key ->
        if (key != currentTab) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        if (key == SearchKey) {
            openSearch()
        } else {
            showTab(key)
        }
    }
    val openArtist: (Track) -> Unit = { track ->
        scope.launch {
            val artist = model.artistOf(track)
            if (artist != null) {
                nowPlaying = false
                openDetail(ArtistKey(artist))
            } else {
                snackbar.showSnackbar("Couldn't find ${track.artist} on YouTube Music.")
            }
        }
    }
    val sheetProgress = remember { Animatable(if (nowPlaying) 1f else 0f) }
    LaunchedEffect(player.current == null) {
        if (player.current == null) {
            nowPlaying = false
            sheetProgress.snapTo(0f)
        }
    }
    val recede = LocalRecede.current
    val modal = animateFloatAsState(if (recede.modals > 0) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "modal")
    val motion = rememberMotion()
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val behind = if (dark) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceDim
    val page = Modifier
        .drawWithContent {
            drawContent()
            val open = sheetProgress.value.coerceIn(0f, 1f)
            if (open > 0f) drawRect(Color.Black.copy(alpha = PLAYER_DIM * open))
        }
        .graphicsLayer {
            val amount = if (motion()) maxOf(sheetProgress.value, modal.value).coerceIn(0f, 1f) else 0f
            stepBack(amount)
            clip = amount > 0f
            shape = RoundedCornerShape(RECEDE_CORNER * amount)
        }
        .onPlaced { recede.page = it }
    var docked by remember { mutableStateOf(false) }
    LaunchedEffect(currentScreen) { docked = false }
    val context = LocalContext.current
    val touchExploring = remember(context) { context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true }
    val dockOn = docked && floatingBar && player.current != null && !touchExploring
    val dock = animateFloatAsState(if (dockOn) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "dock")
    var navWidth by remember { mutableIntStateOf(0) }
    val dockScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                docked = dockAfterScroll(docked, consumed.y, available.y)
                return Offset.Zero
            }
        }
    }

    Box(Modifier.fillMaxSize().background(behind)) {
        NavigationSuiteScaffold(
            modifier = if (nowPlaying) {
                page.clearAndSetSemantics {}.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()
            } else {
                page
            },
            navigationSuiteItems = {
                for ((key, label, icon) in TABS) {
                    item(
                        selected = currentTab == key,
                        onClick = { selectTab(key) },
                        icon = { Icon(painterResource(icon), null) },
                        label = { Text(label) },
                    )
                }
            },
            layoutType = if (floatingBar) NavigationSuiteType.None else suiteType,
            navigationSuiteColors = if (twoPane) {
                NavigationSuiteDefaults.colors(
                    navigationRailContainerColor = paneColor,
                    wideNavigationRailColors = WideNavigationRailDefaults.colors(containerColor = paneColor),
                )
            } else {
                NavigationSuiteDefaults.colors()
            },
            containerColor = if (twoPane) paneColor else NavigationSuiteScaffoldDefaults.containerColor,
        ) {
            Box(Modifier.fillMaxSize().nestedScroll(dockScroll)) {
                CompositionLocalProvider(LocalMiniPlayerInset provides miniSpace + barSpace, LocalDownloadInfo provides downloadInfo) {
                    NavDisplay(
                        backStack = backStack,
                        onBack = { backStack.removeAt(backStack.lastIndex) },
                        entryDecorators = listOfNotNull(rememberSaveableStateHolderNavEntryDecorator(), paneCard.takeIf { twoPane }, pageCard),
                        sceneStrategies = listOf(strategy),
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = { pageSlide(tabSide() ?: 1) },
                        popTransitionSpec = { pageSlide(tabSide() ?: -1) },
                        predictivePopTransitionSpec = { BackCardTransform },
                        entryProvider = entryProvider {
                            entry<HomeKey>(metadata = tabMetadata.getValue(HomeKey)) {
                                HomeScreen(
                                    model, actions,
                                    selectedMix = (currentScreen as? MixKey)?.seed?.track?.id?.takeIf { twoPane },
                                    openMix = { openDetail(MixKey(it)) },
                                    onSearch = openSearch,
                                    onImport = { model.imports.reset(); openDetail(ImportPlaylistKey) },
                                    onRestore = { model.clearBackupStatus(); openDetail(SettingsKey) },
                                    openDownloads = { openDetail(DownloadsKey) },
                                    openCollection = { openDetail(CollectionKey(it)) },
                                )
                            }
                            entry<SearchKey>(metadata = tabMetadata.getValue(SearchKey)) {
                                SearchScreen(
                                    model, actions, searchDraft, submittedQuery, searchTaps,
                                    isCurrent = currentScreen == SearchKey,
                                    open = { openDetail(CollectionKey(it)) },
                                    openArtist = { openDetail(ArtistKey(it)) },
                                )
                            }
                            entry<LibraryKey>(metadata = tabMetadata.getValue(LibraryKey)) {
                                LibraryScreen(model, currentScreen.takeIf { twoPane }, openDetail, onSearch = openSearch)
                            }
                            entry<SettingsKey>(metadata = detail) {
                                SettingsContent(model, pop, openSuggestions = { backStack.add(SuggestionsKey) }, openAbout = { backStack.add(AboutKey) })
                            }
                            entry<AboutKey>(metadata = detail) {
                                val updateState by model.updates.state.collectAsStateWithLifecycle()
                                val updateCheck by model.updates.lastCheck.collectAsStateWithLifecycle()
                                AboutPage(updateState, updateCheck, { model.updates.check(force = true) }, model.updates::show, pop, openText = { backStack.add(it) }, openLicenses = { backStack.add(LicensesKey) })
                            }
                            entry<LicensesKey>(metadata = detail) {
                                LicensesPage(pop) { backStack.add(it) }
                            }
                            entry<LicenseTextKey>(metadata = detail) { key ->
                                LicenseTextPage(key, pop)
                            }
                            entry<SuggestionsKey>(metadata = detail) {
                                SuggestionSettings(model, pop)
                            }
                            entry<MixKey>(metadata = detail) { key ->
                                MixScreen(model, key.seed, actions, back) { addToPlaylist = it }
                            }
                            entry<LikedKey>(metadata = detail) {
                                val likes by model.likes.collectAsStateWithLifecycle()
                                TrackListScreen(model, "Liked songs", likes, actions, back, empty = "Songs you like appear here.")
                            }
                            entry<DownloadsKey>(metadata = detail) {
                                val downloaded by model.downloadedTracks.collectAsStateWithLifecycle()
                                TrackListScreen(model, "Downloads", downloaded, actions, back, empty = "Downloaded songs play without a connection. They appear here.", downloads = true)
                            }
                            entry<CollectionKey>(metadata = detail) { key ->
                                CollectionScreen(model, key.collection, actions, back, notify = { scope.launch { snackbar.showSnackbar(it) } }) { addToPlaylist = it }
                            }
                            entry<ArtistKey>(metadata = detail) { key ->
                                ArtistScreen(model, key.artist, actions, back, notify = { scope.launch { snackbar.showSnackbar(it) } }) { backStack.add(CollectionKey(it)) }
                            }
                            entry<PlaylistKey>(metadata = detail) { key ->
                                PlaylistScreen(model, key.id, actions, back, notify = { scope.launch { snackbar.showSnackbar(it) } }) { backStack.remove(key) }
                            }
                            entry<ImportPlaylistKey>(metadata = detail) {
                                PlaylistImportScreen(model, back) {
                                    if (backStack.lastOrNull() == ImportPlaylistKey) openDetail(PlaylistKey(it))
                                }
                            }
                        },
                    )
                }
                if (floatingBar) BarFade({ lerp(barSpace + miniSpace, barSpace + 40.dp, dock.value) }, { dock.value.coerceIn(0f, 1f) }, Modifier.align(Alignment.BottomCenter))
                if (player.current != null) {
                    Box(
                        Modifier.align(Alignment.BottomCenter)
                            .layout { measurable, constraints ->
                                val docking = dock.value.coerceAtMost(1f)
                                val edge = dockedEdge(constraints.maxWidth, navWidth)
                                val start = lerp(8.dp.toPx(), edge + navWidth + DOCK_GAP.toPx(), docking).roundToInt()
                                val end = lerp(8.dp.toPx(), edge, docking).roundToInt()
                                val bottom = lerp(8.dp + barSpace, barSpace - FloatingToolbarDefaults.ContainerSize, dock.value).roundToPx()
                                val placeable = measurable.measure(Constraints.fixed((constraints.maxWidth - start - end).coerceAtLeast(0), MINI_PLAYER_HEIGHT.roundToPx()))
                                layout(constraints.maxWidth, placeable.height + bottom) { placeable.place(start, 0) }
                            }
                            .onGloballyPositioned { miniSlot = recede.page?.takeIf { it.isAttached }?.localBoundingBoxOf(it, clipBounds = false) ?: it.boundsInRoot() },
                    )
                }
                if (!nowPlaying) SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = miniSpace + barSpace))
                if (floatingBar) {
                    FloatingNavBar(
                        currentTab,
                        compact = dockOn,
                        dock = dock,
                        onSelect = { key ->
                            if (!dockOn) selectTab(key)
                            docked = false
                        },
                        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = FloatingToolbarDefaults.ScreenOffset)
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(constraints.copy(minWidth = 0))
                                layout(constraints.maxWidth, placeable.height) {
                                    val center = (constraints.maxWidth - placeable.width) / 2f
                                    placeable.place(lerp(center, dockedEdge(constraints.maxWidth, placeable.width), dock.value).roundToInt(), 0)
                                }
                            }
                            .onSizeChanged { navWidth = it.width },
                    )
                }
            }
        }
        miniSlot?.takeIf { player.current != null }?.let { slot ->
            PlayerSheet(model, actions, slot, dock, sheetProgress, { if (motion()) modal.value.coerceIn(0f, 1f) else 0f }, nowPlaying, openArtist) { nowPlaying = it }
            if (nowPlaying) SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 80.dp))
        }
    }
    val updateState by model.updates.state.collectAsStateWithLifecycle()
    val updateVisible by model.updates.visible.collectAsStateWithLifecycle()
    if (updateVisible) RecedePage()
    UpdateOffer(updateState, updateVisible, model.updates::install, model.updates::cancel, model.updates::hide)
    addToPlaylist?.let { tracks ->
        AddToPlaylistDialog(
            playlists,
            onDismiss = { addToPlaylist = null },
            onPick = { model.addToPlaylist(it, tracks); addToPlaylist = null },
            onCreate = { model.createPlaylist(it, tracks); addToPlaylist = null },
        )
    }
}

private const val PLAYER_DIM = 0.24f

@Composable
private fun PaneCard(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(top = 16.dp, bottom = 16.dp, end = 16.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surface)) {
        content()
    }
}
