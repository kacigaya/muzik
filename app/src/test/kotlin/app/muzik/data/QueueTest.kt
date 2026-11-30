package app.muzik.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QueueTest {
    @get:Rule
    val migrations = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), MuzikDatabase::class.java)

    private val a = Track("aaaaaaaaaa1", "A", "Artist", null, null, 100)
    private val b = Track("aaaaaaaaaa2", "B", "Artist", null, null, 200)

    @Test
    fun migratesFromVersionOneAndKeepsLikes() {
        migrations.createDatabase("migration.db", 1).use { db ->
            db.execSQL("INSERT INTO tracks (id, title, artist, album, thumbnail, durationSeconds) VALUES ('aaaaaaaaaa1', 'A', 'Artist', NULL, NULL, 100)")
            db.execSQL("INSERT INTO likes (trackId, likedAt) VALUES ('aaaaaaaaaa1', 1)")
        }
        migrations.runMigrationsAndValidate("migration.db", 2, true).use { db ->
            db.query("SELECT COUNT(*) FROM likes").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
            db.execSQL("INSERT INTO queue (position, trackId) VALUES (0, 'aaaaaaaaaa1')")
        }
    }

    @Test
    fun savesTheQueueInOrderWithRepeats() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        dao.saveQueue(listOf(b, a, b))
        assertEquals(listOf(b, a, b), dao.queue())
        dao.saveQueue(listOf(a))
        assertEquals(listOf(a), dao.queue())
        dao.saveQueue(emptyList())
        assertEquals(emptyList<Track>(), dao.queue())
        db.close()
    }
}
