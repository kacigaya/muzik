@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui

import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.State
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.core.Animatable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.sign
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Badge
import androidx.compose.material3.SegmentedListItem
import androidx.compose.foundation.layout.RowScope
import app.muzik.download.FollowStatus
import android.text.format.DateUtils
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.semantics.role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.runtime.produceState
import android.text.format.Formatter
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.Spacer
import app.muzik.data.SearchResults
import app.muzik.data.recentSearchText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.key
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import android.Manifest
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.FilterChip
import app.muzik.data.TopResult
import app.muzik.data.songsBy
import app.muzik.data.topResult
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import android.content.ActivityNotFoundException
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import app.kit.ui.Skeleton
import app.kit.ui.BackCardPage
import app.kit.ui.BackCardTransform
import app.kit.ui.rememberBackCard
import app.kit.ui.ActionSheet
import app.kit.ui.Bone
import androidx.compose.ui.res.stringResource
import app.muzik.R
import app.muzik.data.Artist
import app.muzik.data.CollectionKind
import app.muzik.data.toArtist
import app.muzik.data.toCollection
import app.muzik.data.DownloadState
import app.muzik.data.MusicCollection
import app.muzik.data.Track
import app.muzik.data.HiddenKind
import app.muzik.data.MIX_TARGET
import app.muzik.data.Mix
import app.muzik.data.Pick
import app.muzik.data.PlaySource
import app.muzik.data.Seed
import androidx.compose.material3.SnackbarResult
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.geometry.Offset
import kotlin.math.roundToInt
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onSizeChanged
import android.view.accessibility.AccessibilityManager
import kotlinx.serialization.Serializable
import app.muzik.data.LicenseKind
import kotlinx.serialization.json.Json

@Serializable data object HomeKey : NavKey
@Serializable data object SearchKey : NavKey
@Serializable data object LibraryKey : NavKey
@Serializable data object LikedKey : NavKey
@Serializable data object DownloadsKey : NavKey
@Serializable data object ImportPlaylistKey : NavKey
@Serializable data class CollectionKey(val collection: MusicCollection) : NavKey
@Serializable data class PlaylistKey(val id: Long) : NavKey
@Serializable data class ArtistKey(val artist: Artist) : NavKey
@Serializable data class MixKey(val seed: Seed) : NavKey
@Serializable data object SuggestionsKey : NavKey
@Serializable data object SettingsKey : NavKey
@Serializable data object AboutKey : NavKey
@Serializable data object LicensesKey : NavKey
@Serializable data class LicenseTextKey(val title: String, val kind: LicenseKind) : NavKey

private val TOP_LEVEL = listOf(HomeKey, SearchKey, LibraryKey)
private const val TAB_METADATA = "muzik.tab"

private fun Scene<NavKey>.tab(): Int? = (previousEntries + entries).lastOrNull { TAB_METADATA in it.metadata }?.metadata?.get(TAB_METADATA) as? Int

private fun AnimatedContentTransitionScope<Scene<NavKey>>.tabSide(): Int? {
    val from = initialState.tab() ?: return null
    val to = targetState.tab() ?: return null
    return (to - from).sign.takeIf { it != 0 }
}
private val TABS = listOf(
    Triple(HomeKey, "Home", R.drawable.ic_home),
    Triple(SearchKey, "Search", R.drawable.ic_search),
    Triple(LibraryKey, "Library", R.drawable.ic_library_music),
)
private val TrackListSaver = Saver<List<Track>?, String>(
    save = { tracks -> tracks?.let { Json.encodeToString(it) } },
    restore = { Json.decodeFromString<List<Track>>(it) },
)

private val GRID = GridCells.Adaptive(360.dp)
private val PAGE = GridCells.Fixed(1)
private const val DOCK_SLOP_PX = 6f
private val DOCK_GAP = 8.dp

private fun Density.dockedEdge(width: Int, navWidth: Int): Float =
    ((width - navWidth - (DOCK_GAP + DOCKED_MINI_WIDTH).toPx()) / 2f).coerceAtLeast(8.dp.toPx())

fun dockAfterScroll(docked: Boolean, consumed: Float, available: Float): Boolean = when {
    consumed < -DOCK_SLOP_PX -> true
    consumed > DOCK_SLOP_PX || available > DOCK_SLOP_PX -> false
    else -> docked
}

@Composable
private fun listPadding() = PaddingValues(bottom = 16.dp + LocalMiniPlayerInset.current)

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
private fun BarFade(height: () -> Dp, docked: () -> Float, modifier: Modifier) {
    val surface = MaterialTheme.colorScheme.surface
    Box(
        modifier.fillMaxWidth()
            .layout { measurable, constraints ->
                val side = height().roundToPx()
                val placeable = measurable.measure(constraints.copy(minHeight = side, maxHeight = side))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .drawBehind {
                val amount = docked()
                drawRect(
                    Brush.verticalGradient(
                        0f to surface.copy(alpha = 0f),
                        lerp(0.6f, 0.45f, amount) to surface.copy(alpha = lerp(0.45f, 0.8f, amount)),
                        lerp(1f, 0.8f, amount) to surface.copy(alpha = lerp(0.75f, 1f, amount)),
                    ),
                )
            },
    )
}

@Composable
private fun PaneCard(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(top = 16.dp, bottom = 16.dp, end = 16.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surface)) {
        content()
    }
}

