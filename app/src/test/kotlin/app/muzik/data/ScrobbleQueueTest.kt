package app.muzik.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScrobbleQueueTest {
    @Test
    fun retainsOfflineListensThenSendsOnlyTheCurrentAccountsQueue() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).build()
        try {
            val dao = db.music()
            dao.queueListen(PendingListen(account = "active", listenedAt = 1234, title = "Fixture title", artist = "Fixture artist", album = "Fixture album"))
            dao.queueListen(PendingListen(account = "old", listenedAt = 1235, title = "Other account", artist = "Fixture artist", album = null))
            val online = AtomicBoolean(false)
            val submitted = AtomicReference<Triple<String, String?, String>>()
            val http = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                if (!online.get()) throw IOException("Offline fixture")
                val output = Buffer()
                request.body!!.writeTo(output)
                submitted.set(Triple(request.url.host, request.header("Authorization"), output.readUtf8()))
                Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK").body("{}".toResponseBody()).build()
            }.build()
            assertEquals(ListenDelivery.RETRY, sendQueuedListens(dao, http, "active", "fixture-token") { true })
            assertEquals(1, dao.queuedListens("active").size)
            online.set(true)
            assertEquals(ListenDelivery.DONE, sendQueuedListens(dao, http, "active", "fixture-token") { false })
            assertEquals(1, dao.queuedListens("active").size)
            assertEquals(ListenDelivery.DONE, sendQueuedListens(dao, http, "active", "fixture-token") { true })
            val (host, auth, json) = checkNotNull(submitted.get())
            assertEquals("api.listenbrainz.org", host)
            assertEquals("Token fixture-token", auth)
            assertTrue(json.contains("Fixture title"))
            assertTrue(json.contains("Fixture album"))
            assertFalse(json.contains("Other account"))
            assertEquals(emptyList<PendingListen>(), dao.queuedListens("active"))
            assertEquals(1, dao.queuedListens("old").size)
        } finally {
            db.close()
        }
    }
}
