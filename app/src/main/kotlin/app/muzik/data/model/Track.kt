package app.muzik.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.text.Normalizer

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
@Entity(
    tableName = "likes",
    foreignKeys = [ForeignKey(Track::class, ["id"], ["trackId"], onDelete = ForeignKey.CASCADE)],
)
data class Like(@PrimaryKey val trackId: String, val likedAt: Long)

val Track.artistKey get() = artist.trim().lowercase()

private val ACCENTS = Regex("\\p{M}+")

internal fun String.searchKey(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD).replace(ACCENTS, "")

fun Track.matches(query: String): Boolean = "$title $artist ${album.orEmpty()}".lowercase().contains(query.trim().lowercase())