@Composable
private fun FloatingNavBar(selected: NavKey?, compact: Boolean, dock: State<Float>, onSelect: (NavKey) -> Unit, modifier: Modifier) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier
            .graphicsLayer {
                shape = CircleShape
                shadowElevation = barElevation(dock.value).toPx()
            }
            .then(if (dark) Modifier.border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape) else Modifier),
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = if (dark) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        expandedShadowElevation = 0.dp,
        collapsedShadowElevation = 0.dp,
    ) {
        val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
        val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val scheme = MaterialTheme.colorScheme
        for ((key, label, icon) in TABS) {
            val on = selected == key
            AnimatedVisibility(
                on || !compact,
                enter = fadeIn(effects) + expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                exit = fadeOut(effects) + shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
            ) {
                val padding by animateDpAsState(if (on && !compact) 20.dp else 12.dp, spatial, label = "tab padding")
                val container by animateColorAsState(if (on) scheme.primaryContainer else Color.Transparent, MaterialTheme.motionScheme.fastEffectsSpec(), label = "tab container")
                val content by animateColorAsState(if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant, MaterialTheme.motionScheme.fastEffectsSpec(), label = "tab content")
                Row(
                    Modifier.height(48.dp).clip(CircleShape).background(container)
                        .selectable(on, role = Role.Tab) { onSelect(key) }
                        .semantics { contentDescription = if (on && compact) "$label. Show all tabs" else label }
                        .padding(horizontal = padding)
                        .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(icon), null, Modifier.size(24.dp), tint = content)
                    AnimatedVisibility(
                        on && !compact,
                        enter = fadeIn(effects) + expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                        exit = fadeOut(effects) + shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            fontWeight = FontWeight.Bold,
                            color = content,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 8.dp).clearAndSetSemantics {},
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Screen(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable () -> Unit = {},
    leading: @Composable () -> Unit = {},
    large: Boolean = false,
    contentScroll: TopAppBarScrollBehavior? = null,
    content: @Composable (Modifier) -> Unit,
) {
    val scroll = contentScroll ?: TopAppBarDefaults.enterAlwaysScrollBehavior()
    val navigation: @Composable () -> Unit = {
        if (onBack != null) WithTooltip("Back", below = true) { IconButton(onBack) { Icon(painterResource(R.drawable.ic_arrow_back), "Back") } }
    }
    Scaffold(
        modifier = if (contentScroll == null) Modifier.nestedScroll(scroll.nestedScrollConnection) else Modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        leading()
                        Text(
                            title,
                            style = if (large) MaterialTheme.typography.displaySmallEmphasized else LocalTextStyle.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                expandedHeight = if (large) 88.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                navigationIcon = navigation,
                actions = { actions() },
                scrollBehavior = scroll,
            )
        },
    ) { padding -> content(Modifier.fillMaxSize().padding(padding)) }
}

private fun LazyGridScope.full(key: String, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

private fun LazyGridScope.sectionTitle(text: String, key: String = "title-$text") = full(key) {
    Text(
        text,
        style = MaterialTheme.typography.headlineMediumEmphasized,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
    )
}

private fun LazyGridScope.tracks(
    model: MuzikViewModel,
    tracks: List<Track>,
    liked: Set<String>,
    downloads: Map<String, DownloadState>,
    currentId: String?,
    paused: Boolean,
    actions: TrackActions,
    keyPrefix: String,
    source: PlaySource,
    onRemove: ((Track) -> Unit)? = null,
    removeLabel: String = "Remove",
    limit: Int = tracks.size,
    numbered: Boolean = false,
    owner: String? = null,
) {
    val shown = tracks.take(limit)
    itemsIndexed(shown, key = { index, track -> "$keyPrefix-$index-${track.id}" }) { index, track ->
        TrackRow(
            track, track.id in liked, downloads[track.id], track.id == currentId, actions,
            onClick = { model.play(tracks, index, source = source) },
            paused = paused,
            onRemove = onRemove?.let { { it(track) } },
            removeLabel = removeLabel,
            number = if (numbered) index + 1 else null,
            showArtist = !numbered || track.artist != owner,
        )
    }
}

private val MusicCollection.owner get() = subtitle.substringBefore(" · ")

@Composable
private fun PageHeader(title: String, subtitle: String, titleModifier: Modifier = Modifier, cover: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        cover()
        Text(
            title,
            style = MaterialTheme.typography.displaySmallEmphasized,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 20.dp).semantics { heading() }.then(titleModifier),
        )
        if (subtitle.isNotEmpty()) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

private enum class SearchFilter(val label: String) { All("All"), Songs("Songs"), Albums("Albums"), Artists("Artists"), Playlists("Playlists") }

private val MOODS = listOf(
    Triple("Chill", "chill playlist", MaterialShapes.Cookie9Sided),
    Triple("Focus", "focus music", MaterialShapes.Clover4Leaf),
    Triple("Workout", "workout playlist", MaterialShapes.Burst),
    Triple("Party", "party hits", MaterialShapes.Sunny),
    Triple("Sleep", "sleep music", MaterialShapes.Pill),
    Triple("Throwback", "throwback hits", MaterialShapes.Flower),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchScreen(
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

@Composable
private fun SearchResultList(
    model: MuzikViewModel,
    search: Loadable<SearchResults>,
    query: String,
    filter: SearchFilter,
    onFilter: (SearchFilter) -> Unit,
    actions: TrackActions,
    open: (MusicCollection) -> Unit,
    openArtist: (Artist) -> Unit,
    modifier: Modifier,
) {
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val downloadMatches by model.search.downloadMatches.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val current = player.current?.id
    val paused = !player.playing
    LazyVerticalGrid(GRID, modifier.fillMaxSize(), contentPadding = listPadding()) {
        when (search) {
            Loadable.Idle -> Unit
            Loadable.Loading -> searchSkeleton()
            is Loadable.Failed -> {
                full("failed") { SearchFailed(search.message) { model.search.submit(query) } }
                if (downloadMatches.isNotEmpty()) {
                    sectionTitle("Downloads that match")
                    itemsIndexed(downloadMatches, key = { _, track -> "download-${track.id}" }, span = { _, _ -> GridItemSpan(maxLineSpan) }) { index, track ->
                        TrackRow(
                            track, track.id in liked, downloads[track.id], track.id == current, actions,
                            onClick = { model.play(downloadMatches, index, source = PlaySource.SEARCH) },
                            paused = paused,
                        )
                    }
                }
            }
            is Loadable.Ready -> {
                val results = search.value
                val counts = mapOf(
                    SearchFilter.Songs to results.songs.size,
                    SearchFilter.Albums to results.albums.size,
                    SearchFilter.Artists to results.artists.size,
                    SearchFilter.Playlists to results.playlists.size,
                )
                if (counts.values.all { it == 0 }) {
                    full("empty") { Message("No results for \"$query\". Check the spelling or try other words.") }
                    return@LazyVerticalGrid
                }
                full("filters") {
                    SearchFilters(SearchFilter.entries.filter { it == SearchFilter.All || (counts[it] ?: 0) > 0 }, filter, onFilter = onFilter)
                }
                when (filter) {
                    SearchFilter.All -> {
                        val top = topResult(query, results)
                        if (top != null) {
                            val songs = when (top) {
                                is TopResult.SongResult -> results.songs
                                is TopResult.ArtistResult -> songsBy(top.artist.name, results.songs)
                                is TopResult.AlbumResult -> emptyList()
                            }
                            val start = if (top is TopResult.SongResult) songs.indexOf(top.track).coerceAtLeast(0) else 0
                            full("top") {
                                TopResultCard(
                                    top,
                                    onPlay = if (songs.isEmpty()) null else ({ model.play(songs, start, source = PlaySource.SEARCH) }),
                                    onSecond = when {
                                        top is TopResult.SongResult -> ({ actions.onPlayNext(top.track) })
                                        songs.isEmpty() -> null
                                        else -> ({ model.play(songs.shuffled(), source = PlaySource.SEARCH) })
                                    },
                                ) {
                                    when (top) {
                                        is TopResult.ArtistResult -> openArtist(top.artist)
                                        is TopResult.AlbumResult -> open(top.album)
                                        is TopResult.SongResult -> model.play(songs, start, source = PlaySource.SEARCH)
                                    }
                                }
                            }
                        }
                        val skip = if (top is TopResult.SongResult) 1 else 0
                        if (results.songs.size > skip) {
                            searchSection("Songs", results.songs.size > skip + 4) { onFilter(SearchFilter.Songs) }
                            full("songs") { SongGroup(model, results.songs, liked, downloads, current, paused, actions, PlaySource.SEARCH, skip = skip, limit = 4) }
                        }
                        if (results.albums.isNotEmpty()) {
                            searchSection("Albums", results.albums.size > 1) { onFilter(SearchFilter.Albums) }
                            full("row-albums") { CollectionCarousel(results.albums, open) }
                        }
                        if (results.artists.isNotEmpty()) {
                            searchSection("Artists", results.artists.size > 1) { onFilter(SearchFilter.Artists) }
                            full("row-artists") {
                                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    items(results.artists, key = { it.id }) { artist -> ArtistCard(artist) { openArtist(artist) } }
                                }
                            }
                        }
                        if (results.playlists.isNotEmpty()) {
                            searchSection("Playlists", results.playlists.size > 1) { onFilter(SearchFilter.Playlists) }
                            full("row-playlists") { CollectionCarousel(results.playlists, open) }
                        }
                    }
                    SearchFilter.Songs -> {
                        full("songs-actions") {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(count(results.songs.size, "song"), style = MaterialTheme.typography.titleMediumEmphasized, modifier = Modifier.weight(1f))
                                Button({ model.play(results.songs, source = PlaySource.SEARCH) }, shapes = ButtonDefaults.shapes(), contentPadding = ButtonDefaults.SmallContentPadding) {
                                    Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.SmallIconSize))
                                    Text("Play all", Modifier.padding(start = ButtonDefaults.IconSpacing))
                                }
                                FilledTonalButton({ model.play(results.songs.shuffled(), source = PlaySource.SEARCH) }, shapes = ButtonDefaults.shapes(), contentPadding = ButtonDefaults.SmallContentPadding) {
                                    Icon(painterResource(R.drawable.ic_shuffle), null, Modifier.size(ButtonDefaults.SmallIconSize))
                                    Text("Shuffle", Modifier.padding(start = ButtonDefaults.IconSpacing))
                                }
                            }
                        }
                        tracks(model, results.songs, liked, downloads, current, paused, actions, "song", PlaySource.SEARCH)
                    }
                    SearchFilter.Albums, SearchFilter.Playlists -> {
                        val list = if (filter == SearchFilter.Albums) results.albums else results.playlists
                        items(list, key = { "collection-${it.id}" }) { collection ->
                            ResultRow(collection.title, collection.subtitle, collection.thumbnail, round = false) { open(collection) }
                        }
                    }
                    SearchFilter.Artists -> items(results.artists, key = { "artist-${it.id}" }) { artist ->
                        ResultRow(artist.name, "Artist", artist.thumbnail, round = true) { openArtist(artist) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchFilters(options: List<SearchFilter>, selected: SearchFilter, loading: Boolean = false, onFilter: (SearchFilter) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val face = if (loading) Modifier.boneFace(MaterialTheme.colorScheme.surfaceContainerHighest) else Modifier
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            ToggleButton(
                checked = selected == option,
                onCheckedChange = {
                    if (selected != option) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onFilter(option)
                },
                enabled = !loading,
                contentPadding = ButtonDefaults.SmallContentPadding,
                modifier = Modifier.heightIn(40.dp, 40.dp * LocalDensity.current.fontScale).then(face),
            ) { Text(option.label) }
        }
    }
}

private fun LazyGridScope.searchSkeleton() {
    full("filters-loading") {
        Skeleton(stringResource(R.string.loading)) { SearchFilters(SearchFilter.entries, SearchFilter.All, loading = true) {} }
    }
    full("top-loading") { TopResultSkeleton() }
    searchSection("Songs", more = true, enabled = false) {}
    full("songs-loading") { SongSkeleton(TOP_SONG_BONES.take(4)) }
    searchSection("Albums", more = true, enabled = false) {}
    full("albums-loading") { CarouselSkeleton(8, 196.dp, 12.dp, MaterialTheme.typography.titleMediumEmphasized) }
}

@Composable
private fun TopResultSkeleton() {
    Skeleton(stringResource(R.string.loading)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(32.dp))
                .padding(top = 20.dp, bottom = 4.dp),
        ) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Bone(Modifier.size(96.dp), RoundedCornerShape(20.dp))
                Column(Modifier.weight(1f)) {
                    BoneLine(MaterialTheme.typography.labelLarge) { Bone(Modifier.fillMaxWidth(0.5f).height(12.dp)) }
                    BoneLine(MaterialTheme.typography.headlineMediumEmphasized) { Bone(Modifier.fillMaxWidth(0.8f).height(24.dp)) }
                }
            }
            Row(Modifier.align(Alignment.CenterHorizontally).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { Bone(Modifier.weight(1f, fill = false).size(136.dp, ButtonDefaults.MediumContainerHeight)) }
            }
        }
    }
}

private fun LazyGridScope.searchSection(title: String, more: Boolean, enabled: Boolean = true, onMore: () -> Unit) = full("title-$title") {
    val haptics = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 20.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
        if (more) {
            TextButton({
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onMore()
            }, Modifier.semantics { contentDescription = "See all ${title.lowercase()}" }, enabled) { Text("See all") }
        }
    }
}

internal fun segmentShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 20.dp else 4.dp
    val bottom = if (index == count - 1) 20.dp else 4.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun SongGroup(
    model: MuzikViewModel,
    songs: List<Track>,
    liked: Set<String>,
    downloads: Map<String, DownloadState>,
    currentId: String?,
    paused: Boolean,
    actions: TrackActions,
    source: PlaySource,
    skip: Int = 0,
    limit: Int = songs.size,
) {
    val shown = songs.drop(skip).take(limit)
    Column {
        shown.forEachIndexed { index, track ->
            TrackRow(
                track, track.id in liked, downloads[track.id], track.id == currentId, actions,
                onClick = { model.play(songs, skip + index, source = source) },
                paused = paused,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectionCarousel(collections: List<MusicCollection>, open: (MusicCollection) -> Unit) {
    key(collections) {
        HorizontalMultiBrowseCarousel(
            state = rememberCarouselState { collections.size },
            preferredItemWidth = 196.dp,
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth().height(196.dp),
        ) { index ->
            val collection = collections[index]
            Box(
                Modifier.fillMaxSize().maskClip(MaterialTheme.shapes.extraLarge).clickable(role = Role.Button) { open(collection) },
                contentAlignment = Alignment.Center,
            ) {
                Artwork(collection.thumbnail, 196.dp, shape = RectangleShape)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f))))
                Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                    Text(collection.title, style = MaterialTheme.typography.titleMediumEmphasized, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(collection.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SearchBrowse(model: MuzikViewModel, recent: List<String>, onSearch: (String) -> Unit) {
    val artists by model.playedArtists.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding()) {
        if (recent.isNotEmpty()) {
            item(key = 0) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent searches", style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
                    val haptics = LocalHapticFeedback.current
                    TextButton({
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        model.search.clearRecent()
                    }) { Text("Clear all") }
                }
            }
            items(recent, key = { "term-$it" }) { item ->
                SearchTermRow(item, "", past = true, onClick = { onSearch(item) }, onRemove = { model.search.removeRecent(item) }, onEdit = null)
            }
        }
        if (artists.isNotEmpty()) {
            item(key = 1) { SearchSectionTitle("Artists you play") }
            item(key = 2) {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    itemsIndexed(artists, key = { _, artist -> artist.name }) { index, artist ->
                        Column(
                            Modifier.width(88.dp).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClickLabel = "Search") { onSearch(artist.name) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Artwork(artist.thumbnail, 88.dp, shape = (if (index == 0) MaterialShapes.Cookie9Sided else MaterialShapes.Circle).toShape())
                            Text(
                                artist.name,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                            )
                        }
                    }
                }
            }
        }
        item(key = 3) { SearchSectionTitle("Moods and genres") }
        item(key = 4) { MoodTiles(onSearch) }
    }
}

@Composable
private fun MoodTiles(onSearch: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palettes = listOf(
        scheme.primaryContainer to scheme.onPrimaryContainer,
        scheme.tertiaryContainer to scheme.onTertiaryContainer,
        scheme.secondaryContainer to scheme.onSecondaryContainer,
    )
    BoxWithConstraints(Modifier.padding(horizontal = 16.dp)) {
        val columns = (maxWidth / 180.dp).toInt().coerceAtLeast(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MOODS.chunked(columns).forEachIndexed { row, chunk ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    chunk.forEachIndexed { column, (label, query, shape) ->
                        val (container, content) = palettes[(row * columns + column) % palettes.size]
                        Surface(
                            onClick = { onSearch(query) },
                            color = container,
                            contentColor = content,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 88.dp),
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                Box(
                                    Modifier.align(Alignment.TopEnd).offset(x = 18.dp, y = (-14).dp).size(76.dp).rotate(-12f)
                                        .background(content.copy(alpha = 0.14f), shape.toShape()),
                                )
                                Text(label, style = MaterialTheme.typography.titleMediumEmphasized, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
                            }
                        }
                    }
                    repeat(columns - chunk.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun SearchFailed(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(112.dp).background(MaterialTheme.colorScheme.tertiaryContainer, MaterialShapes.Cookie9Sided.toShape()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_music_note), null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
        }
        Text("Search failed", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(top = 20.dp).semantics { heading() })
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        FilledTonalButton(onRetry, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 16.dp)) { Text("Try again") }
    }
}

@Composable
private fun SearchSectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLargeEmphasized,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp).semantics { heading() },
    )
}

private fun completion(typed: String, term: String) = buildAnnotatedString {
    if (typed.isNotEmpty() && term.length > typed.length && term.startsWith(typed, ignoreCase = true)) {
        append(term.take(typed.length))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(term.drop(typed.length)) }
    } else {
        append(term)
    }
}

