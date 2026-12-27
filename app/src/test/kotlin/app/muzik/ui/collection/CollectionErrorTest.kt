package app.muzik.ui.collection

import android.util.Log
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import app.muzik.MuzikApp
import app.muzik.data.model.CollectionKind
import app.muzik.data.model.MusicCollection
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CollectionErrorTest {
    @Test
    fun logsSafeDetailsAndKeepsTheUserMessage() {
        val store = ViewModelStore()
        val model = MuzikViewModel(ApplicationProvider.getApplicationContext<MuzikApp>())
        store.put("model", model)
        val collection = MusicCollection("OLAK5uy_test", CollectionKind.ALBUM, "Album", "", null)
        try {
            model.collectionTracks = { throw IllegalArgumentException("Invalid collection.") }
            model.openCollection(collection)
            model.collectionTracks = { throw IllegalArgumentException("https://example.com/?token=private person@example.com") }
            model.openCollection(collection)

            assertEquals(
                Loadable.Failed("YouTube did not answer. Check your connection and try again."),
                model.collection.value,
            )
            val logs = ShadowLog.getLogsForTag("MuzikLoad")
            assertEquals(listOf(Log.WARN, Log.WARN), logs.map { it.type })
            assertEquals(
                listOf(
                    "java.lang.IllegalArgumentException: Invalid collection.",
                    "java.lang.IllegalArgumentException: Details omitted.",
                ),
                logs.map { it.msg },
            )
        } finally {
            store.clear()
        }
    }
}
