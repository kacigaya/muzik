package app.muzik.data

import androidx.room.Embedded
import androidx.room.Entity
import kotlinx.serialization.Serializable

data class TrackStats(@Embedded val track: Track, val playCount: Int, val skipCount: Int, val lastPlayed: Long, val liked: Boolean, val score: Double, val likeBonus: Double)

@Serializable
enum class HiddenKind { TRACK, ARTIST }

@Serializable
@Entity(tableName = "hidden", primaryKeys = ["kind", "key"])
data class Hidden(val kind: HiddenKind, val key: String, val title: String, val subtitle: String, val thumbnail: String?, val hiddenAt: Long)

@Serializable
enum class MixReason(val label: String) { LATEST("Your last song"), LIKED("You liked it"), PLAYED("You play it a lot"), REDISCOVER("You used to play it") }

@Serializable
data class Seed(val track: Track, val reason: MixReason)

data class Pick(val track: Track, val mixes: List<Track>, val favoriteArtist: Boolean, val newArtist: Boolean)

data class Mix(val seed: Seed, val picks: List<Pick>)

data class Recommendations(val mixes: List<Mix>, val picks: List<Pick>, val continuation: List<Track> = emptyList())

const val RECOMMENDATION_PREFS = "recommendations"
const val LEARN_FROM_SKIPS = "learn_from_skips"
const val NEW_ARTISTS = "new_artists"
const val MIX_TARGET = 4
const val SEED_CANDIDATES = MIX_TARGET * 2
const val SUGGESTED_QUEUE = 50

const val HALF_LIFE_MS = 14 * 86_400_000.0
const val LIKE_HALF_LIFE_MS = 90 * 86_400_000.0
private const val REDISCOVER_AFTER_MS = 30 * 86_400_000L
private const val PER_ARTIST = 2
private const val LESS_PENALTY = 1.5

val Track.artistKey get() = artist.trim().lowercase()

private val TrackStats.disliked get() = !liked && skipCount * 2 > playCount + 1

private val TrackStats.weight get() = score + likeBonus

fun Track.toHidden(kind: HiddenKind, now: Long) = when (kind) {
    HiddenKind.TRACK -> Hidden(kind, id, title, artist, thumbnail, now)
    HiddenKind.ARTIST -> Hidden(kind, artistKey, artist, "", thumbnail, now)
}

fun recommendationSeeds(latest: Track, stats: List<TrackStats>, now: Long): List<Seed> {
    val seeds = (listOf(Seed(latest, MixReason.LATEST)) + stats.map { it to it.weight }.filter { it.second > 0 }.sortedByDescending { it.second }
        .map { (stat) -> Seed(stat.track, if (stat.liked) MixReason.LIKED else MixReason.PLAYED) })
        .distinctBy { it.track.artistKey }
        .take(SEED_CANDIDATES)
    val rediscover = stats.filter { !it.disliked && it.playCount - it.skipCount >= 3 && it.lastPlayed < now - REDISCOVER_AFTER_MS }
        .maxByOrNull { it.playCount - it.skipCount } ?: return seeds
    val first = seeds.take(MIX_TARGET - 1)
    if (first.any { it.track.artistKey == rediscover.track.artistKey }) return seeds
    val spares = seeds.drop(MIX_TARGET - 1).filter { it.track.artistKey != rediscover.track.artistKey }
    return (first + Seed(rediscover.track, MixReason.REDISCOVER) + spares).take(SEED_CANDIDATES)
}

fun recommend(
    radios: List<Pair<Seed, List<Track>>>,
    stats: List<TrackStats>,
    hidden: List<Hidden>,
    exclude: Set<String>,
    newArtists: Boolean = true,
    limit: Int = 3,
): Recommendations {
    val disliked = stats.filter { it.disliked }.mapTo(HashSet()) { it.track.id }
    val hiddenTracks = hidden.filter { it.kind == HiddenKind.TRACK }.mapTo(HashSet()) { it.key }
    val lessArtists = hidden.filter { it.kind == HiddenKind.ARTIST }.mapTo(HashSet()) { it.key }
    val artists = stats.groupBy { it.track.artistKey }.mapValues { (_, tracks) -> tracks.sumOf { it.weight }.coerceIn(-3.0, 3.0) }
    val scores = LinkedHashMap<String, Double>()
    val sources = HashMap<String, MutableList<Track>>()
    val tracks = HashMap<String, Track>()
    for ((seed, radio) in radios) radio.forEachIndexed { rank, track ->
        tracks.putIfAbsent(track.id, track)
        scores[track.id] = (scores[track.id] ?: 0.0) + 1.0 - rank.toDouble() / radio.size
        sources.getOrPut(track.id) { mutableListOf() }.add(seed.track)
    }
    val picks = tracks.mapValues { (id, track) ->
        val affinity = artists[track.artistKey]
        Pick(track, sources.getValue(id).distinctBy { it.id }, (affinity ?: 0.0) >= 1.0, affinity == null)
    }
    val allowed = { track: Track -> track.id !in hiddenTracks && track.id !in disliked }
    val perArtist = HashMap<String, Int>()
    val ranked = scores.keys.map { picks.getValue(it) }
        .filter { allowed(it.track) && it.track.id !in exclude }
        .sortedByDescending { pick ->
            val artist = pick.track.artistKey
            scores.getValue(pick.track.id) + 0.25 * (artists[artist] ?: 0.0) - if (artist in lessArtists) LESS_PENALTY else 0.0
        }
        .filter { perArtist.merge(it.track.artistKey, 1, Int::plus)!! <= PER_ARTIST }
        .toMutableList()
    val chosen = mutableListOf<Pick>()
    val window = minOf(5, limit).coerceAtLeast(2)
    while (chosen.size < limit && ranked.isNotEmpty()) {
        val wantNew = newArtists && chosen.size % window == window - 1 && chosen.takeLast(window - 1).none { it.newArtist }
        val next = ranked.firstOrNull { wantNew && it.newArtist } ?: ranked.first()
        ranked.remove(next)
        chosen += next
    }
    val mixes = radios.map { (seed, radio) -> Mix(seed, radio.filter(allowed).distinctBy { it.id }.map { picks.getValue(it.id) }) }
    return Recommendations(mixes, chosen, ranked.take((SUGGESTED_QUEUE - chosen.size).coerceAtLeast(0)).map { it.track })
}
