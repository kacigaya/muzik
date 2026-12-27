package app.muzik.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class Playlist(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

data class PlaylistSummary(val id: Long, val name: String, val size: Int)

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

internal data class SongQuery(val title: String, val artist: String)

internal data class ImportMatch(val song: SongQuery, val track: Track?, val searchFailed: Boolean = false)
internal data class ImportReview(val name: String, val matches: List<ImportMatch>, val notice: String? = null)
