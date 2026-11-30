package app.muzik.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseTest {
    @get:Rule
    val migrations = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), MuzikDatabase::class.java)

    private val a = Track("aaaaaaaaaa1", "A", "Artist", null, null, 100)
    private val b = Track("aaaaaaaaaa2", "B", "Artist", null, null, 200)
    private val c = Track("aaaaaaaaaa3", "C", "Artist", null, null, 300)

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
    fun migratesFromVersionTwoAndKeepsTheQueue() {
        migrations.createDatabase("migration2.db", 2).use { db ->
            db.execSQL("INSERT INTO tracks (id, title, artist, album, thumbnail, durationSeconds) VALUES ('aaaaaaaaaa1', 'A', 'Artist', NULL, NULL, 100)")
            db.execSQL("INSERT INTO queue (position, trackId) VALUES (0, 'aaaaaaaaaa1')")
        }
        migrations.runMigrationsAndValidate("migration2.db", 3, true).use { db ->
            db.query("SELECT COUNT(*) FROM queue").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
            db.execSQL("INSERT INTO plays (trackId, playedAt) VALUES ('aaaaaaaaaa1', 1)")
        }
    }

    @Test
    fun ranksRecentAndMostPlayedTracks() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        dao.recordPlay(a, 1)
        dao.recordPlay(b, 2)
        dao.recordPlay(a, 3)
        dao.recordPlay(b, 4)
        dao.recordPlay(b, 5)
        assertEquals(listOf(b, a), dao.recentlyPlayed().first())
        assertEquals(listOf(b, a), dao.mostPlayed().first())
        dao.recordPlay(c, 6)
        assertEquals(listOf(c, b, a), dao.recentlyPlayed().first())
        assertEquals(listOf(b, a), dao.mostPlayed().first())
        db.close()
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
