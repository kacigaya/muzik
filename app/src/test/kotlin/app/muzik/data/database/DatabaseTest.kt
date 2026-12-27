package app.muzik.data.database

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import app.muzik.data.discovery.toHidden
import app.muzik.data.model.BackupPlay
import app.muzik.data.model.BackupPlaylist
import app.muzik.data.model.BlockPlays
import app.muzik.data.model.CollectionKind
import app.muzik.data.model.Download
import app.muzik.data.model.DownloadState
import app.muzik.data.model.Fusion
import app.muzik.data.model.HiddenKind
import app.muzik.data.model.HitRate
import app.muzik.data.model.Like
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.OfflineCollection
import app.muzik.data.model.PlaySource
import app.muzik.data.model.PlayedArtist
import app.muzik.data.model.Playlist
import app.muzik.data.model.QueuedTrack
import app.muzik.data.model.SessionPlay
import app.muzik.data.model.Show
import app.muzik.data.model.ShownPick
import app.muzik.data.model.SourceStat
import app.muzik.data.model.Track
import app.muzik.data.model.TrackStats
import app.muzik.data.transfer.decodeBackup
import app.muzik.data.transfer.encode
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
    fun migratesFromVersionThreeAndKeepsPlayHistory() {
        migrations.createDatabase("migration3.db", 3).use { db ->
            db.execSQL("INSERT INTO tracks (id, title, artist, durationSeconds) VALUES ('aaaaaaaaaa1', 'A', 'Artist', 120)")
            db.execSQL("INSERT INTO plays (trackId, playedAt) VALUES ('aaaaaaaaaa1', 42)")
        }
        migrations.runMigrationsAndValidate("migration3.db", 4, true).use { db ->
            db.query("SELECT playedAt FROM plays").use { cursor ->
                cursor.moveToFirst()
                assertEquals(42L, cursor.getLong(0))
            }
            db.query("SELECT COUNT(*) FROM pending_listens").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0))
            }
        }
    }

    @Test
    fun migratesFromVersionFourKeepsPlaysAndDropsQueuedListens() {
        migrations.createDatabase("migration4.db", 4).use { db ->
            db.execSQL("INSERT INTO tracks (id, title, artist, durationSeconds) VALUES ('aaaaaaaaaa1', 'A', 'Artist', 120)")
            db.execSQL("INSERT INTO plays (trackId, playedAt) VALUES ('aaaaaaaaaa1', 42)")
            db.execSQL("INSERT INTO pending_listens (account, listenedAt, title, artist) VALUES ('user', 42, 'A', 'Artist')")
        }
        migrations.runMigrationsAndValidate("migration4.db", 5, true).use { db ->
            db.query("SELECT playedAt, skipped FROM plays").use { cursor ->
                cursor.moveToFirst()
                assertEquals(42L, cursor.getLong(0))
                assertEquals(0, cursor.getInt(1))
            }
            db.execSQL("INSERT INTO hidden (kind, `key`, title, subtitle, hiddenAt) VALUES ('ARTIST', 'artist', 'Artist', '', 1)")
            db.query("SELECT COUNT(*) FROM sqlite_master WHERE name = 'pending_listens'").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0))
            }
        }
    }

    @Test
    fun countsPlaysSkipsAndLikesPerTrack() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        dao.recordPlay(a, 1)
        dao.recordPlay(a, 2)
        dao.markSkipped(a.id)
        dao.recordPlay(b, 3)
        dao.like(c)
        dao.upsertTracks(listOf(Track("aaaaaaaaaa4", "D", "Artist", null, null, 100)))
        assertEquals(
            listOf(TrackStats(a, 2, 1, 2, false, 0.0, 0.0), TrackStats(b, 1, 0, 3, false, 1.0, 0.0), TrackStats(c, 0, 0, 0, true, 0.0, 3.0)),
            dao.trackStats(now = 3, learnFromSkips = true, halfLifeMs = 1e18).sortedBy { it.track.id },
        )
        assertEquals(2.0, dao.trackStats(now = 3, learnFromSkips = false, halfLifeMs = 1e18).first { it.track == a }.score, 0.0)
        assertEquals(listOf(BackupPlay(a.id, 1), BackupPlay(a.id, 2, skipped = true), BackupPlay(b.id, 3)), dao.backupPlays())
        db.close()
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
    fun fadesEachPlayByItsOwnAge() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        val day = 86_400_000L
        val now = 400 * day
        repeat(100) { dao.recordPlay(a, now - 364 * day) }
        dao.recordPlay(a, now)
        dao.recordPlay(b, now - 14 * day)
        val stats = dao.trackStats(now, learnFromSkips = true).associateBy { it.track }
        assertEquals(1.0 + 100 / 27.0, stats.getValue(a).score, 1e-9)
        assertEquals(0.5, stats.getValue(b).score, 1e-9)
        dao.insertLike(Like(a.id, now))
        dao.insertLike(Like(b.id, now - 90 * day))
        val liked = dao.trackStats(now, learnFromSkips = true).associateBy { it.track }
        assertEquals(3.0, liked.getValue(a).likeBonus, 1e-9)
        assertEquals(1.5, liked.getValue(b).likeBonus, 1e-9)
        db.close()
    }

    @Test
    fun ranksPlayedArtistsWithTheirNewestCover() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        val old = Track("bbbbbbbbbb1", "Old", "Mira", null, "old.jpg", 100)
        val new = Track("bbbbbbbbbb2", "New", "Mira", null, "new.jpg", 100)
        val other = Track("bbbbbbbbbb3", "Other", "Ada", null, "ada.jpg", 100)
        val blank = Track("bbbbbbbbbb4", "Blank", " ", null, null, 100)
        dao.recordPlay(other, 1)
        dao.recordPlay(old, 2)
        dao.recordPlay(new, 3)
        dao.recordPlay(blank, 4)
        assertEquals(listOf(PlayedArtist("Mira", "new.jpg"), PlayedArtist("Ada", "ada.jpg")), dao.playedArtists().first())
        dao.recordPlay(other, 5)
        dao.recordPlay(other, 6)
        assertEquals(listOf("Ada", "Mira"), dao.playedArtists().first().map { it.name })
        db.close()
    }

    @Test
    fun searchesTheLibraryWithoutAsciiOnlyCase() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        val joga = Track("cccccccccc1", "JÓGA", "Björk", "Homogenic", null, 100)
        val other = Track("cccccccccc2", "Hunter", "Björk", null, null, 100)
        dao.like(joga)
        dao.upsertTracks(listOf(other))
        assertEquals(listOf(joga), dao.searchLibrary(" jóga "))
        assertEquals(listOf(joga), dao.searchLibrary("HOMOGENIC"))
        assertEquals(emptyList<Track>(), dao.searchLibrary("hunter"))
        db.close()
    }

    @Test
    fun savesAnEditedPlaylistInOneStep() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        val id = dao.createPlaylist(Playlist(name = "Road trip"))
        dao.addToPlaylist(id, listOf(a, b, c))
        dao.savePlaylist(id, "Night drive", listOf(c.id, a.id))
        assertEquals(listOf(c, a), dao.playlistTracks(id).first())
        assertEquals("Night drive", dao.playlists().first().single().name)
        assertEquals(b, dao.track(b.id))
        db.close()
    }

    @Test
    fun savesTheQueueInOrderWithRepeats() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        dao.saveQueue(listOf(b, a, b), listOf(PlaySource.MIX, null, PlaySource.QUEUE))
        assertEquals(listOf(QueuedTrack(b, PlaySource.MIX), QueuedTrack(a, null), QueuedTrack(b, PlaySource.QUEUE)), dao.queue())
        dao.saveQueue(listOf(a))
        assertEquals(listOf(QueuedTrack(a, null)), dao.queue())
        dao.saveQueue(emptyList())
        assertEquals(emptyList<QueuedTrack>(), dao.queue())
        db.close()
    }

    @Test
    fun mergesTheLibraryAndKeepsExistingDataWhenRetried() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val follow = MusicCollection("PLplaylist000001", CollectionKind.PLAYLIST, "Mix", "", null)
        val source = Room.inMemoryDatabaseBuilder(context, MuzikDatabase::class.java).build()
        val backup = try {
            val dao = source.music()
            dao.like(a)
            val playlist = dao.createPlaylist(Playlist(name = "Mix"))
            dao.addToPlaylist(playlist, listOf(b, a))
            dao.follow(follow)
            dao.recordPlay(b, 1)
            dao.recordPlay(b, 1, PlaySource.MIX)
            dao.markSkipped(b.id)
            dao.hide(c.toHidden(HiddenKind.ARTIST, 1))
            dao.setDownload(Download(a.id, DownloadState.DONE, 1))
            dao.saveQueue(listOf(c))
            dao.backupLibrary().encode().inputStream().decodeBackup().library
        } finally {
            source.close()
        }
        val dest = Room.inMemoryDatabaseBuilder(context, MuzikDatabase::class.java).build()
        try {
            val dao = dest.music()
            val original = a.copy(title = "Existing title")
            dao.like(original)
            dao.follow(follow.copy(title = "Existing follow"))
            val existing = dao.createPlaylist(Playlist(name = "Mix"))
            dao.addToPlaylist(existing, listOf(c))
            dao.recordPlay(b, 1)
            val likeTime = dao.backupLikes().single().likedAt
            repeat(2) { dao.restoreLibrary(backup) }
            assertEquals(listOf(original), dao.likes().first())
            assertEquals(likeTime, dao.backupLikes().single().likedAt)
            assertEquals(listOf(BackupPlaylist("Mix", listOf(c.id)), BackupPlaylist("Mix", listOf(b.id, a.id))), dao.backupPlaylistContents())
            assertEquals(listOf(follow.copy(title = "Existing follow")), dao.followList())
            assertEquals(listOf(BackupPlay(b.id, 1), BackupPlay(b.id, 1, skipped = true, source = PlaySource.MIX)), dao.backupPlays())
            assertEquals(listOf(c.toHidden(HiddenKind.ARTIST, 1)), dao.backupHidden())
            assertEquals(emptyList<Download>(), dao.downloads().first())
            assertEquals(emptyList<QueuedTrack>(), dao.queue())
        } finally {
            dest.close()
        }
    }

    @Test
    fun importsTracksInOrderAndKeepsExistingAlbumMetadata() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).build()
        try {
            val dao = db.music()
            val albumTrack = a.copy(album = "Existing album")
            dao.like(albumTrack)
            val id = dao.createImportedPlaylist("Imported mix", listOf(b, a, c))
            assertEquals(listOf(b, albumTrack, c), dao.playlistTracks(id).first())
            assertEquals(listOf(albumTrack), dao.likes().first())
        } finally {
            db.close()
        }
    }

    @Test
    fun migratesFromVersionFiveAndKeepsFollows() {
        migrations.createDatabase("migration5.db", 5).use { db ->
            db.execSQL("INSERT INTO tracks (id, title, artist, durationSeconds) VALUES ('aaaaaaaaaa1', 'A', 'Artist', 120)")
            db.execSQL("INSERT INTO follows (id, kind, title, subtitle) VALUES ('PLfollowed01', 'PLAYLIST', 'Road trip', '')")
        }
        migrations.runMigrationsAndValidate("migration5.db", 6, true).use { db ->
            db.execSQL("INSERT INTO follow_tracks (collectionId, position, trackId) VALUES ('PLfollowed01', 0, 'aaaaaaaaaa1')")
            db.query("SELECT COUNT(*) FROM follows").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
        }
    }

    @Test
    fun migratesFromVersionSixAndKeepsTheLibrary() {
        migrations.createDatabase("migration6.db", 6).use { db ->
            db.execSQL("INSERT INTO tracks (id, title, artist, durationSeconds) VALUES ('aaaaaaaaaa1', 'A', 'Artist', 120)")
            db.execSQL("INSERT INTO plays (trackId, playedAt, skipped) VALUES ('aaaaaaaaaa1', 42, 1)")
            db.execSQL("INSERT INTO likes (trackId, likedAt) VALUES ('aaaaaaaaaa1', 43)")
            db.execSQL("INSERT INTO hidden (kind, `key`, title, subtitle, hiddenAt) VALUES ('ARTIST', 'artist', 'Artist', '', 44)")
            db.execSQL("INSERT INTO queue (position, trackId) VALUES (0, 'aaaaaaaaaa1')")
        }
        migrations.runMigrationsAndValidate("migration6.db", 7, true).use { db ->
            db.query(
                "SELECT playedAt, skipped, likedAt, hiddenAt, position, plays.source, queue.source FROM tracks " +
                    "JOIN plays ON plays.trackId = tracks.id JOIN likes ON likes.trackId = tracks.id " +
                    "JOIN queue ON queue.trackId = tracks.id JOIN hidden",
            ).use { cursor ->
                assertEquals(1, cursor.count)
                cursor.moveToFirst()
                assertEquals(listOf(42L, 1L, 43L, 44L, 0L), (0..4).map(cursor::getLong))
                assertEquals(listOf(true, true), (5..6).map(cursor::isNull))
            }
            db.execSQL("INSERT INTO shows (trackId, shownAt, reason, fusion) VALUES ('aaaaaaaaaa2', 1, 'LATEST', 'RANK_SUM')")
        }
    }

    @Test
    fun keepsThePlaySource() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        dao.recordPlay(a, 1, PlaySource.MIX)
        dao.recordPlay(b, 2)
        assertEquals(listOf(BackupPlay(a.id, 1, source = PlaySource.MIX), BackupPlay(b.id, 2)), dao.backupPlays())
        db.close()
    }

    @Test
    fun countsShowsSinceTheLatestPlay() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        dao.recordPlay(a, 20)
        dao.recordPlay(b, 10)
        dao.markSkipped(b.id)
        dao.insertShows(
            listOf(
                Show(a.id, 15, "LATEST", Fusion.RANK_SUM),
                Show(a.id, 20, "LATEST", Fusion.RANK_SUM),
                Show(a.id, 30, "LATEST", Fusion.RANK_SUM),
                Show(a.id, 30, "LIKED", Fusion.RANK_SUM),
                Show(a.id, 40, "LATEST", Fusion.RANK_SUM),
                Show(b.id, 9, "LATEST", Fusion.RANK_SUM),
                Show(b.id, 10, "LATEST", Fusion.RANK_SUM),
                Show(c.id, 9, "LATEST", Fusion.RANK_SUM),
            ),
        )
        assertEquals(listOf(ShownPick(a.id, 2, 40), ShownPick(b.id, 1, 10)), dao.unplayedShows(10).sortedBy { it.trackId })
        db.close()
    }

    @Test
    fun countsOnlyUnskippedSuggestionPlaysAsHits() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        val d = Track("aaaaaaaaaa4", "D", "Artist", null, null, 100)
        dao.insertShows(
            listOf(
                Show(a.id, 10, "LATEST", Fusion.RANK_SUM),
                Show(a.id, 11, "LATEST", Fusion.RECIPROCAL),
                Show(a.id, 10, "LIKED", Fusion.RANK_SUM),
                Show(b.id, 10, "LATEST", Fusion.RANK_SUM),
                Show(c.id, 10, "LATEST", Fusion.RANK_SUM),
                Show(d.id, 10, "LIKED", Fusion.RECIPROCAL),
            ),
        )
        dao.recordPlay(a, 10, PlaySource.SUGGESTION)
        dao.recordPlay(b, 12, PlaySource.SUGGESTION)
        dao.markSkipped(b.id)
        dao.recordPlay(c, 9, PlaySource.SUGGESTION)
        dao.recordPlay(d, 12, PlaySource.RADIO)
        assertEquals(listOf(HitRate("LATEST", 3, 1, 4), HitRate("LIKED", 2, 1, 2)), dao.hitRateByReason())
        assertEquals(listOf(HitRate("RANK_SUM", 3, 1, 3), HitRate("RECIPROCAL", 2, 0, 2)), dao.hitRateByFusion())
        db.close()
    }

    @Test
    fun countsPlaysAndSkipsPerSource() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        dao.recordPlay(a, 9, PlaySource.RADIO)
        dao.recordPlay(a, 10, PlaySource.MIX)
        dao.recordPlay(b, 11, PlaySource.MIX)
        dao.markSkipped(b.id)
        dao.recordPlay(c, 12)
        assertEquals(listOf(SourceStat(PlaySource.MIX, 2, 1), SourceStat(null, 1, 0)), dao.sourceStats(10))
        db.close()
    }

    @Test
    fun ranksPlaysInTheLocalHours() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        val hour = 3_600_000L
        dao.recordPlay(a, hour)
        dao.recordPlay(a, 24 * hour)
        dao.recordPlay(a, 47 * hour)
        dao.recordPlay(b, 47 * hour + 1)
        dao.recordPlay(c, 34 * hour)
        dao.recordPlay(b, 47 * hour + 2)
        dao.markSkipped(b.id)
        val hours = listOf(23, 0, 1)
        assertEquals(listOf(BlockPlays(a, 2), BlockPlays(b, 1)), dao.blockPlays(10 * hour, 0, hours))
        assertEquals(listOf(BlockPlays(b, 1), BlockPlays(a, 1)), dao.blockPlays(10 * hour, 2 * hour, hours))
        assertEquals(listOf(BlockPlays(c, 1)), dao.blockPlays(10 * hour, -10 * hour, hours))
        db.close()
    }

    @Test
    fun listsRecentPlaysNewestFirst() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        dao.recordPlay(a, 9)
        dao.recordPlay(a.copy(artist = "Ada"), 10)
        dao.recordPlay(b.copy(artist = "Mira"), 11)
        dao.recordPlay(c, 11)
        dao.markSkipped(c.id)
        assertEquals(listOf(SessionPlay("Artist", 11, true), SessionPlay("Mira", 11, false), SessionPlay("Ada", 10, false)), dao.playsSince(10))
        db.close()
    }

    @Test
    fun dropsOldShowsWhenRecordingNewOnes() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        dao.recordShows(listOf(Show(a.id, 1, "LATEST", Fusion.RANK_SUM), Show(b.id, 2, "LATEST", Fusion.RANK_SUM)), 0)
        dao.recordShows(listOf(Show(c.id, 3, "LATEST", Fusion.RANK_SUM)), 2)
        assertEquals(listOf(ShownPick(b.id, 1, 2), ShownPick(c.id, 1, 3)), dao.unplayedShows(0).sortedBy { it.trackId })
        db.close()
    }

    @Test
    fun keepsASavedCopyOfEachFollowedCollection() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        val road = MusicCollection("PLfollowed01", CollectionKind.PLAYLIST, "Road trip", "", null)
        assertEquals(false, dao.saveFollowTracks(road.id, listOf(a)))
        assertEquals(emptyList<Track>(), dao.followTracks(road.id))
        dao.follow(road)
        assertEquals(true, dao.saveFollowTracks(road.id, listOf(c, a, b)))
        dao.saveFollowTracks(road.id, listOf(b, a, b))
        dao.setDownload(Download(b.id, DownloadState.DONE, 1))
        dao.setDownload(Download(a.id, DownloadState.QUEUED, 1))
        assertEquals(listOf(b, a, b), dao.followTracks(road.id))
        assertEquals(listOf(OfflineCollection(road, 3, 2)), dao.offlineCollections().first())
        dao.setDownloadState(a.id, DownloadState.FAILED, "Connection dropped")
        assertEquals("Connection dropped", dao.download(a.id)?.failure)
        dao.setDownloadState(a.id, DownloadState.QUEUED)
        assertEquals(null, dao.download(a.id)?.failure)
        dao.unfollow(road.id)
        assertEquals(emptyList<Track>(), dao.followTracks(road.id))
        assertEquals(emptyList<OfflineCollection>(), dao.offlineCollections().first())
        db.close()
    }

    @Test
    fun reportsWhetherAnyCollectionIsFollowed() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MuzikDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.music()
        assertEquals(false, dao.hasFollows().first())
        dao.follow(MusicCollection("OLAK5uy_album0001", CollectionKind.ALBUM, "Album", "", null))
        assertEquals(true, dao.hasFollows().first())
        dao.unfollow("OLAK5uy_album0001")
        assertEquals(false, dao.hasFollows().first())
        db.close()
    }
}
