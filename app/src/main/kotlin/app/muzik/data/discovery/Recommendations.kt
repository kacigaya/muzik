package app.muzik.data.discovery

import app.muzik.data.database.MusicDao
import app.muzik.data.model.BlockPlays
import app.muzik.data.model.Fusion
import app.muzik.data.model.Hidden
import app.muzik.data.model.HiddenKind
import app.muzik.data.model.Mix
import app.muzik.data.model.MixReason
import app.muzik.data.model.Pick
import app.muzik.data.model.Recommendations
import app.muzik.data.model.Seed
import app.muzik.data.model.SessionPlay
import app.muzik.data.model.ShownPick
import app.muzik.data.model.Track
import app.muzik.data.model.TrackStats
import app.muzik.data.model.artistKey
import kotlin.random.Random

const val RECOMMENDATION_PREFS = "recommendations"
const val LEARN_FROM_SKIPS = "learn_from_skips"
const val NEW_ARTISTS = "new_artists"
const val FUSION = "fusion"
const val MIX_TARGET = 4
const val HOME_PICKS = 3
const val SEED_CANDIDATES = MIX_TARGET * 2
const val SUGGESTED_QUEUE = 50

const val SHOWN_WINDOW_MS = 30 * 86_400_000L
const val SHOW_KEEP_MS = 90 * 86_400_000L
const val BLOCK_WINDOW_MS = 28 * 86_400_000L
private const val SESSION_WINDOW_MS = 12 * 3_600_000L
private const val SESSION_GAP_MS = 30 * 60_000L
private const val REDISCOVER_AFTER_MS = 30 * 86_400_000L
private const val SHOWN_HALF_LIFE_MS = 7 * 86_400_000.0
private const val PER_ARTIST = 2
private const val LESS_PENALTY = 1.5
private const val SESSION_PENALTY = 1.0
private const val SHOWN_PENALTY = 0.2
private const val SAMPLE_POOL = 4
private const val BLOCK_MIN_PLAYS = 12
private const val BLOCK_SONG_PLAYS = 3
private val DAY_BLOCKS = listOf((6..11).toList(), (12..16).toList(), (17..20).toList(), listOf(21, 22, 23, 0), (1..5).toList())

private val TrackStats.disliked get() = !liked && skipCount * 2 > playCount + 1

private val TrackStats.weight get() = score + likeBonus

fun Track.toHidden(kind: HiddenKind, now: Long) = when (kind) {
    HiddenKind.TRACK -> Hidden(kind, id, title, artist, thumbnail, now)
    HiddenKind.ARTIST -> Hidden(kind, artistKey, artist, "", thumbnail, now)
}

fun dayBlock(hour: Int): List<Int> = DAY_BLOCKS.first { hour in it }

fun sessionSkippedArtists(plays: List<SessionPlay>, now: Long): Set<String> {
    val skips = HashMap<String, Int>()
    var next = now
    for (play in plays) {
        if (next - play.playedAt > SESSION_GAP_MS) break
        next = play.playedAt
        if (play.skipped) skips.merge(play.artist.trim().lowercase(), 1, Int::plus)
    }
    return skips.filter { (artist, count) -> count >= 2 && artist.isNotEmpty() }.keys
}

suspend fun MusicDao.sessionSkips(now: Long): Set<String> = sessionSkippedArtists(playsSince(now - SESSION_WINDOW_MS), now)

private fun <T> sampleIndex(candidates: List<T>, random: Random?, keep: List<String>, id: (T) -> String): Int {
    val pool = minOf(candidates.size, SAMPLE_POOL)
    if (random == null || pool < 2) return 0
    val ids = candidates.take(pool).map(id)
    keep.firstOrNull { it in ids }?.let { return ids.indexOf(it) }
    var roll = random.nextDouble() * (1..pool).sumOf { 1.0 / it }
    for (index in 0 until pool) {
        roll -= 1.0 / (index + 1)
        if (roll < 0) return index
    }
    return pool - 1
}

