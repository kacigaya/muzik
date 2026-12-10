package app.muzik.playback

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.test.core.app.ApplicationProvider
import app.muzik.MuzikApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertFalse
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
