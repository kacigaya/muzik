package app.muzik.data

import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.DeleteTable
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.AutoMigrationSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")
val LIST_ID = Regex("^[A-Za-z0-9_-]{10,200}$")
val CHANNEL_ID = Regex("^UC[A-Za-z0-9_-]{22}$")

@Serializable
@Entity(tableName = "tracks")
data class Track(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String?,
    val thumbnail: String?,
    val durationSeconds: Long,
)

@Serializable
enum class CollectionKind { ALBUM, PLAYLIST, ARTIST }

@Serializable
data class Artist(val id: String, val name: String, val thumbnail: String?)

@Serializable
@Entity(tableName = "follows")
data class MusicCollection(
    @PrimaryKey val id: String,
    val kind: CollectionKind,
    val title: String,
    val subtitle: String,
    val thumbnail: String?,
)

fun Artist.toCollection() = MusicCollection(id, CollectionKind.ARTIST, name, "", thumbnail)

fun MusicCollection.toArtist() = Artist(id, title, thumbnail)

@Entity(
    tableName = "follow_tracks",
    primaryKeys = ["collectionId", "position"],
    foreignKeys = [
        ForeignKey(MusicCollection::class, ["id"], ["collectionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Track::class, ["id"], ["trackId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("trackId")],
)
data class FollowTrack(val collectionId: String, val position: Int, val trackId: String)

data class OfflineCollection(@Embedded val collection: MusicCollection, val size: Int, val downloaded: Int)

@Serializable
@Entity(
    tableName = "likes",
    foreignKeys = [ForeignKey(Track::class, ["id"], ["trackId"], onDelete = ForeignKey.CASCADE)],
)
data class Like(@PrimaryKey val trackId: String, val likedAt: Long)

@Entity(tableName = "playlists")
data class Playlist(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

data class PlaylistSummary(val id: Long, val name: String, val size: Int)

data class PlayedArtist(val name: String, val thumbnail: String?)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(Playlist::class, ["id"], ["playlistId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Track::class, ["id"], ["trackId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("trackId")],
)
data class PlaylistTrack(val playlistId: Long, val trackId: String, val position: Int)

enum class DownloadState { QUEUED, DONE, FAILED }

@Entity(
    tableName = "downloads",
    foreignKeys = [ForeignKey(Track::class, ["id"], ["trackId"], onDelete = ForeignKey.CASCADE)],
)
data class Download(@PrimaryKey val trackId: String, val state: DownloadState, val createdAt: Long, val failure: String? = null)

@Entity(
    tableName = "queue",
    foreignKeys = [ForeignKey(Track::class, ["id"], ["trackId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("trackId")],
)
data class QueueItem(@PrimaryKey val position: Int, val trackId: String, val source: PlaySource? = null)

data class QueuedTrack(@Embedded val track: Track, val source: PlaySource?)

@Serializable
enum class PlaySource(val label: String) {
    SEARCH("Search"),
    LIBRARY("Library"),
    COLLECTION("Albums, playlists, and artists"),
    SUGGESTION("Suggested for you"),
    MIX("Mixes"),
    RADIO("Radio and Autoplay"),
    QUEUE("Play next and Add to queue"),
}

@Entity(
    tableName = "plays",
    foreignKeys = [ForeignKey(Track::class, ["id"], ["trackId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("trackId"), Index("playedAt")],
)
data class Play(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val playedAt: Long,
    @ColumnInfo(defaultValue = "0") val skipped: Boolean = false,
    val source: PlaySource? = null,
)

@Entity(tableName = "shows", primaryKeys = ["trackId", "shownAt", "reason"], indices = [Index("shownAt")])
data class Show(val trackId: String, val shownAt: Long, val reason: String, val fusion: Fusion)

data class ShownPick(val trackId: String, val shows: Int, val lastShown: Long)

data class HitRate(val label: String, val shown: Int, val played: Int, val shows: Int)

data class SourceStat(val source: PlaySource?, val plays: Int, val skips: Int)

data class BlockPlays(@Embedded val track: Track, val plays: Int)

data class SessionPlay(val artist: String, val playedAt: Long, val skipped: Boolean)

private const val HIT = "EXISTS (SELECT 1 FROM plays WHERE plays.trackId = shows.trackId AND plays.source = 'SUGGESTION' " +
    "AND plays.skipped = 0 AND plays.playedAt >= shows.shownAt)"
private const val HIT_COUNTS = "COUNT(DISTINCT trackId) AS shown, COUNT(DISTINCT CASE WHEN $HIT THEN trackId END) AS played, " +
    "COUNT(DISTINCT trackId || ' ' || shownAt) AS shows"

@Dao
interface MusicDao {
    @Upsert
    suspend fun upsertTracks(tracks: List<Track>)

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun track(id: String): Track?

    @Query(
        "SELECT * FROM tracks WHERE id IN (SELECT trackId FROM likes UNION SELECT trackId FROM playlist_tracks " +
            "UNION SELECT trackId FROM downloads WHERE state = 'DONE') ORDER BY title COLLATE NOCASE, id",
    )
    suspend fun libraryTracks(): List<Track>

    suspend fun searchLibrary(query: String): List<Track> {
        val tracks = libraryTracks()
        return withContext(Dispatchers.Default) { tracks.filter { it.matches(query) }.take(50) }
    }

    @Query("SELECT tracks.* FROM tracks JOIN likes ON likes.trackId = tracks.id ORDER BY likes.likedAt DESC")
    fun likes(): Flow<List<Track>>

    @Query("SELECT trackId FROM likes")
    fun likedIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLike(like: Like)

    @Transaction
    suspend fun like(track: Track) {
        upsertTracks(listOf(track))
        insertLike(Like(track.id, System.currentTimeMillis()))
    }

    @Query("DELETE FROM likes WHERE trackId = :id")
    suspend fun unlike(id: String)

    @Query(
        "SELECT playlists.id, playlists.name, COUNT(playlist_tracks.trackId) AS size FROM playlists " +
            "LEFT JOIN playlist_tracks ON playlist_tracks.playlistId = playlists.id " +
            "GROUP BY playlists.id ORDER BY playlists.name COLLATE NOCASE",
    )
    fun playlists(): Flow<List<PlaylistSummary>>

    @Insert
    suspend fun createPlaylist(playlist: Playlist): Long

    @Transaction
    suspend fun createImportedPlaylist(name: String, tracks: List<Track>): Long {
        require(name.isNotBlank() && tracks.isNotEmpty() && tracks.all { VIDEO_ID.matches(it.id) })
        val id = createPlaylist(Playlist(name = name))
        insertMissingTracks(tracks)
        insertPlaylistTracks(tracks.mapIndexed { position, track -> PlaylistTrack(id, track.id, position) })
        return id
    }

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query(
        "SELECT tracks.* FROM tracks JOIN playlist_tracks ON playlist_tracks.trackId = tracks.id " +
            "WHERE playlist_tracks.playlistId = :id ORDER BY playlist_tracks.position",
    )
    fun playlistTracks(id: Long): Flow<List<Track>>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :id")
    suspend fun nextPosition(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistTracks(rows: List<PlaylistTrack>)

    @Transaction
    suspend fun addToPlaylist(id: Long, tracks: List<Track>) {
        upsertTracks(tracks)
        val start = nextPosition(id)
        insertPlaylistTracks(tracks.mapIndexed { index, track -> PlaylistTrack(id, track.id, start + index) })
    }

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeFromPlaylist(playlistId: Long, trackId: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id")
    suspend fun clearPlaylist(id: Long)

    @Transaction
    suspend fun savePlaylist(id: Long, name: String, trackIds: List<String>) {
        require(name.isNotBlank() && trackIds.all { VIDEO_ID.matches(it) })
        renamePlaylist(id, name)
        clearPlaylist(id)
        insertPlaylistTracks(trackIds.distinct().mapIndexed { position, trackId -> PlaylistTrack(id, trackId, position) })
    }

    @Query("SELECT * FROM downloads")
    fun downloads(): Flow<List<Download>>

    @Query(
        "SELECT tracks.* FROM tracks JOIN downloads ON downloads.trackId = tracks.id " +
            "WHERE downloads.state = 'DONE' ORDER BY downloads.createdAt DESC",
    )
    fun downloadedTracks(): Flow<List<Track>>

    @Query(
        "SELECT tracks.* FROM tracks JOIN downloads ON downloads.trackId = tracks.id " +
            "WHERE downloads.state != 'DONE' ORDER BY downloads.createdAt, tracks.id",
    )
    fun unfinishedDownloads(): Flow<List<Track>>

    @Query("SELECT * FROM downloads WHERE trackId = :id")
    suspend fun download(id: String): Download?

    @Upsert
    suspend fun setDownload(download: Download)

    @Query("UPDATE downloads SET state = :state, failure = :failure WHERE trackId = :id")
    suspend fun setDownloadState(id: String, state: DownloadState, failure: String? = null)

    @Query("DELETE FROM downloads WHERE trackId = :id")
    suspend fun removeDownload(id: String)

    @Query("SELECT * FROM follows ORDER BY title COLLATE NOCASE")
    fun follows(): Flow<List<MusicCollection>>

    @Query("SELECT * FROM follows")
    suspend fun followList(): List<MusicCollection>

    @Query("SELECT EXISTS(SELECT 1 FROM follows)")
    fun hasFollows(): Flow<Boolean>

    @Upsert
    suspend fun follow(collection: MusicCollection)

    @Query("DELETE FROM follows WHERE id = :id")
    suspend fun unfollow(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM follows WHERE id = :id)")
    suspend fun isFollowed(id: String): Boolean

    @Query(
        "SELECT tracks.* FROM tracks JOIN follow_tracks ON follow_tracks.trackId = tracks.id " +
            "WHERE follow_tracks.collectionId = :id ORDER BY follow_tracks.position",
    )
    suspend fun followTracks(id: String): List<Track>

    @Query("DELETE FROM follow_tracks WHERE collectionId = :id")
    suspend fun clearFollowTracks(id: String)

    @Insert
    suspend fun insertFollowTracks(rows: List<FollowTrack>)

    @Transaction
    suspend fun saveFollowTracks(id: String, tracks: List<Track>): Boolean {
        if (!isFollowed(id)) return false
        upsertTracks(tracks.distinctBy { it.id })
        clearFollowTracks(id)
        insertFollowTracks(tracks.mapIndexed { position, track -> FollowTrack(id, position, track.id) })
        return true
    }

    @Query(
        "SELECT follows.*, COUNT(follow_tracks.trackId) AS size, COUNT(downloads.trackId) AS downloaded FROM follows " +
            "JOIN follow_tracks ON follow_tracks.collectionId = follows.id " +
            "LEFT JOIN downloads ON downloads.trackId = follow_tracks.trackId AND downloads.state = 'DONE' " +
            "GROUP BY follows.id ORDER BY follows.title COLLATE NOCASE",
    )
    fun offlineCollections(): Flow<List<OfflineCollection>>

    @Query("SELECT tracks.*, queue.source AS source FROM tracks JOIN queue ON queue.trackId = tracks.id ORDER BY queue.position")
    suspend fun queue(): List<QueuedTrack>

    @Query("DELETE FROM queue")
    suspend fun clearQueue()

    @Insert
    suspend fun insertQueue(rows: List<QueueItem>)

    @Insert
    suspend fun insertPlay(play: Play)

    @Transaction
    suspend fun recordPlay(track: Track, playedAt: Long = System.currentTimeMillis(), source: PlaySource? = null) {
        upsertTracks(listOf(track))
        insertPlay(Play(trackId = track.id, playedAt = playedAt, source = source))
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertShows(rows: List<Show>)

    @Query("DELETE FROM shows WHERE shownAt < :before")
    suspend fun pruneShows(before: Long)

    @Transaction
    suspend fun recordShows(rows: List<Show>, keepSince: Long) {
        pruneShows(keepSince)
        insertShows(rows)
    }

    @Query(
        "SELECT trackId, COUNT(DISTINCT shownAt) AS shows, MAX(shownAt) AS lastShown FROM shows WHERE shownAt >= :since " +
            "AND shownAt > COALESCE((SELECT MAX(playedAt) FROM plays WHERE plays.trackId = shows.trackId AND plays.skipped = 0), 0) GROUP BY trackId",
    )
    suspend fun unplayedShows(since: Long): List<ShownPick>

    @Query(
        "SELECT reason AS label, $HIT_COUNTS FROM shows GROUP BY reason ORDER BY reason",
    )
    suspend fun hitRateByReason(): List<HitRate>

    @Query(
        "SELECT fusion AS label, $HIT_COUNTS FROM shows GROUP BY fusion ORDER BY fusion",
    )
    suspend fun hitRateByFusion(): List<HitRate>

    @Query("SELECT source, COUNT(*) AS plays, COALESCE(SUM(skipped), 0) AS skips FROM plays WHERE playedAt >= :since GROUP BY source ORDER BY plays DESC, source")
    suspend fun sourceStats(since: Long): List<SourceStat>

    @Query(
        "SELECT tracks.*, COUNT(*) AS plays FROM plays JOIN tracks ON tracks.id = plays.trackId WHERE plays.skipped = 0 " +
            "AND plays.playedAt >= :since AND ((plays.playedAt + :offsetMs) / 3600000) % 24 IN (:hours) " +
            "GROUP BY tracks.id ORDER BY plays DESC, MAX(plays.playedAt) DESC, tracks.id",
    )
    suspend fun blockPlays(since: Long, offsetMs: Long, hours: List<Int>): List<BlockPlays>

    @Query(
        "SELECT tracks.artist AS artist, plays.playedAt AS playedAt, plays.skipped AS skipped FROM plays " +
            "JOIN tracks ON tracks.id = plays.trackId WHERE plays.playedAt >= :since ORDER BY plays.playedAt DESC, plays.id DESC",
    )
    suspend fun playsSince(since: Long): List<SessionPlay>

    @Query("UPDATE plays SET skipped = 1 WHERE id = (SELECT MAX(id) FROM plays WHERE trackId = :trackId)")
    suspend fun markSkipped(trackId: String)

    @Query("UPDATE plays SET skipped = 0 WHERE skipped = 1")
    suspend fun clearSkips()

    @Query("SELECT COUNT(*) FROM plays JOIN tracks ON tracks.id = plays.trackId WHERE tracks.artist = :artist AND plays.playedAt >= :since")
    suspend fun artistPlayCount(artist: String, since: Long): Int

    @Query("SELECT * FROM hidden ORDER BY hiddenAt DESC")
    fun hidden(): Flow<List<Hidden>>

    @Query("SELECT * FROM hidden")
    suspend fun hiddenList(): List<Hidden>

    @Upsert
    suspend fun hide(hidden: Hidden)

    @Query("DELETE FROM hidden WHERE kind = :kind AND `key` = :key")
    suspend fun unhide(kind: HiddenKind, key: String)

    @Query(
        "SELECT tracks.*, COUNT(plays.id) AS playCount, COALESCE(SUM(plays.skipped), 0) AS skipCount, " +
            "COALESCE(MAX(plays.playedAt), 0) AS lastPlayed, likes.trackId IS NOT NULL AS liked, " +
            "COALESCE(SUM((1.0 - 2.0 * plays.skipped * :learnFromSkips) / (1.0 + MAX(0, :now - plays.playedAt) / :halfLifeMs)), 0.0) AS score, " +
            "COALESCE(3.0 / (1.0 + MAX(0, :now - likes.likedAt) / :likeHalfLifeMs), 0.0) AS likeBonus " +
            "FROM tracks LEFT JOIN plays ON plays.trackId = tracks.id LEFT JOIN likes ON likes.trackId = tracks.id " +
            "WHERE plays.id IS NOT NULL OR likes.trackId IS NOT NULL GROUP BY tracks.id",
    )
    suspend fun trackStats(now: Long, learnFromSkips: Boolean, halfLifeMs: Double = HALF_LIFE_MS, likeHalfLifeMs: Double = LIKE_HALF_LIFE_MS): List<TrackStats>

    @Query(
        "SELECT tracks.* FROM tracks JOIN (SELECT trackId, MAX(playedAt) AS lastPlayed FROM plays GROUP BY trackId) AS p " +
            "ON p.trackId = tracks.id ORDER BY p.lastPlayed DESC LIMIT 20",
    )
    fun recentlyPlayed(): Flow<List<Track>>

    @Query(
        "SELECT tracks.* FROM tracks JOIN (SELECT trackId, COUNT(*) AS n, MAX(playedAt) AS lastPlayed FROM plays GROUP BY trackId) AS p " +
            "ON p.trackId = tracks.id WHERE p.n > 1 ORDER BY p.n DESC, p.lastPlayed DESC LIMIT 10",
    )
    fun mostPlayed(): Flow<List<Track>>

    @Query(
        "SELECT t.artist AS name, (SELECT t2.thumbnail FROM plays p2 JOIN tracks t2 ON t2.id = p2.trackId " +
            "WHERE t2.artist = t.artist AND t2.thumbnail IS NOT NULL ORDER BY p2.playedAt DESC, p2.id DESC LIMIT 1) AS thumbnail " +
            "FROM plays p JOIN tracks t ON t.id = p.trackId WHERE trim(t.artist) != '' " +
            "GROUP BY t.artist ORDER BY COUNT(*) DESC, MAX(p.playedAt) DESC, t.artist LIMIT 10",
    )
    fun playedArtists(): Flow<List<PlayedArtist>>

    @Transaction
    suspend fun saveQueue(tracks: List<Track>, sources: List<PlaySource?> = emptyList()) {
        upsertTracks(tracks.distinctBy { it.id })
        clearQueue()
        insertQueue(tracks.mapIndexed { index, track -> QueueItem(index, track.id, sources.getOrNull(index)) })
    }

    @Query("SELECT * FROM tracks WHERE id IN (SELECT trackId FROM likes UNION SELECT trackId FROM playlist_tracks UNION SELECT trackId FROM plays) ORDER BY id")
    suspend fun backupTracks(): List<Track>

    @Query("SELECT * FROM likes ORDER BY trackId")
    suspend fun backupLikes(): List<Like>

    @Query("SELECT * FROM playlists ORDER BY id")
    suspend fun backupPlaylists(): List<Playlist>

    @Query("SELECT * FROM playlist_tracks ORDER BY playlistId, position, trackId")
    suspend fun backupPlaylistTracks(): List<PlaylistTrack>

    @Query("SELECT trackId, playedAt, skipped, source FROM plays ORDER BY id")
    suspend fun backupPlays(): List<BackupPlay>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingTracks(tracks: List<Track>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun restoreLikes(likes: List<Like>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun restoreFollows(follows: List<MusicCollection>)

    @Insert
    suspend fun restorePlays(plays: List<Play>)

    @Query("SELECT * FROM hidden ORDER BY kind, `key`")
    suspend fun backupHidden(): List<Hidden>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun restoreHidden(items: List<Hidden>)

    suspend fun backupPlaylistContents(): List<BackupPlaylist> {
        val tracks = backupPlaylistTracks().groupBy { it.playlistId }
        return backupPlaylists().map { playlist ->
            BackupPlaylist(playlist.name, tracks[playlist.id].orEmpty().map { it.trackId })
        }
    }

    @Transaction
    suspend fun backupLibrary(): LibraryBackup = LibraryBackup(
        version = BACKUP_VERSION,
        tracks = backupTracks(),
        likes = backupLikes(),
        playlists = backupPlaylistContents(),
        follows = followList(),
        plays = backupPlays(),
        hidden = backupHidden(),
    )

    @Transaction
    suspend fun restoreLibrary(backup: LibraryBackup) {
        insertMissingTracks(backup.tracks)
        restoreLikes(backup.likes)
        restoreFollows(backup.follows)
        for (playlist in backup.playlists.missingFrom(backupPlaylistContents())) {
            val id = createPlaylist(Playlist(name = playlist.name))
            insertPlaylistTracks(playlist.trackIds.mapIndexed { position, trackId ->
                PlaylistTrack(id, trackId, position)
            })
        }
        restorePlays(
            backup.plays.missingFrom(backupPlays()) { it.trackId to it.playedAt }
                .map { Play(trackId = it.trackId, playedAt = it.playedAt, skipped = it.skipped, source = it.source) },
        )
        restoreHidden(backup.hidden)
    }
}

@DeleteTable(tableName = "pending_listens")
class DropPendingListens : AutoMigrationSpec

@Database(
    entities = [Track::class, MusicCollection::class, Like::class, Playlist::class, PlaylistTrack::class, Download::class, QueueItem::class, Play::class, Hidden::class, FollowTrack::class, Show::class],
    version = 7,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5, spec = DropPendingListens::class), AutoMigration(from = 5, to = 6), AutoMigration(from = 6, to = 7)],
)
abstract class MuzikDatabase : RoomDatabase() {
    abstract fun music(): MusicDao
}
