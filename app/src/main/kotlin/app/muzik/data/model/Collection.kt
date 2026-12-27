package app.muzik.data.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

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
