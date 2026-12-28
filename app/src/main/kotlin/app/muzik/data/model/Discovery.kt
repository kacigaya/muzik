package app.muzik.data.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import kotlinx.serialization.Serializable

@Entity(tableName = "shows", primaryKeys = ["trackId", "shownAt", "reason"], indices = [Index("shownAt")])
data class Show(val trackId: String, val shownAt: Long, val reason: String, val fusion: Fusion)

data class ShownPick(val trackId: String, val shows: Int, val lastShown: Long)

data class HitRate(val label: String, val shown: Int, val played: Int, val shows: Int)

data class TrackStats(@Embedded val track: Track, val playCount: Int, val skipCount: Int, val lastPlayed: Long, val liked: Boolean, val score: Double, val likeBonus: Double)

@Serializable
enum class HiddenKind { TRACK, ARTIST }

@Serializable
@Entity(tableName = "hidden", primaryKeys = ["kind", "key"])
data class Hidden(val kind: HiddenKind, val key: String, val title: String, val subtitle: String, val thumbnail: String?, val hiddenAt: Long)

@Serializable
enum class MixReason(val label: String) {
    LATEST("Your last song"),
    LIKED("You liked it"),
    PLAYED("You play it a lot"),
    REDISCOVER("You used to play it"),
    TIME_OF_DAY("You play it at this time of day"),
}

const val NEW_ARTIST_REASON = "NEW_ARTIST"

private const val RRF_K = 10

enum class Fusion(val label: String, val unit: Double) {
    RANK_SUM("Rank sum", 1.0) {
        override fun score(rank: Int, size: Int) = 1.0 - rank.toDouble() / size
    },
    RECIPROCAL("Reciprocal rank", 1.0 / (RRF_K + 1)) {
        override fun score(rank: Int, size: Int) = 1.0 / (RRF_K + 1 + rank)
    };

    abstract fun score(rank: Int, size: Int): Double
}

@Serializable
data class Seed(val track: Track, val reason: MixReason)

data class Pick(val track: Track, val mixes: List<Track>, val favoriteArtist: Boolean, val newArtist: Boolean, val reasons: List<MixReason> = emptyList())

data class Mix(val seed: Seed, val picks: List<Pick>)

data class Recommendations(
    val mixes: List<Mix>,
    val picks: List<Pick>,
    val continuation: List<Track> = emptyList(),
    val fusion: Fusion = Fusion.RANK_SUM,
    val draw: Int = 0,
)

const val HALF_LIFE_MS = 14 * 86_400_000.0
const val LIKE_HALF_LIFE_MS = 90 * 86_400_000.0