fun recommendationSeeds(
    latest: Track,
    stats: List<TrackStats>,
    now: Long,
    timeOfDay: List<BlockPlays> = emptyList(),
    random: Random? = null,
    keep: List<String> = emptyList(),
): List<Seed> {
    val disliked = stats.filter { it.disliked }.mapTo(HashSet()) { it.track.id }
    val ranked = stats.filter { it.weight > 0 }.sortedByDescending { it.weight }
        .map { Seed(it.track, if (it.liked) MixReason.LIKED else MixReason.PLAYED) }
        .distinctBy { it.track.artistKey }
        .filter { it.track.artistKey != latest.artistKey }
    val time = timeOfDay.takeIf { block -> block.sumOf { it.plays } >= BLOCK_MIN_PLAYS }?.firstOrNull {
        it.plays >= BLOCK_SONG_PLAYS && it.track.id !in disliked && it.track.artistKey != latest.artistKey &&
            it.track.artistKey != ranked.firstOrNull()?.track?.artistKey
    }?.let { Seed(it.track, MixReason.TIME_OF_DAY) }
    val old = stats.filter { !it.disliked && it.playCount - it.skipCount >= 3 && it.lastPlayed < now - REDISCOVER_AFTER_MS }
        .maxByOrNull { it.playCount - it.skipCount }?.let { Seed(it.track, MixReason.REDISCOVER) }
    val favorites = ranked.filter { it.track.artistKey != time?.track?.artistKey }.toMutableList()
    val seeds = mutableListOf(Seed(latest, MixReason.LATEST))
    val slots = MIX_TARGET - 1 - listOfNotNull(time, old).size
    repeat(minOf(slots - 1, favorites.size)) { seeds += favorites.removeAt(0) }
    if (favorites.isNotEmpty()) seeds += favorites.removeAt(sampleIndex(favorites, random.takeIf { slots > 1 }, keep) { it.track.id })
    if (time != null) seeds += time
    if (old != null && seeds.none { it.track.artistKey == old.track.artistKey }) {
        seeds += old
        favorites.removeAll { it.track.artistKey == old.track.artistKey }
    }
    return (seeds + favorites).take(SEED_CANDIDATES)
}

fun recommend(
    radios: List<Pair<Seed, List<Track>>>,
    stats: List<TrackStats>,
    hidden: List<Hidden>,
    exclude: Set<String>,
    newArtists: Boolean = true,
    limit: Int = HOME_PICKS,
    shown: List<ShownPick> = emptyList(),
    now: Long = 0,
    sessionSkipped: Set<String> = emptySet(),
    fusion: Fusion = Fusion.RANK_SUM,
    random: Random? = null,
    keep: List<String> = emptyList(),
): Recommendations {
    val disliked = stats.filter { it.disliked }.mapTo(HashSet()) { it.track.id }
    val hiddenTracks = hidden.filter { it.kind == HiddenKind.TRACK }.mapTo(HashSet()) { it.key }
    val lessArtists = hidden.filter { it.kind == HiddenKind.ARTIST }.mapTo(HashSet()) { it.key }
    val artists = stats.groupBy { it.track.artistKey }.mapValues { (_, tracks) -> tracks.sumOf { it.weight }.coerceIn(-3.0, 3.0) }
    val stale = shown.associate { it.trackId to SHOWN_PENALTY * it.shows / (1.0 + (now - it.lastShown).coerceAtLeast(0) / SHOWN_HALF_LIFE_MS) }
    val scores = LinkedHashMap<String, Double>()
    val sources = HashMap<String, MutableList<Seed>>()
    val tracks = HashMap<String, Track>()
    for ((seed, radio) in radios) radio.forEachIndexed { rank, track ->
        tracks.putIfAbsent(track.id, track)
        scores[track.id] = (scores[track.id] ?: 0.0) + fusion.score(rank, radio.size)
        sources.getOrPut(track.id) { mutableListOf() }.add(seed)
    }
    val picks = tracks.mapValues { (id, track) ->
        val affinity = artists[track.artistKey]
        val seeds = sources.getValue(id)
        Pick(track, seeds.map { it.track }.distinctBy { it.id }, (affinity ?: 0.0) >= 1.0, affinity == null, seeds.map { it.reason }.distinct())
    }
    val allowed = { track: Track -> track.id !in hiddenTracks && track.id !in disliked }
    val perArtist = HashMap<String, Int>()
    val ranked = scores.keys.map { picks.getValue(it) }
        .filter { allowed(it.track) && it.track.id !in exclude }
        .sortedByDescending { pick ->
            val artist = pick.track.artistKey
            val adjust = 0.25 * (artists[artist] ?: 0.0) - (if (artist in lessArtists) LESS_PENALTY else 0.0) -
                (if (artist in sessionSkipped) SESSION_PENALTY else 0.0) - (stale[pick.track.id] ?: 0.0)
            scores.getValue(pick.track.id) + fusion.unit * adjust
        }
        .filter { perArtist.merge(it.track.artistKey, 1, Int::plus)!! <= PER_ARTIST }
        .toMutableList()
    val chosen = mutableListOf<Pick>()
    val window = minOf(5, limit).coerceAtLeast(2)
    while (chosen.size < limit && ranked.isNotEmpty()) {
        val wantNew = newArtists && chosen.size % window == window - 1 && chosen.takeLast(window - 1).none { it.newArtist }
        val candidates = ranked.filter { wantNew && it.newArtist }.ifEmpty { ranked }
        val next = candidates[if (chosen.size == limit - 1) sampleIndex(candidates, random, keep) { it.track.id } else 0]
        ranked.remove(next)
        chosen += next
    }
    val mixes = radios.map { (seed, radio) -> Mix(seed, radio.filter(allowed).distinctBy { it.id }.map { picks.getValue(it.id) }) }
    return Recommendations(mixes, chosen, ranked.take((SUGGESTED_QUEUE - chosen.size).coerceAtLeast(0)).map { it.track }, fusion)
}
