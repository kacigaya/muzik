package app.muzik.data

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OpenSourceTest {
    @Test
    fun everyLicenseHasText() {
        val resources = ApplicationProvider.getApplicationContext<Context>().resources
        for (kind in OPEN_SOURCE.keys + LicenseKind.GPL_3) {
            val text = resources.openRawResource(kind.text).bufferedReader().use { it.readText() }
            assertTrue("${kind.title} has no text", text.isNotBlank())
        }
    }

    @Test
    fun noGroupIsEmpty() {
        assertTrue(OPEN_SOURCE.isNotEmpty())
        for ((kind, entries) in OPEN_SOURCE) {
            assertTrue("${kind.title} has no entries", entries.isNotEmpty())
            assertTrue("${kind.title} repeats an entry", entries.map { it.name }.toSet().size == entries.size)
        }
    }
}
