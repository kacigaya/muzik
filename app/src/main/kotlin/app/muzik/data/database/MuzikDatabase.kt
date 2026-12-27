package app.muzik.data.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec
import app.muzik.data.model.Download
import app.muzik.data.model.FollowTrack
import app.muzik.data.model.Hidden
import app.muzik.data.model.Like
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.Play
import app.muzik.data.model.Playlist
import app.muzik.data.model.PlaylistTrack
import app.muzik.data.model.QueueItem
import app.muzik.data.model.Show
import app.muzik.data.model.Track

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
