package app.muzik.playback.library

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import app.muzik.MuzikApp
import app.muzik.data.model.PlaySource
import app.muzik.data.model.VIDEO_ID
import app.muzik.playback.queue.source
import app.muzik.playback.queue.toMediaItem
import app.muzik.playback.queue.toTrack
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.guava.future

@OptIn(UnstableApi::class)
internal class LibraryCallback(
    private val app: MuzikApp,
    private val scope: CoroutineScope,
    private val resume: suspend () -> MediaSession.MediaItemsWithStartPosition,
) : MediaLibrarySession.Callback {
    private val library = LibraryBrowser(app.dao)

    override fun onGetLibraryRoot(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> = Futures.immediateFuture(
        if (canBrowse(browser)) LibraryResult.ofItem(library.root, params)
        else LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED),
    )

    override fun onGetChildren(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        if (!canBrowse(browser)) return Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED))
        return scope.future {
            val items = library.children(parentId, page, pageSize)
            if (items == null) LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
            else LibraryResult.ofItemList(items, params)
        }
    }

    override fun onGetItem(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> {
        if (!canBrowse(browser)) return Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED))
        return scope.future {
            val item = library.item(mediaId)
            if (item == null) LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
            else LibraryResult.ofItem(item, null)
        }
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>,
    ): ListenableFuture<MutableList<MediaItem>> {
        val isLocal = controller.uid == app.applicationInfo.uid
        if (isLocal && mediaItems.none { it.requestMetadata.searchQuery != null }) return Futures.immediateFuture(
            mediaItems.filter { VIDEO_ID.matches(it.mediaId) }.map { it.toTrack().toMediaItem(it.source) }.toMutableList(),
        )
        if (!canBrowse(controller)) return Futures.immediateFailedFuture(SecurityException())
        return scope.future {
            mediaItems.flatMap { item ->
                val query = item.requestMetadata.searchQuery
                if (query == null) {
                    require(VIDEO_ID.matches(item.mediaId))
                    listOf(requireNotNull(app.dao.track(item.mediaId)).toMediaItem(PlaySource.LIBRARY))
                } else {
                    val matches = if (query.isBlank()) resume().mediaItems else library.search(query)
                    require(matches.isNotEmpty())
                    matches
                }
            }.toMutableList()
        }
    }

    override fun onPlaybackResumption(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        isForPlayback: Boolean,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> =
        if (canBrowse(controller)) scope.future { resume() }
        else Futures.immediateFailedFuture(UnsupportedOperationException())

    internal fun canBrowse(controller: MediaSession.ControllerInfo): Boolean =
        controller.uid == app.applicationInfo.uid ||
            (controller.isTrusted && controller.packageName == AUTO_PACKAGE &&
                app.packageManager.getPackagesForUid(controller.uid)?.contains(AUTO_PACKAGE) == true)
}
