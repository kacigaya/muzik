package app.muzik.data.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

data class PlayedArtist(val name: String, val thumbnail: String?)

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

data class SourceStat(val source: PlaySource?, val plays: Int, val skips: Int)

data class BlockPlays(@Embedded val track: Track, val plays: Int)

data class SessionPlay(val artist: String, val playedAt: Long, val skipped: Boolean)
