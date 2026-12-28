package app.muzik.playback.library

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.test.core.app.ApplicationProvider
import app.muzik.MuzikApp
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Track
import app.muzik.playback.queue.source
import app.muzik.playback.queue.toMediaItem
import app.muzik.playback.queue.toTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(UnstableApi::class)
class LibraryCallbackTest {
    private val app get() = ApplicationProvider.getApplicationContext<MuzikApp>()

    private fun controller(packageName: String, uid: Int, trusted: Boolean) =
        MediaSession.ControllerInfo.createTestOnlyControllerInfo(packageName, 0, uid, 0, 0, trusted, Bundle.EMPTY, true)

    private val track = Track("aaaaaaaaaa1", "First", "Artist", null, null, 120)

    @Test
    fun mediaItemsCarryTheirSource() {
        val item = track.toMediaItem(PlaySource.MIX)
        assertEquals(PlaySource.MIX, MediaItem.fromBundle(item.toBundle()).source)
        assertEquals(track, item.toTrack())
        assertNull(track.toMediaItem().source)
        val extras = item.mediaMetadata.extras!!
        val unknown = Bundle().apply { extras.keySet().forEach { putString(it, "OTHER") } }
        assertNull(MediaItem.Builder().setMediaMetadata(MediaMetadata.Builder().setExtras(unknown).build()).build().source)
    }

    @Test
    fun localItemsKeepTheirSource() {
        val player = ExoPlayer.Builder(app).build()
        val session = MediaSession.Builder(app, player).build()
        try {
            val callback = LibraryCallback(app, CoroutineScope(Dispatchers.Unconfined)) { error("Not used.") }
            val added = callback.onAddMediaItems(
                session,
                controller(app.packageName, app.applicationInfo.uid, trusted = true),
                mutableListOf(track.toMediaItem(PlaySource.SEARCH), track.toMediaItem()),
            ).get()
            assertEquals(listOf(PlaySource.SEARCH, null), added.map { it.source })
        } finally {
            session.release()
            player.release()
        }
    }

    @Test
    fun onlyTheAppAndTrustedAndroidAutoCanBrowse() {
        val auto = 20_001
        val other = 20_002
        shadowOf(app.packageManager).apply {
            setPackagesForUid(auto, AUTO_PACKAGE)
            setPackagesForUid(other, "com.example.player")
        }
        val callback = LibraryCallback(app, CoroutineScope(Dispatchers.Unconfined)) { error("Not used.") }

        assertTrue(callback.canBrowse(controller("com.example.anything", app.applicationInfo.uid, trusted = false)))
        assertTrue(callback.canBrowse(controller(AUTO_PACKAGE, auto, trusted = true)))
        assertFalse(callback.canBrowse(controller(AUTO_PACKAGE, auto, trusted = false)))
        assertFalse(callback.canBrowse(controller(AUTO_PACKAGE, other, trusted = true)))
        assertFalse(callback.canBrowse(controller("com.example.player", other, trusted = true)))
    }
}