@Composable
internal fun SearchTermRow(
    term: String,
    typed: String,
    past: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    compact: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    val leading: @Composable () -> Unit = {
        Icon(painterResource(if (past) R.drawable.ic_history else R.drawable.ic_search), null)
    }
    val trailing: (@Composable () -> Unit)? = when {
        onRemove != null -> {
            { WithTooltip("Remove from recent searches") { IconButton({
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onRemove()
                }) { Icon(painterResource(R.drawable.ic_close), "Remove $term from recent searches") } } }
        }
        onEdit != null -> {
            { WithTooltip("Edit search") { IconButton(onEdit) { Icon(painterResource(R.drawable.ic_arrow_back), "Edit $term", Modifier.rotate(45f)) } } }
        }
        else -> null
    }
    val label: @Composable () -> Unit = {
        Text(completion(typed, term), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    if (compact) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = "Search", onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.padding(horizontal = 8.dp)) { leading() }
            Box(Modifier.weight(1f).padding(horizontal = 8.dp)) { label() }
            trailing?.invoke()
        }
    } else {
        ListItem(
            onClick = onClick,
            leadingContent = leading,
            trailingContent = trailing,
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            content = label,
        )
    }
}

@Composable
private fun ResultRow(title: String, subtitle: String, thumbnail: String?, round: Boolean, onClick: () -> Unit) {
    ListItem(
        onClick = onClick,
        leadingContent = { Artwork(thumbnail, 56.dp, shape = if (round) CircleShape else artworkShape(56.dp)) },
        supportingContent = { Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) { Text(title, style = MaterialTheme.typography.rowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun TopResultCard(top: TopResult, onPlay: (() -> Unit)?, onSecond: (() -> Unit)?, onClick: () -> Unit) {
    val (kind, title, subtitle, thumbnail) = when (top) {
        is TopResult.ArtistResult -> listOf("Artist", top.artist.name, "", top.artist.thumbnail)
        is TopResult.AlbumResult -> listOf("Album", top.album.title, top.album.subtitle, top.album.thumbnail)
        is TopResult.SongResult -> listOf("Song", top.track.title, top.track.artist, top.track.thumbnail)
    }
    val song = top is TopResult.SongResult
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(
            Modifier.clickable(role = Role.Button, onClickLabel = if (song) "Play" else "Open", onClick = onClick)
                .padding(top = 20.dp, bottom = if (onPlay != null && onSecond != null) 4.dp else 20.dp),
        ) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Artwork(thumbnail, 96.dp, shape = if (top is TopResult.ArtistResult) MaterialShapes.Cookie9Sided.toShape() else RoundedCornerShape(20.dp))
                Column(Modifier.weight(1f)) {
                    Text("Top result · ${kind.orEmpty()}", style = MaterialTheme.typography.labelLarge)
                    Text(title.orEmpty(), style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (!subtitle.isNullOrEmpty()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onPlay != null && onSecond != null) {
                val height = ButtonDefaults.MediumContainerHeight
                val label = ButtonDefaults.textStyleFor(height)
                Row(
                    Modifier.fillMaxWidth().padding(16.dp).wrapContentWidth().width(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PlayButton(onPlay, Modifier.weight(1f))
                    FilledTonalButton(
                        onSecond,
                        modifier = Modifier.weight(1f).heightIn(height),
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
                    ) {
                        Icon(painterResource(if (song) R.drawable.ic_queue_play_next else R.drawable.ic_shuffle), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
                        Text(
                            if (song) "Play next" else "Shuffle",
                            Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)),
                            style = label,
                            autoSize = WholeWords(label.fontSize, 12.sp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    model: MuzikViewModel,
    actions: TrackActions,
    selectedMix: String?,
    openMix: (Seed) -> Unit,
    onSearch: () -> Unit,
    onImport: () -> Unit,
    onRestore: () -> Unit,
    openDownloads: () -> Unit,
    openCollection: (MusicCollection) -> Unit,
) {
    val motion = rememberMotion()
    val recent by model.recentlyPlayed.collectAsStateWithLifecycle()
    val online by model.online.collectAsStateWithLifecycle()
    val most by model.mostPlayed.collectAsStateWithLifecycle()
    val suggestions by model.suggestions.collectAsStateWithLifecycle()
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val historyLoaded by model.historyLoaded.collectAsStateWithLifecycle()
    val refreshing by model.refreshing.collectAsStateWithLifecycle()
    val pull = rememberPullToRefreshState()
    val bar = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val recentRow = rememberLazyListState()
    val recentKeys = remember { RecentKeys() }
    val recentCards = remember(recent) { recent.zip(recentKeys.update(recent.map { it.id })) }
    LaunchedEffect(recent.firstOrNull()?.id) { model.loadSuggestions(recent) }
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val move = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    Screen("", null, leading = { Logo() }, contentScroll = bar) { modifier ->
        if (!online) {
            OfflineHome(model, modifier.nestedScroll(bar.nestedScrollConnection), openDownloads, openCollection)
            return@Screen
        }
        PullToRefreshBox(
            refreshing,
            model::refreshSuggestions,
            modifier.thresholdHaptics { !refreshing && pull.distanceFraction >= 1f },
            state = pull,
            enabled = recent.isNotEmpty(),
            indicator = { PullToRefreshDefaults.LoadingIndicator(pull, refreshing, Modifier.align(Alignment.TopCenter)) },
        ) {
            LazyVerticalGrid(GRID, Modifier.fillMaxSize().nestedScroll(bar.nestedScrollConnection), contentPadding = listPadding()) {
                if (historyLoaded && recent.isEmpty()) {
                    full("empty") { FirstStart(onSearch, onImport, onRestore) }
                    return@LazyVerticalGrid
                }
                when (val state = suggestions) {
                    Loadable.Idle, Loadable.Loading -> homeSkeleton()
                    is Loadable.Failed -> {
                        sectionTitle("Suggested for you", "title-suggestions-failed")
                        full("suggestions-failed") { Message(state.message, "Try again") { model.loadSuggestions(recent) } }
                    }
                    is Loadable.Ready -> {
                        val mixes = state.value.mixes.filter { it.picks.isNotEmpty() }
                        val picks = state.value.picks
                        val more = state.value.continuation
                        if (mixes.isNotEmpty()) {
                            sectionTitle("Your mixes")
                            full("mixes") {
                                if (mixes.size == 1) MixWideCard(mixes.single(), mixes.single().seed.track.id == selectedMix) { openMix(mixes.single().seed) }
                                else MixCarousel(mixes, selectedMix, openMix)
                            }
                        }
                        full("title-Suggested for you") {
                            LaunchedEffect(state.value) { model.recordShown(state.value) }
                            SuggestedTitle { compact ->
                                if (picks.isNotEmpty()) {
                                    val playAll = { model.play(picks.map { it.track } + more, source = PlaySource.SUGGESTION) }
                                    if (compact) {
                                        WithTooltip("Play all suggestions") {
                                            FilledIconButton(playAll, shapes = IconButtonDefaults.shapes()) {
                                                Icon(painterResource(R.drawable.ic_play_arrow), "Play all suggestions")
                                            }
                                        }
                                    } else {
                                        Button(playAll, shapes = ButtonDefaults.shapes()) {
                                            Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.IconSize))
                                            Text("Play all", Modifier.padding(start = ButtonDefaults.IconSpacing))
                                        }
                                    }
                                }
                            }
                        }
                        if (picks.isEmpty()) full("suggestions-empty") { Message("No suggestions yet.") }
                        else picks(model, picks, null, liked, downloads, player.current?.id, !player.playing, actions, "suggested", PlaySource.SUGGESTION, more = more)
                    }
                }
                sectionTitle("Recently played")
                if (!historyLoaded) full("recent-loading") { RecentSkeleton() } else full("row-recent") {
                    DisposableEffect(recentCards) {
                        if (recentRow.firstVisibleItemIndex == 0) recentRow.requestScrollToItem(0)
                        onDispose {}
                    }
                    LazyRow(state = recentRow, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        itemsIndexed(recentCards, key = { _, (_, key) -> key }) { index, (track) ->
                            TrackCard(track, { if (motion()) recentRow.place(index) else 0f }, Modifier.animateItem(fadeInSpec = fade, placementSpec = move, fadeOutSpec = fade)) { model.play(recentCards.map { it.first }, index, source = PlaySource.LIBRARY) }
                        }
                    }
                }
                if (most.isNotEmpty()) {
                    sectionTitle("Most played")
                    tracks(model, most, liked, downloads, player.current?.id, !player.playing, actions, "most", PlaySource.LIBRARY)
                }
            }
        }
    }
}

internal class RecentKeys {
    private var ids = emptyList<String>()
    private val replays = mutableMapOf<String, Int>()

    fun update(next: List<String>): List<String> {
        var limit = Int.MAX_VALUE
        for (id in next.asReversed()) {
            val old = ids.indexOf(id)
            if (old in 0 until limit) limit = old else if (old >= 0) replays.merge(id, 1, Int::plus)
        }
        ids = next
        return next.map { "$it-${replays[it] ?: 0}" }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OfflineHome(model: MuzikViewModel, modifier: Modifier, openDownloads: () -> Unit, openCollection: (MusicCollection) -> Unit) {
    val downloaded by model.downloadedTracks.collectAsStateWithLifecycle()
    val saved by model.offlineCollections.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    LazyVerticalGrid(GridCells.Fixed(1), modifier, contentPadding = listPadding()) {
        full("offline-note") {
            Surface(
                color = scheme.tertiaryContainer,
                contentColor = scheme.onTertiaryContainer,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(R.drawable.ic_wifi_off), null)
                    Column {
                        Text("You're offline", style = MaterialTheme.typography.titleSmallEmphasized)
                        Text(
                            "Downloads and the saved copies of followed playlists still play. Mixes come back with the connection.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
        sectionTitle("Ready offline")
        val rows = 1 + saved.size
        full("offline-downloads") {
            SegmentedListItem(
                onClick = openDownloads,
                shapes = ListItemDefaults.segmentedShapes(0, rows),
                colors = segmentColors(),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = ListItemDefaults.SegmentedGap),
                leadingContent = {
                    Box(Modifier.size(56.dp).background(scheme.secondaryContainer, MaterialShapes.Cookie4Sided.toShape()), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_download_done), null, tint = scheme.onSecondaryContainer)
                    }
                },
                supportingContent = { Text(count(downloaded.size, "song")) },
            ) { Text("Downloads", style = MaterialTheme.typography.rowTitle) }
        }
        itemsIndexed(saved, key = { _, item -> "offline-${item.collection.id}" }) { index, item ->
            SegmentedListItem(
                onClick = { openCollection(item.collection) },
                shapes = ListItemDefaults.segmentedShapes(index + 1, rows),
                colors = segmentColors(),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = ListItemDefaults.SegmentedGap),
                leadingContent = { Artwork(item.collection.thumbnail, 56.dp) },
                supportingContent = { Text("${item.downloaded} of ${item.size} downloaded", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            ) { Text(item.collection.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle) }
        }
    }
}

private fun LazyGridScope.picks(
    model: MuzikViewModel,
    picks: List<Pick>,
    mix: Track?,
    liked: Set<String>,
    downloads: Map<String, DownloadState>,
    currentId: String?,
    paused: Boolean,
    actions: TrackActions,
    keyPrefix: String,
    source: PlaySource,
    more: List<Track> = emptyList(),
) {
    val tracks = picks.map { it.track } + more
    itemsIndexed(picks, key = { _, pick -> "$keyPrefix-${pick.track.id}" }) { index, pick ->
        TrackRow(
            pick.track, pick.track.id in liked, downloads[pick.track.id], pick.track.id == currentId, actions,
            onClick = { model.play(tracks, index, source = source) },
            paused = paused,
            pick = pick,
            mix = mix,
        )
    }
}

@Composable
private fun SuggestedTitle(action: @Composable (compact: Boolean) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 400.dp
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = if (compact) 8.dp else 16.dp, top = 24.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Suggested for you", style = MaterialTheme.typography.headlineMediumEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
            action(compact)
        }
    }
}

private fun LazyGridScope.homeSkeleton() {
    sectionTitle("Your mixes")
    full("mixes-loading") { CarouselSkeleton(MIX_TARGET, 220.dp, 16.dp, MaterialTheme.typography.titleLargeEmphasized, STACK_PEEK) }
    full("title-suggestions-loading") {
        SuggestedTitle { compact ->
            val width = if (compact) 40.dp else 112.dp
            Skeleton(stringResource(R.string.loading), Modifier.size(width = width + if (compact) 8.dp else 0.dp, height = 48.dp)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = width, height = 40.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape))
                }
            }
        }
    }
    full("suggestions-loading") { PickSkeleton() }
}

@Composable
private fun BoneLine(style: TextStyle, bone: @Composable () -> Unit = {}) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        Text(" ", style = style, modifier = Modifier.alpha(0f))
        bone()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarouselSkeleton(count: Int, size: Dp, inset: Dp, title: TextStyle, peek: Dp = 0.dp) {
    val label = MaterialTheme.colorScheme.surfaceContainerLow
    Skeleton(stringResource(R.string.loading)) {
        HorizontalMultiBrowseCarousel(
            state = rememberCarouselState { count },
            preferredItemWidth = size,
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            userScrollEnabled = false,
            modifier = Modifier.fillMaxWidth().height(size + peek),
        ) {
            Box(Modifier.padding(top = peek).fillMaxSize().maskClip(MaterialTheme.shapes.extraLarge).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                Column(Modifier.align(Alignment.BottomStart).padding(inset)) {
                    BoneLine(title) { Bone(Modifier.fillMaxWidth(0.7f).height(18.dp), color = label) }
                    BoneLine(MaterialTheme.typography.bodySmall) { Bone(Modifier.fillMaxWidth(0.45f).height(10.dp), color = label) }
                }
            }
        }
    }
}

private val PICK_BONES = listOf(0.72f, 0.56f, 0.64f)

@Composable
private fun SongSkeleton(widths: List<Float>, numbered: Boolean = false) {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    Skeleton(stringResource(R.string.loading)) {
        Column {
            widths.forEach { width ->
                ListItem(
                    headlineContent = { BoneLine(MaterialTheme.typography.titleMedium) { Bone(Modifier.fillMaxWidth(width).height(16.dp), color = bone) } },
                    supportingContent = {
                        BoneLine(LocalTextStyle.current) { Bone(Modifier.fillMaxWidth(if (numbered) 0.14f else 0.5f).height(12.dp), color = bone) }
                    },
                    leadingContent = {
                        if (numbered) {
                            Box(Modifier.widthIn(min = trackNumberWidth()), contentAlignment = Alignment.Center) {
                                Bone(Modifier.size(12.dp, 16.dp), color = bone)
                            }
                        } else {
                            Box(Modifier.size(56.dp).background(bone, artworkShape(56.dp)))
                        }
                    },
                    trailingContent = { Box(Modifier.size(48.dp)) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                )
            }
        }
    }
}

@Composable
private fun PickSkeleton() {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    val chip = MaterialTheme.colorScheme.secondaryContainer
    Skeleton(stringResource(R.string.loading)) {
        Column {
            PICK_BONES.forEachIndexed { index, width ->
                ListItem(
                    headlineContent = { BoneLine(MaterialTheme.typography.titleMedium) { Bone(Modifier.fillMaxWidth(width).height(16.dp), color = bone) } },
                    supportingContent = {
                        Column {
                            BoneLine(LocalTextStyle.current) { Bone(Modifier.fillMaxWidth(0.4f).height(12.dp), color = bone) }
                            Box(Modifier.padding(top = 6.dp).fillMaxWidth(PICK_CHIP_BONES[index]).background(chip, CircleShape)) {
                                Text(" ", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(vertical = 3.dp).alpha(0f))
                            }
                        }
                    },
                    leadingContent = { Box(Modifier.size(56.dp).background(bone, artworkShape(56.dp))) },
                    trailingContent = { Box(Modifier.size(48.dp)) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                )
            }
        }
    }
}

private val PICK_CHIP_BONES = listOf(0.62f, 0.5f, 0.34f)

@Composable
private fun RecentSkeleton() {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    Skeleton(stringResource(R.string.loading)) {
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), userScrollEnabled = false) {
            items(8) {
                Column(Modifier.width(144.dp).padding(bottom = 8.dp)) {
                    Box(Modifier.size(144.dp).background(bone, artworkShape(144.dp)))
                    Column(Modifier.padding(top = 8.dp)) {
                        BoneLine(MaterialTheme.typography.titleSmall) { Bone(Modifier.fillMaxWidth(0.8f).height(14.dp), color = bone) }
                        BoneLine(MaterialTheme.typography.titleSmall)
                        BoneLine(MaterialTheme.typography.bodySmall) { Bone(Modifier.fillMaxWidth(0.55f).height(10.dp), color = bone) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MixCarousel(mixes: List<Mix>, selected: String?, open: (Seed) -> Unit) {
    val motion = rememberMotion()
    key(mixes.map { it.seed.track.id }) {
        HorizontalMultiBrowseCarousel(
            state = rememberCarouselState { mixes.size },
            preferredItemWidth = 220.dp,
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth().height(220.dp + STACK_PEEK),
        ) { index ->
            val mix = mixes[index]
            val front = mix.seed.track.thumbnail
            val rear = mix.picks.firstNotNullOfOrNull { pick -> pick.track.thumbnail.takeIf { it != front } }
            if (rear != null) {
                Box(Modifier.fillMaxWidth().height(60.dp).maskClip(StackEdge)) {
                    Artwork(rear, 220.dp, Modifier.fillMaxSize(), shape = RectangleShape)
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)))
                }
            }
            Box(
                Modifier.padding(top = STACK_PEEK).fillMaxSize().maskClip(MaterialTheme.shapes.extraLarge)
                    .clickable(role = Role.Button) { open(mix.seed) }
                    .semantics { if (mix.seed.track.id == selected) stateDescription = "Open" },
            ) {
                Artwork(
                    front,
                    220.dp,
                    Modifier.fillMaxSize().pan { carouselItemDrawInfo.run { if (motion() && maxSize > 0f) 2f * size / maxSize - 1f else 0f } },
                    shape = RectangleShape,
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.75f))))
                if (mix.seed.track.id == selected) Box(Modifier.fillMaxSize().border(4.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraLarge))
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(mix.seed.track.title, style = MaterialTheme.typography.titleLargeEmphasized, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, autoSize = WholeWords(MaterialTheme.typography.titleLargeEmphasized.fontSize, 14.sp))
                    Text("Mix · ${mix.seed.reason.label}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private val STACK_PEEK = 6.dp

private object StackEdge : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(size.width * 0.04f, 0f, size.width * 0.96f, size.height, CornerRadius(with(density) { 24.dp.toPx() })))
}

private data class WholeWords(val max: TextUnit, val min: TextUnit) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        var size = max
        while (size > min && splitsWord(performLayout(constraints, text, size), text.text)) size = (size.value - 1).sp
        return size
    }
}

internal fun splitsWord(layout: TextLayoutResult, text: String) = (0 until layout.lineCount - 1).any {
    val end = layout.getLineEnd(it)
    end in 1 until text.length && !text[end - 1].isWhitespace() && text[end - 1] != '-' && !text[end].isWhitespace()
}

@Composable
private fun MixWideCard(mix: Mix, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick,
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 160.dp).semantics { if (selected) stateDescription = "Open" },
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) BorderStroke(4.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(mix.seed.track.thumbnail, 160.dp, shape = MaterialTheme.shapes.extraLarge)
            Column(Modifier.padding(16.dp)) {
                Text(mix.seed.track.title, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "Mix · ${mix.seed.reason.label} · ${count(mix.picks.size, "song")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MixScreen(model: MuzikViewModel, seed: Seed, actions: TrackActions, onBack: (() -> Unit)?, onSave: (List<Track>) -> Unit) {
    LaunchedEffect(seed.track.id) { model.openMix(seed) }
    val state by model.mix.collectAsStateWithLifecycle()
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val mix = (state as? Loadable.Ready)?.value?.takeIf { it.seed.track.id == seed.track.id }
    val tracks = mix?.picks?.map { it.track }.orEmpty()
    Screen("", onBack) { modifier ->
        LazyVerticalGrid(PAGE, modifier, contentPadding = listPadding()) {
            full("header") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Artwork(seed.track.thumbnail, 200.dp, shape = MaterialShapes.Cookie9Sided.toShape())
                    Text(
                        "${seed.track.title} mix",
                        style = MaterialTheme.typography.headlineMediumEmphasized,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 20.dp).semantics { heading() },
                    )
                    Text(
                        "Built from ${seed.track.title} by ${seed.track.artist}\n${mix?.let { count(it.picks.size, "song") } ?: " "}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            val failed = state as? Loadable.Failed
            when {
                failed != null -> full("failed") { Message(failed.message, "Try again") { model.openMix(seed) } }
                mix == null -> {
                    full("actions-loading") {
                        PlayButtons({}, {}, loading = true) { PlayExtra(R.drawable.ic_playlist_add, "Save as playlist", enabled = false) {} }
                    }
                    sectionTitle("Up next in this mix")
                    full("songs-loading") { SongSkeleton(TOP_SONG_BONES) }
                }
                else -> {
                    full("actions") {
                        PlayButtons(onPlay = { model.play(tracks, source = PlaySource.MIX) }, onShuffle = { model.play(tracks.shuffled(), source = PlaySource.MIX) }, enabled = tracks.isNotEmpty()) {
                            PlayExtra(R.drawable.ic_playlist_add, "Save as playlist", enabled = tracks.isNotEmpty()) { onSave(tracks) }
                        }
                    }
                    sectionTitle("Up next in this mix")
                    if (mix.picks.isEmpty()) full("empty") { Message("You hid every song in this mix.") }
                    else picks(model, mix.picks, seed.track, liked, downloads, player.current?.id, !player.playing, actions, "mix", PlaySource.MIX)
                }
            }
        }
    }
}

@Composable
private fun FirstStart(onSearch: () -> Unit, onImport: () -> Unit, onRestore: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(120.dp).background(MaterialTheme.colorScheme.primaryContainer, MaterialShapes.Sunny.toShape()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_music_note), null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(
            "Start your library",
            style = MaterialTheme.typography.headlineMediumEmphasized,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 32.dp).semantics { heading() },
        )
        Text(
            "Search for a song, or bring in the music you already have.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp).widthIn(max = 320.dp),
        )
        Button(
            onClick = onSearch,
            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
            modifier = Modifier.padding(top = 32.dp).heightIn(ButtonDefaults.MediumContainerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight, hasStartIcon = true),
        ) {
            Icon(painterResource(R.drawable.ic_search), null, Modifier.size(ButtonDefaults.iconSizeFor(ButtonDefaults.MediumContainerHeight)))
            Text("Search music", Modifier.padding(start = 8.dp), style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight))
        }
        FlowRow(
            Modifier.padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onImport) {
                Icon(painterResource(R.drawable.ic_upload), null, Modifier.size(ButtonDefaults.IconSize))
                Text("Import playlist", Modifier.padding(start = 8.dp))
            }
            FilledTonalButton(onRestore) {
                Icon(painterResource(R.drawable.ic_history), null, Modifier.size(ButtonDefaults.IconSize))
                Text("Restore backup", Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun Logo() {
    Icon(painterResource(R.drawable.ic_logo), "Muzik", Modifier.size(36.dp).semantics { heading() }, tint = MaterialTheme.colorScheme.primary)
}

@Composable
private fun CardCover(url: String?, pan: () -> Float) {
    Box(Modifier.size(144.dp).clip(artworkShape(144.dp))) { Artwork(url, 144.dp, Modifier.pan(pan), RectangleShape) }
}

private fun LazyListState.place(index: Int): Float {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return 0f
    return panAmount(item.offset + item.size / 2f, info.viewportStartOffset.toFloat(), info.viewportEndOffset.toFloat())
}

fun panAmount(center: Float, start: Float, end: Float): Float {
    val half = (end - start) / 2f
    return if (half <= 0f) 0f else ((start + half - center) / half).coerceIn(-1f, 1f)
}

@Composable
private fun TrackCard(track: Track, pan: () -> Float, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.width(144.dp).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClickLabel = "Play", onClick = onClick).padding(bottom = 8.dp),
    ) {
        CardCover(track.thumbnail, pan)
        CardText(track.title, track.artist)
    }
}

@Composable
private fun CardText(title: String, subtitle: String) {
    Box(Modifier.padding(top = 8.dp)) {
        Column(Modifier.alpha(0f).clearAndSetSemantics {}) {
            Text("", style = MaterialTheme.typography.titleSmall, minLines = 2)
            Text("", style = MaterialTheme.typography.bodySmall)
        }
        Column {
            Text(title, style = MaterialTheme.typography.cardTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CollectionCard(collection: MusicCollection, pan: () -> Float, onClick: () -> Unit) {
    Column(
        Modifier.width(144.dp).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick).padding(bottom = 8.dp),
    ) {
        CardCover(collection.thumbnail, pan)
        CardText(collection.title, collection.subtitle)
    }
}

@Composable
private fun ArtistCard(artist: Artist, onClick: () -> Unit) {
    Column(
        Modifier.width(112.dp).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick).padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Artwork(artist.thumbnail, 112.dp, Modifier.clip(CircleShape))
        Text(artist.name, style = MaterialTheme.typography.cardTitle, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
    }
}

private const val TOP_SONGS = 5

@Composable
private fun ArtistScreen(model: MuzikViewModel, artist: Artist, actions: TrackActions, onBack: (() -> Unit)?, notify: (String) -> Unit, open: (MusicCollection) -> Unit) {
    LaunchedEffect(artist.id) { model.openArtist(artist) }
    val state by model.artist.collectAsStateWithLifecycle()
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val grid = rememberLazyGridState()
    val hero = heroHeight()
    val motion = rememberMotion()
    val covering = remember { SheetEdge() }
    val covered by remember { derivedStateOf { grid.firstVisibleItemIndex > 0 || covering.top < covering.bar } }
    val bar by animateColorAsState(
        if (covered) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "artist bar",
    )
    val follow = @Composable { FollowIconButton(model, artist.toCollection(), "Following ${artist.name}. New releases download on Wi-Fi.", notify) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        HeroBackdrop(grid, hero) { ArtistPhoto(artist) }
        LazyVerticalGrid(PAGE, Modifier.fillMaxSize(), grid, contentPadding = listPadding()) {
            full("header") {
                Column(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.fillMaxWidth().height(hero).onGloballyPositioned { covering.top = it.boundsInWindow().bottom })
                    Text(
                        artist.name,
                        style = MaterialTheme.typography.displayMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp).semantics { heading() },
                    )
                }
            }
            when (val current = state) {
                Loadable.Idle, Loadable.Loading -> artistSkeleton(follow)
                is Loadable.Failed -> {
                    full("actions") { PlayButtons({}, {}, enabled = false, extra = follow) }
                    full("failed") { Message(current.message, "Try again") { model.openArtist(artist) } }
                }
                is Loadable.Ready -> {
                    val page = current.value
                    full("actions") {
                        PlayButtons(
                            onPlay = { model.play(page.songs, source = PlaySource.COLLECTION) },
                            onShuffle = { model.play(page.songs.shuffled(), source = PlaySource.COLLECTION) },
                            enabled = page.songs.isNotEmpty(),
                            extra = follow,
                        )
                    }
                    if (page.songs.isEmpty() && page.albums.isEmpty()) full("empty") { Message("No songs or albums found for this artist.") }
                    if (page.songs.isNotEmpty()) {
                        artistSection("Top songs", top = 8.dp)
                        full("songs") {
                            SongGroup(model, page.songs, liked, downloads, player.current?.id, !player.playing, actions, PlaySource.COLLECTION, limit = TOP_SONGS)
                        }
                    }
                    if (page.albums.isNotEmpty()) {
                        artistSection("Albums")
                        full("row-albums") {
                            val row = rememberLazyListState()
                            LazyRow(state = row, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                itemsIndexed(page.albums, key = { _, album -> album.id }) { index, album -> CollectionCard(album, { if (motion()) row.place(index) else 0f }) { open(album) } }
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().onGloballyPositioned { covering.bar = it.boundsInWindow().bottom }
                .background(bar).windowInsetsPadding(WindowInsets.statusBars).height(64.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) HeroButton(R.drawable.ic_arrow_back, "Back", covered, onClick = onBack)
        }
    }
}

@Composable
private fun rememberFollowToggle(model: MuzikViewModel, collection: MusicCollection, message: String, notify: (String) -> Unit): Pair<Boolean, (Boolean) -> Unit> {
    val follows by model.follows.collectAsStateWithLifecycle()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val haptics = LocalHapticFeedback.current
    val onChange: (Boolean) -> Unit = { follow ->
        haptics.performHapticFeedback(if (follow) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        if (follow && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        model.toggleFollow(collection)
        if (follow) notify(message)
    }
    return Pair(follows.any { it.id == collection.id }, onChange)
}

private fun followIcon(following: Boolean) = if (following) R.drawable.ic_notifications_active else R.drawable.ic_notifications_outline

@Composable
private fun FollowButton(model: MuzikViewModel, collection: MusicCollection, message: String, notify: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (following, onChange) = rememberFollowToggle(model, collection, message, notify)
    ToggleButton(
        checked = following,
        onCheckedChange = onChange,
        colors = ToggleButtonDefaults.colors(
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
            checkedContainerColor = scheme.secondaryContainer,
            checkedContentColor = scheme.onSecondaryContainer,
        ),
        contentPadding = ButtonDefaults.SmallContentPadding,
        modifier = Modifier.padding(start = 4.dp, end = 8.dp).heightIn(40.dp, 40.dp * LocalDensity.current.fontScale),
    ) {
        Icon(painterResource(followIcon(following)), null, Modifier.size(ButtonDefaults.SmallIconSize))
        Text(if (following) "Following" else "Follow", Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
}

@Composable
private fun FollowIconButton(model: MuzikViewModel, collection: MusicCollection, message: String, notify: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (following, onChange) = rememberFollowToggle(model, collection, message, notify)
    WithTooltip(if (following) "Following" else "Follow") {
        FilledIconToggleButton(
            checked = following,
            onCheckedChange = onChange,
            shapes = IconButtonDefaults.toggleableShapes(),
            modifier = Modifier.size(ButtonDefaults.MediumContainerHeight),
            colors = IconButtonDefaults.filledIconToggleButtonColors(
                containerColor = Color.Transparent,
                contentColor = scheme.onSurface,
                checkedContainerColor = scheme.secondaryContainer,
                checkedContentColor = scheme.onSecondaryContainer,
            ),
        ) { Icon(painterResource(followIcon(following)), "Follow") }
    }
}

private val SHEET_CORNER = 28.dp
private val SHEET_SHADOW = 16.dp
private const val HERO_SHARE = 0.36f
private const val HERO_DIM = 0.24f
private const val HERO_SPEED = 0.5f

private class SheetEdge {
    var top by mutableFloatStateOf(Float.MAX_VALUE)
    var bar by mutableFloatStateOf(0f)
}

@Composable
private fun heroHeight(): Dp =
    (with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } * HERO_SHARE).coerceAtLeast(200.dp)

private fun LazyGridState.scrolled(limit: Float) =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat().coerceAtMost(limit) else limit

@Composable
private fun HeroBackdrop(grid: LazyGridState, height: Dp, picture: @Composable () -> Unit) {
    val surface = MaterialTheme.colorScheme.surface
    val motion = rememberMotion()
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        Modifier.fillMaxWidth().height(height + SHEET_CORNER)
            .graphicsLayer { translationY = -grid.scrolled((height + SHEET_CORNER).toPx()) * if (motion()) HERO_SPEED else 1f }
            .drawWithContent {
                drawContent()
                val limit = height.toPx()
                drawRect(Color.Black.copy(alpha = HERO_DIM * grid.scrolled(limit) / limit))
                val scrim = (statusBar + 24.dp).toPx()
                drawRect(Brush.verticalGradient(listOf(surface.copy(alpha = 0.6f), surface.copy(alpha = 0f)), endY = scrim), size = Size(size.width, scrim))
            },
    ) { picture() }
    Box(
        Modifier.fillMaxSize().drawBehind {
            val corner = SHEET_CORNER.toPx()
            val top = height.toPx() - grid.scrolled(height.toPx() + corner)
            val reach = SHEET_SHADOW.toPx()
            val shadow = Color.Black.copy(alpha = 0.16f)
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, shadow), startY = top - reach, endY = top), Offset(0f, top - reach), Size(size.width, reach))
            drawRect(shadow, Offset(0f, top), Size(size.width, corner))
            val sheet = Size(size.width, size.height - top + corner)
            drawRoundRect(lerp(surface, Color.White, 0.08f), Offset(0f, top), sheet, CornerRadius(corner))
            drawRoundRect(surface, Offset(0f, top + 1.dp.toPx()), sheet, CornerRadius(corner))
        },
    )
}

@Composable
private fun HeroButton(icon: Int, label: String, covered: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val container by animateColorAsState(
        if (covered) Color.Transparent else MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "hero button",
    )
    WithTooltip(label, below = true) {
        FilledTonalIconButton(
            onClick,
            enabled = enabled,
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = container, disabledContainerColor = container),
        ) {
            Icon(painterResource(icon), label)
        }
    }
}

@Composable
private fun ArtistPhoto(artist: Artist) {
    if (artist.thumbnail != null) {
        Artwork(artist.thumbnail, 400.dp, Modifier.fillMaxSize(), shape = RectangleShape)
        return
    }
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer).windowInsetsPadding(WindowInsets.statusBars).padding(bottom = SHEET_CORNER),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(120.dp).background(MaterialTheme.colorScheme.primary, MaterialShapes.Cookie12Sided.toShape()), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_music_note), null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

private fun LazyGridScope.artistSection(title: String, top: Dp = 20.dp) = full("title-$title") {
    Text(
        title,
        style = MaterialTheme.typography.titleLargeEmphasized,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = top, bottom = 8.dp).semantics { heading() },
    )
}

private fun LazyGridScope.artistSkeleton(follow: @Composable () -> Unit) {
    full("actions-loading") { PlayButtons({}, {}, loading = true, extra = follow) }
    artistSection("Top songs", top = 8.dp)
    full("songs-loading") { SongSkeleton(TOP_SONG_BONES) }
    artistSection("Albums")
    full("albums-loading") { RecentSkeleton() }
}

private val TOP_SONG_BONES = listOf(0.62f, 0.48f, 0.7f, 0.54f, 0.66f)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LibraryScreen(model: MuzikViewModel, selected: NavKey?, open: (NavKey) -> Unit, onSearch: () -> Unit) {
    val likes by model.likes.collectAsStateWithLifecycle()
    val downloaded by model.downloadedTracks.collectAsStateWithLifecycle()
    val playlists by model.playlists.collectAsStateWithLifecycle()
    val follows by model.follows.collectAsStateWithLifecycle()
    val statuses by model.followStatuses.collectAsStateWithLifecycle()
    var creating by rememberSaveable { mutableStateOf(false) }
    val import = { model.imports.reset(); open(ImportPlaylistKey) }
    Screen("Library", null, large = true, actions = {
        WithTooltip("Settings", below = true) { IconButton({ open(SettingsKey) }) { Icon(painterResource(R.drawable.ic_settings), "Settings") } }
    }) { modifier ->
        LazyVerticalGrid(GridCells.Fixed(1), modifier, contentPadding = listPadding()) {
            full("collections") {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LibraryCard(
                        "Liked songs", count(likes.size, "song"), R.drawable.ic_favorite, MaterialShapes.Sunny.toShape(),
                        MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer,
                        MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.onTertiary, Modifier.weight(1f),
                    ) { open(LikedKey) }
                    LibraryCard(
                        "Downloads", LocalDownloadInfo.current.value.run { batch?.let { if (online) label else "Waiting for a connection" } } ?: count(downloaded.size, "song"), R.drawable.ic_download_done, MaterialShapes.Cookie4Sided.toShape(),
                        MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer,
                        MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.onSecondary, Modifier.weight(1f),
                    ) { open(DownloadsKey) }
                }
            }
            full("title-Playlists") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val title = MaterialTheme.typography.headlineMediumEmphasized
                    Text("Playlists", style = title, autoSize = WholeWords(title.fontSize, 14.sp), modifier = Modifier.weight(1f).semantics { heading() })
                    if (playlists.isNotEmpty()) {
                        SmallTonalButton("Import", R.drawable.ic_upload, "Import playlist", onClick = import)
                        SmallTonalButton("New", R.drawable.ic_add, "New playlist", primary = true) { creating = true }
                    }
                }
            }
            if (playlists.isEmpty()) {
                full("no-playlists") {
                    EmptyState(MaterialShapes.Clover4Leaf.toShape(), R.drawable.ic_playlist_add, "No playlists yet", "Make one, or bring one from YouTube, Spotify, or a CSV file.") {
                        SmallTonalButton("New playlist", R.drawable.ic_add, "New playlist", primary = true) { creating = true }
                        SmallTonalButton("Import", R.drawable.ic_upload, "Import playlist", onClick = import)
                    }
                }
            }
            itemsIndexed(playlists, key = { _, playlist -> "playlist-${playlist.id}" }) { index, playlist ->
                val tracks by remember(playlist.id) { model.playlistTracks(playlist.id) }.collectAsStateWithLifecycle(emptyList())
                SegmentedListItem(
                    selected = selected == PlaylistKey(playlist.id),
                    onClick = { open(PlaylistKey(playlist.id)) },
                    shapes = ListItemDefaults.segmentedShapes(index, playlists.size),
                    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surface),
                    leadingContent = { Box(Modifier.padding(end = 4.dp)) { PlaylistCover(tracks, 56.dp) } },
                    supportingContent = { Text(listOfNotNull(count(playlist.size, "song"), lengthLabel(tracks)).joinToString(" · ")) },
                ) { Text(playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle) }
            }
            sectionTitle("Following")
            if (follows.isEmpty()) {
                full("no-follows") {
                    EmptyState(MaterialShapes.Cookie9Sided.toShape(), R.drawable.ic_notifications_outline, "Nothing followed yet", "Tap Follow on an album, playlist, or artist. Muzik then downloads new songs.") {
                        SmallTonalButton("Find music", R.drawable.ic_search, "Find music", onClick = onSearch)
                    }
                }
            }
            itemsIndexed(follows, key = { _, collection -> "follow-${collection.id}" }) { index, collection ->
                val artist = collection.kind == CollectionKind.ARTIST
                val status = statuses[collection.id] ?: FollowStatus()
                val fresh = !status.checking && status.checkedAt > 0 && status.added > 0
                SegmentedListItem(
                    selected = ((selected as? CollectionKey)?.collection?.id ?: (selected as? ArtistKey)?.artist?.id) == collection.id,
                    onClick = { open(if (artist) ArtistKey(collection.toArtist()) else CollectionKey(collection)) },
                    shapes = ListItemDefaults.segmentedShapes(index, follows.size),
                    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surface),
                    leadingContent = { Box(Modifier.padding(end = 4.dp)) { Artwork(collection.thumbnail, 56.dp, if (artist) Modifier.clip(CircleShape) else Modifier) } },
                    supportingContent = {
                        Column {
                            val kind = when (collection.kind) {
                                CollectionKind.ALBUM -> "Album"
                                CollectionKind.PLAYLIST -> "Playlist"
                                CollectionKind.ARTIST -> "Artist"
                            }
                            Text(listOf(kind, collection.owner).filter { it.isNotEmpty() }.joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            FollowStatusLine(status)
                        }
                    },
                    trailingContent = if (fresh) {
                        {
                            Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                                Text("${status.added} new", Modifier.padding(horizontal = 4.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    } else {
                        null
                    },
                ) { Text(collection.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle) }
            }
        }
    }
    if (creating) NameDialog("New playlist", confirm = "Create", onDismiss = { creating = false }) {
        model.createPlaylist(it)
        creating = false
    }
}

@Composable
private fun EmptyState(shape: Shape, icon: Int, title: String, text: String, actions: @Composable RowScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(56.dp).background(scheme.primaryContainer, shape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = scheme.onPrimaryContainer)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.rowTitle)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FollowStatusLine(status: FollowStatus) {
    val scheme = MaterialTheme.colorScheme
    val now = System.currentTimeMillis()
    val checked = if (now - status.checkedAt < 60_000) "checked just now" else "checked ${DateUtils.getRelativeTimeSpanString(status.checkedAt, now, DateUtils.MINUTE_IN_MILLIS)}"
    val fresh = !status.checking && status.checkedAt > 0 && status.added > 0
    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        when {
            status.checking -> LoadingIndicator(Modifier.size(16.dp))
            status.checkedAt > 0 -> Icon(painterResource(R.drawable.ic_download_done), null, Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
        }
        Text(
            when {
                status.checking -> "Checking for new songs"
                fresh -> checked.replaceFirstChar { it.uppercase() }
                status.checkedAt > 0 -> "Up to date · $checked"
                else -> "Not checked yet"
            },
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SmallTonalButton(label: String, icon: Int, description: String, primary: Boolean = false, onClick: () -> Unit) {
    val height = ButtonDefaults.ExtraSmallContainerHeight
    val modifier = Modifier.heightIn(height).semantics { contentDescription = description }
    val padding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)
    val content: @Composable RowScope.() -> Unit = {
        Icon(painterResource(icon), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
        Text(label, Modifier.padding(start = 4.dp).clearAndSetSemantics {}, style = ButtonDefaults.textStyleFor(height))
    }
    if (primary) Button(onClick, modifier, contentPadding = padding, content = content) else FilledTonalButton(onClick, modifier, contentPadding = padding, content = content)
}

@Composable
private fun LibraryCard(
    title: String,
    subtitle: String,
    icon: Int,
    iconShape: Shape,
    container: Color,
    content: Color,
    iconContainer: Color,
    iconContent: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Surface(onClick, modifier, shape = RoundedCornerShape(28.dp), color = container, contentColor = content) {
        Row(Modifier.padding(start = 14.dp, end = 8.dp, top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(48.dp).background(iconContainer, iconShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, tint = iconContent)
            }
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmallEmphasized.copy(fontSize = 18.sp, lineHeight = 24.sp),
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 18.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

internal fun count(size: Int, noun: String) = if (size == 1) "1 $noun" else "$size ${noun}s"

private enum class SongSort(val label: String) { Added("Recently added"), Title("Title"), Artist("Artist") }

private fun List<Track>.sortedBy(sort: SongSort): List<Track> = when (sort) {
    SongSort.Added -> this
    SongSort.Title -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    SongSort.Artist -> sortedWith(compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title })
}

@Composable
private fun TrackListScreen(
    model: MuzikViewModel,
    title: String,
    tracks: List<Track>,
    actions: TrackActions,
    onBack: (() -> Unit)?,
    empty: String,
    downloads: Boolean = false,
) {
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val states by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val queue by model.downloadQueue.collectAsStateWithLifecycle()
    val info by LocalDownloadInfo.current
    val haptics = LocalHapticFeedback.current
    val busy = if (downloads) queue.filter { states[it.id] == DownloadState.QUEUED } else emptyList()
    val failed = if (downloads) queue.filter { states[it.id] == DownloadState.FAILED } else emptyList()
    var sort by rememberSaveable { mutableStateOf(SongSort.Added) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf(false) }
    val sorted = remember(tracks, sort) { tracks.sortedBy(sort) }
    val context = LocalContext.current
    val bytes by produceState(0L, tracks, downloads) { value = if (downloads) model.downloadBytes(tracks) else 0L }
    val scheme = MaterialTheme.colorScheme
    Screen("", onBack) { modifier ->
        LazyVerticalGrid(PAGE, modifier, contentPadding = listPadding()) {
            full("header") {
                val size = if (bytes > 0) "${Formatter.formatShortFileSize(context, bytes)} on this phone" else null
                PageHeader(title, listOfNotNull(count(tracks.size, "song"), if (downloads) size else lengthLabel(tracks)).joinToString(" · ")) {
                    val (shape, icon, colors) = if (downloads) {
                        Triple(MaterialShapes.Cookie4Sided, R.drawable.ic_download_done, scheme.secondaryContainer to scheme.onSecondaryContainer)
                    } else {
                        Triple(MaterialShapes.Sunny, R.drawable.ic_favorite, scheme.tertiaryContainer to scheme.onTertiaryContainer)
                    }
                    Box(Modifier.size(160.dp).background(colors.first, shape.toShape()), contentAlignment = Alignment.Center) {
                        Icon(painterResource(icon), null, Modifier.size(64.dp), tint = colors.second)
                    }
                }
            }
            if (tracks.isEmpty() && busy.isEmpty() && failed.isEmpty()) full("empty") { Message(empty) } else {
                if (tracks.isNotEmpty()) full("actions") {
                    PlayButtons(onPlay = { model.play(sorted, source = PlaySource.LIBRARY) }, onShuffle = { model.play(sorted.shuffled(), source = PlaySource.LIBRARY) }) {
                        if (downloads) PlayExtra(R.drawable.ic_more_vert, "More for downloads", menu = true) { menu = true }
                    }
                }
                if (busy.isNotEmpty()) {
                    sectionTitle("In progress")
                    full("download-bar") { DownloadBar(info, "Downloads") }
                    tracks(model, busy, liked, states, player.current?.id, !player.playing, actions, "busy", PlaySource.LIBRARY)
                }
                if (failed.isNotEmpty()) {
                    full("failed-title") {
                        Row(
                            Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Couldn’t download",
                                Modifier.weight(1f).semantics { heading() },
                                style = MaterialTheme.typography.headlineMediumEmphasized,
                            )
                            FilledTonalButton({
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                model.download(failed)
                            }, shapes = ButtonDefaults.shapes()) { Text("Retry all") }
                        }
                    }
                    tracks(model, failed, liked, states, player.current?.id, !player.playing, actions, "failed", PlaySource.LIBRARY)
                }
                if (tracks.isEmpty()) return@LazyVerticalGrid
                if (busy.isNotEmpty() || failed.isNotEmpty()) sectionTitle("Downloaded")
                full("sort") { SortButtons(sort) { sort = it } }
                tracks(model, sorted, liked, states, player.current?.id, !player.playing, actions, "list", PlaySource.LIBRARY)
            }
        }
    }
    if (menu) {
        RecedePage()
        ActionSheet(
            title,
            listOf(sheetAction("Remove all downloads", R.drawable.ic_delete, destructive = true) { removing = true }),
            onDismiss = { menu = false },
            summary = count(tracks.size, "song"),
            icon = painterResource(R.drawable.ic_download_done),
        )
    }
    if (removing) {
        ConfirmDialog(
            "Remove all downloads?",
            "This deletes ${count(tracks.size, "song")} from this phone. They stay in your liked songs and playlists.",
            "Remove",
            { removing = false },
        ) {
            removing = false
            model.removeDownloads(tracks)
        }
    }
}

@Composable
private fun SortButtons(sort: SongSort, onSort: (SongSort) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        SongSort.entries.forEachIndexed { index, option ->
            ToggleButton(
                checked = option == sort,
                onCheckedChange = {
                    if (option != sort) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSort(option)
                },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    SongSort.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = ButtonDefaults.SmallContentPadding,
                modifier = Modifier.heightIn(min = 40.dp),
            ) { Text(option.label, maxLines = 1) }
        }
    }
}

@Composable
private fun PlayButton(onPlay: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val height = ButtonDefaults.MediumContainerHeight
    val label = ButtonDefaults.textStyleFor(height)
    Button(
        onPlay,
        modifier = modifier.heightIn(height),
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
    ) {
        Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
        Text("Play", Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)), style = label, autoSize = WholeWords(label.fontSize, 12.sp))
    }
}

private fun Modifier.boneFace(color: Color) = drawWithContent { drawRoundRect(color, cornerRadius = CornerRadius(size.height / 2)) }

@Composable
private fun PlayButtons(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
    extra: @Composable () -> Unit = {},
) {
    val face = if (loading) Modifier.boneFace(MaterialTheme.colorScheme.surfaceContainerHighest) else Modifier
    val buttons = @Composable {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayExtra(R.drawable.ic_shuffle, "Shuffle", enabled = enabled && !loading, onClick = onShuffle)
            PlayButton(onPlay, Modifier.weight(1f, fill = false).widthIn(min = 132.dp).then(face), enabled && !loading)
            Box(Modifier.size(ButtonDefaults.MediumContainerHeight)) { extra() }
        }
    }
    if (loading) Skeleton(stringResource(R.string.loading)) { buttons() } else buttons()
}

@Composable
private fun PlayExtra(icon: Int, label: String, enabled: Boolean = true, menu: Boolean = false, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    WithTooltip(label) {
        IconButton(
            {
                if (menu) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            },
            modifier = Modifier.size(ButtonDefaults.MediumContainerHeight),
            enabled = enabled,
            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) {
            Icon(painterResource(icon), label)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectionScreen(
    model: MuzikViewModel,
    collection: MusicCollection,
    actions: TrackActions,
    onBack: (() -> Unit)?,
    notify: (String) -> Unit,
    onAddAll: (List<Track>) -> Unit,
) {
    LaunchedEffect(collection.id) { model.openCollection(collection) }
    val state by model.collection.collectAsStateWithLifecycle()
    val follows by model.follows.collectAsStateWithLifecycle()
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val following = follows.any { it.id == collection.id }
    val online by model.online.collectAsStateWithLifecycle()
    val tracks = (state as? Loadable.Ready)?.value.orEmpty()
    val haptics = LocalHapticFeedback.current
    MaterialTheme(colorScheme = rememberArtworkScheme(collection.thumbnail)) {
        val scheme = MaterialTheme.colorScheme
        val grid = rememberLazyGridState()
        val hero = heroHeight()
        val edge = remember { SheetEdge() }
        var titleBottom by remember { mutableFloatStateOf(Float.MAX_VALUE) }
        var playBottom by remember { mutableFloatStateOf(Float.MAX_VALUE) }
        val covered by remember { derivedStateOf { grid.firstVisibleItemIndex > 0 || edge.top < edge.bar } }
        val titled by remember { derivedStateOf { titleBottom < edge.bar } }
        val played by remember { derivedStateOf { playBottom < edge.bar } }
        val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val pop = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val barColor by animateColorAsState(
            if (covered) scheme.primaryContainer else scheme.primaryContainer.copy(alpha = 0f),
            MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "bar color",
        )
        val barTitle = animateFloatAsState(if (titled) 1f else 0f, pop, label = "bar title")
        Box(Modifier.fillMaxSize().background(scheme.background)) {
            HeroBackdrop(grid, hero) { Artwork(collection.thumbnail, 400.dp, Modifier.fillMaxSize(), shape = RectangleShape) }
            LazyVerticalGrid(PAGE, Modifier.fillMaxSize(), state = grid, contentPadding = listPadding()) {
                full("header") {
                    val length = if (online) lengthLabel(tracks) else "${tracks.count { downloads[it.id] == DownloadState.DONE }} downloaded"
                    val songs = if (state is Loadable.Ready) listOfNotNull(count(tracks.size, "song"), length) else emptyList()
                    Column(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.fillMaxWidth().height(hero).onGloballyPositioned { edge.top = it.boundsInWindow().bottom })
                        PageHeader(
                            collection.title,
                            (listOf(collection.owner).filter { it.isNotEmpty() } + songs).joinToString(" · ").ifEmpty { " " },
                            Modifier.onGloballyPositioned { titleBottom = it.boundsInWindow().bottom },
                        )
                    }
                }
                when (val current = state) {
                    Loadable.Idle, Loadable.Loading -> {
                        full("actions-loading") {
                            PlayButtons({}, {}, loading = true) {
                                PlayExtra(R.drawable.ic_download, "Download all", enabled = false) {}
                            }
                        }
                        full("songs-loading") { SongSkeleton(TOP_SONG_BONES, numbered = collection.kind == CollectionKind.ALBUM) }
                    }
                    is Loadable.Failed -> full("failed") { Message(current.message, "Try again") { model.openCollection(collection) } }
                    is Loadable.Ready -> {
                        full("actions") {
                            Box(Modifier.onGloballyPositioned { playBottom = it.boundsInWindow().bottom }) {
                                PlayButtons(
                                    onPlay = { model.play(tracks, source = PlaySource.COLLECTION) },
                                    onShuffle = { model.play(tracks.shuffled(), source = PlaySource.COLLECTION) },
                                    enabled = tracks.isNotEmpty(),
                                ) {
                                    PlayExtra(R.drawable.ic_download, "Download all", enabled = tracks.isNotEmpty()) {
                                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                        model.download(tracks)
                                    }
                                }
                            }
                        }
                        if (following) {
                            full("follow-progress") {
                                val info by LocalDownloadInfo.current
                                val ids = tracks.mapTo(mutableSetOf()) { it.id }
                                val batch = info.batch
                                val active = batch?.active.orEmpty().intersect(ids)
                                if (batch != null && active.isNotEmpty()) {
                                    DownloadBar(info.copy(batch = DownloadBatch(batch.ids.intersect(ids), active)), collection.title)
                                }
                            }
                        }
                        if (tracks.isEmpty()) full("empty") { Message("This collection has no playable tracks.") }
                        tracks(
                            model, tracks, liked, downloads, player.current?.id, !player.playing, actions, "collection", PlaySource.COLLECTION,
                            numbered = collection.kind == CollectionKind.ALBUM, owner = collection.owner,
                        )
                    }
                }
            }
            TopAppBar(
                title = {
                    Text(
                        collection.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            alpha = barTitle.value.coerceIn(0f, 1f)
                            translationY = (1f - barTitle.value) * 10.dp.toPx()
                        }.clearAndSetSemantics {},
                    )
                },
                navigationIcon = {
                    if (onBack != null) HeroButton(R.drawable.ic_arrow_back, "Back", covered, onClick = onBack)
                },
                actions = {
                    AnimatedVisibility(!titled, enter = fadeIn(effects), exit = fadeOut(effects)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HeroButton(R.drawable.ic_playlist_add, "Add all to a playlist", covered, enabled = tracks.isNotEmpty()) { onAddAll(tracks) }
                            FollowButton(
                                model,
                                collection,
                                "Following ${collection.title}. Its songs download now, and new songs download on Wi-Fi.",
                                notify,
                            )
                        }
                    }
                    AnimatedVisibility(played && tracks.isNotEmpty(), enter = scaleIn(pop) + fadeIn(effects), exit = scaleOut(pop) + fadeOut(effects)) {
                        WithTooltip("Play", below = true) {
                            FilledIconButton({ model.play(tracks, source = PlaySource.COLLECTION) }, modifier = Modifier.padding(end = 8.dp), shapes = IconButtonDefaults.shapes()) {
                                Icon(painterResource(R.drawable.ic_play_arrow), "Play ${collection.title}")
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = barColor,
                    navigationIconContentColor = scheme.onPrimaryContainer,
                    titleContentColor = scheme.onPrimaryContainer,
                    actionIconContentColor = scheme.onPrimaryContainer,
                ),
                modifier = Modifier.onGloballyPositioned { edge.bar = it.boundsInWindow().bottom },
            )
        }
    }
}

@Composable
private fun PlaylistEditor(name: String, tracks: List<Track>, onCancel: () -> Unit, onSave: (String, List<Track>) -> Unit) {
    var draftName by rememberSaveable { mutableStateOf(name) }
    val draft = rememberSaveable(
        saver = listSaver(save = { list -> list.map { it.id } }, restore = { ids -> ids.mapNotNull { id -> tracks.find { it.id == id } }.toMutableStateList() }),
    ) { tracks.toMutableStateList() }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var dragged by remember { mutableStateOf<Int?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val back = rememberNavigationEventState(NavigationEventInfo.None)
    var discarding by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val leave = { if (draftName != name || draft.map { it.id } != tracks.map { it.id }) discarding = true else onCancel() }
    NavigationBackHandler(back, isBackEnabled = true, onBackCompleted = leave)
    Screen(
        "Edit playlist",
        null,
        leading = { WithTooltip("Cancel", below = true) { IconButton(leave) { Icon(painterResource(R.drawable.ic_close), "Cancel") } } },
        actions = {
            Button({
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onSave(draftName, draft.toList())
            }, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(end = 8.dp)) { Text("Done") }
        },
    ) { modifier ->
        LazyColumn(modifier, contentPadding = listPadding()) {
            item(key = "name") {
                Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        draftName,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                    )
                    WithTooltip("Rename playlist") {
                        IconButton({ renaming = true }) {
                            Icon(painterResource(R.drawable.ic_edit), "Rename playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item(key = "count") {
                Text(
                    count(draft.size, "song"),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
                )
            }
            itemsIndexed(draft, key = { _, track -> track.id }) { index, track ->
                val moving = dragged == index
                ListItem(
                    headlineContent = { Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle) },
                    supportingContent = { Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WithTooltip("Remove song") {
                                IconButton({
                                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                    draft.removeAt(index)
                                }) {
                                    Icon(painterResource(R.drawable.ic_remove), "Remove ${track.title}", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Artwork(track.thumbnail, 48.dp)
                        }
                    },
                    trailingContent = { Icon(painterResource(R.drawable.ic_drag_handle), null) },
                    colors = ListItemDefaults.colors(
                        containerColor = if (moving) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    modifier = Modifier
                        .padding(start = 16.dp, end = 16.dp, bottom = 2.dp)
                        .pointerInput(index, draft.size) {
                            var slot = index
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    dragged = index
                                    offset = 0f
                                    slot = index
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    offset += amount.y
                                    val next = queueTarget(index, offset, size.height, draft.size)
                                    if (next != slot) {
                                        slot = next
                                        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    }
                                },
                                onDragEnd = {
                                    haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                    draft.add(queueTarget(index, offset, size.height, draft.size), draft.removeAt(index))
                                    dragged = null
                                    offset = 0f
                                },
                                onDragCancel = {
                                    dragged = null
                                    offset = 0f
                                },
                            )
                        }
                        .zIndex(if (moving) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (moving) offset else 0f
                            shadowElevation = if (moving) 8.dp.toPx() else 0f
                            shape = if (moving) RoundedCornerShape(24.dp) else segmentShape(index, draft.size)
                            clip = true
                        }
                        .semantics {
                            customActions = listOfNotNull(
                                if (index > 0) CustomAccessibilityAction("Move up") {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    draft.add(index - 1, draft.removeAt(index))
                                    true
                                } else null,
                                if (index < draft.lastIndex) CustomAccessibilityAction("Move down") {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    draft.add(index + 1, draft.removeAt(index))
                                    true
                                } else null,
                            )
                        },
                )
            }
            item(key = "hint") {
                Text(
                    if (draft.isEmpty()) "This playlist will have no songs." else "Hold a song and drag it to a new place.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }
    }
    if (renaming) NameDialog("Playlist name", draftName, "Save", { renaming = false }) {
        draftName = it.trim().take(100)
        renaming = false
    }
    if (discarding) {
        ConfirmDialog("Discard changes?", "Your changes to $name are not saved.", "Discard", { discarding = false }, cancel = "Keep editing") {
            discarding = false
            onCancel()
        }
    }
}

@Composable
private fun PlaylistScreen(model: MuzikViewModel, id: Long, actions: TrackActions, onBack: (() -> Unit)?, notify: (String) -> Unit, onDeleted: () -> Unit) {
    val tracks by remember(id) { model.playlistTracks(id) }.collectAsStateWithLifecycle(emptyList())
    val playlists by model.playlists.collectAsStateWithLifecycle()
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val name = playlists.find { it.id == id }?.name ?: "Playlist"
    var menu by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    if (editing) {
        PlaylistEditor(name, tracks, onCancel = { editing = false }) { newName, newTracks ->
            model.savePlaylist(id, newName, newTracks)
            editing = false
        }
        return
    }
    Screen("", onBack) { modifier ->
        LazyVerticalGrid(PAGE, modifier, contentPadding = listPadding()) {
            full("header") {
                PageHeader(name, listOfNotNull(count(tracks.size, "song"), lengthLabel(tracks)).joinToString(" · ")) { PlaylistCover(tracks, 240.dp) }
            }
            full("actions") {
                PlayButtons(
                    onPlay = { model.play(tracks, source = PlaySource.LIBRARY) },
                    onShuffle = { model.play(tracks.shuffled(), source = PlaySource.LIBRARY) },
                    enabled = tracks.isNotEmpty(),
                ) {
                    PlayExtra(R.drawable.ic_more_vert, "More for $name", menu = true) { menu = true }
                }
            }
            if (tracks.isEmpty()) full("empty") { Message("Add songs from search with the menu on each song.") }
            tracks(
                model, tracks, liked, downloads, player.current?.id, !player.playing, actions, "playlist", PlaySource.LIBRARY,
                onRemove = { model.removeFromPlaylist(id, it) }, removeLabel = "Remove from playlist",
            )
        }
    }
    if (menu) {
        RecedePage()
        ActionSheet(
            name,
            listOf(
                sheetAction("Rename", R.drawable.ic_edit) { renaming = true },
                sheetAction("Edit playlist", R.drawable.ic_drag_handle) { editing = true },
                sheetAction("Download all", R.drawable.ic_download, enabled = tracks.isNotEmpty()) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    model.download(tracks)
                },
                sheetAction("Delete playlist", R.drawable.ic_delete, destructive = true) { deleting = true },
            ),
            onDismiss = { menu = false },
            summary = listOfNotNull(count(tracks.size, "song"), lengthLabel(tracks)).joinToString(" · "),
            icon = painterResource(R.drawable.ic_queue_music),
            primary = listOf(sheetAction("Play next", R.drawable.ic_queue_play_next, enabled = tracks.isNotEmpty()) {
                model.playNext(tracks)
                notify("$name plays next")
            }),
        )
    }
    if (renaming) NameDialog("Rename playlist", name, "Save", { renaming = false }) {
        model.renamePlaylist(id, it)
        renaming = false
    }
    if (deleting) {
        ConfirmDialog("Delete \"$name\"?", "The songs stay in your liked songs and downloads.", "Delete", { deleting = false }) {
            deleting = false
            model.deletePlaylist(id)
            onDeleted()
        }
    }
}
