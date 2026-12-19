package app.muzik.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RecommendationsTest {
    private val now = 100L * 86_400_000
    private fun track(n: Int, artist: String = "Artist $n") = Track("aaaaaaaa%03d".format(n), "Song $n", artist, null, null, 100)
    private fun stats(track: Track, plays: Int, skips: Int = 0, liked: Boolean = false, daysAgo: Int = 0) =
        TrackStats(track, plays, skips, now - daysAgo * 86_400_000L, liked, (plays - 2.0 * skips) / (1 + daysAgo / 14.0), if (liked) 3.0 else 0.0)
    private fun seed(track: Track) = Seed(track, MixReason.PLAYED)
    private fun Recommendations.tracks() = picks.map { it.track }

    @Test
    fun seedsStartWithTheLatestSongAndUseOneSongPerArtist() {
        val latest = track(1, "Mira")
        val sameArtist = track(2, " mira ")
        val loved = track(3, "Ada")
        val old = track(4, "Old")
        val skipped = track(5, "Skip")
        val liked = track(6, "Liked")
        val list = listOf(
            stats(sameArtist, 9),
            stats(loved, 5),
            stats(old, 5, daysAgo = 20),
            stats(skipped, 3, skips = 2),
            stats(liked, 0, liked = true),
        )
        assertEquals(
            listOf(Seed(latest, MixReason.LATEST), Seed(loved, MixReason.PLAYED), Seed(liked, MixReason.LIKED), Seed(old, MixReason.PLAYED)),
            recommendationSeeds(latest, list, now),
        )
    }

    @Test
    fun putsASongYouUsedToPlayInTheLastSeed() {
        val latest = track(1, "Mira")
        val (a, b, c) = (2..4).map { track(it) }
        val old = track(5, "Old")
        val list = listOf(stats(a, 9), stats(b, 8), stats(c, 7), stats(old, 4, skips = 1, daysAgo = 40), stats(track(6), 2, daysAgo = 60))
        assertEquals(
            listOf(Seed(latest, MixReason.LATEST), Seed(a, MixReason.PLAYED), Seed(b, MixReason.PLAYED), Seed(old, MixReason.REDISCOVER)),
            recommendationSeeds(latest, list, now).take(MIX_TARGET),
        )
        val recent = list.dropLast(2) + stats(old, 4, skips = 1, daysAgo = 20)
        assertEquals(listOf(latest, a, b, c), recommendationSeeds(latest, recent, now).take(MIX_TARGET).map { it.track })
        val sameArtist = list.dropLast(2) + stats(track(7, "Artist 2"), 5, daysAgo = 40)
        assertEquals(listOf(latest, a, b, c), recommendationSeeds(latest, sameArtist, now).take(MIX_TARGET).map { it.track })
    }

    @Test
    fun keepsSpareSeedsFromOtherArtistsAfterTheMixes() {
        val latest = track(1, "Mira")
        val others = (2..12).map { track(it) }
        val old = track(20, "Old")
        val list = others.mapIndexed { i, t -> stats(t, 20 - i) } + stats(old, 4, daysAgo = 40)
        val seeds = recommendationSeeds(latest, list, now).map { it.track }
        assertEquals(SEED_CANDIDATES, seeds.size)
        assertEquals(listOf(latest) + others.take(2) + old + others.drop(2).take(SEED_CANDIDATES - MIX_TARGET), seeds)
    }

    @Test
    fun ranksSongsThatSeveralSeedsSuggestAndDropsRecentAndSkippedSongs() {
        val (a, b, c, d, e) = (1..5).map { track(it) }
        val (s1, s2) = listOf(track(8), track(9))
        val result = recommend(
            radios = listOf(seed(s1) to listOf(a, b, c, d), seed(s2) to listOf(c, e, d)),
            stats = listOf(stats(d, 2, skips = 2)),
            hidden = emptyList(),
            exclude = setOf(b.id),
            newArtists = false,
        )
        assertEquals(listOf(c, a, e), result.tracks())
        assertEquals(listOf(s1, s2), result.picks.first().mixes)
        assertEquals(listOf(listOf(a, b, c), listOf(c, e)), result.mixes.map { mix -> mix.picks.map { it.track } })
    }

    @Test
    fun dropsSongsOnlyWhenMostPlaysAreSkipped() {
        val (a, b, c, d) = (1..4).map { track(it) }
        val result = recommend(
            radios = listOf(seed(track(8)) to listOf(a, b, c, d)),
            stats = listOf(stats(a, 1, skips = 1), stats(b, 2, skips = 2), stats(c, 3, skips = 2), stats(d, 4, skips = 3)),
            hidden = emptyList(),
            exclude = emptySet(),
            newArtists = false,
        )
        assertEquals(listOf(a, c), result.mixes.single().picks.map { it.track })
    }

    @Test
    fun favorsArtistsYouPlayAndKeepsTwoSongsPerArtist() {
        val favorite = (1..3).map { track(it, "Favorite") }
        val other = track(4, "Other")
        val result = recommend(
            radios = listOf(seed(track(8)) to listOf(other) + favorite),
            stats = listOf(stats(track(9, "Favorite"), 20)),
            hidden = emptyList(),
            exclude = emptySet(),
            newArtists = false,
        )
        assertEquals(listOf(favorite[0], favorite[1], other), result.tracks())
        assertEquals(listOf(true, true, false), result.picks.map { it.favoriteArtist })
        assertEquals(listOf(false, false, true), result.picks.map { it.newArtist })
    }

    @Test
    fun hidesSongsEverywhereAndRanksArtistsYouSeeLessOfLast() {
        val (a, b, c) = (1..3).map { track(it) }
        val result = recommend(
            radios = listOf(seed(track(8)) to listOf(a, b, c)),
            stats = emptyList(),
            hidden = listOf(b.toHidden(HiddenKind.TRACK, now), a.toHidden(HiddenKind.ARTIST, now)),
            exclude = emptySet(),
            newArtists = false,
        )
        assertEquals(listOf(c, a), result.tracks())
        assertEquals(listOf(a, c), result.mixes.single().picks.map { it.track })
    }

    @Test
    fun keepsOneNewArtistInEveryFiveSuggestions() {
        val known = (1..6).map { track(it, "Known $it") }
        val fresh = track(7, "Fresh")
        val result = recommend(
            radios = listOf(seed(track(8)) to known + fresh),
            stats = known.map { stats(it, 1) },
            hidden = emptyList(),
            exclude = emptySet(),
            limit = 20,
        )
        assertEquals(known.take(4) + fresh + known.drop(4), result.tracks())
        val off = recommend(listOf(seed(track(8)) to known + fresh), known.map { stats(it, 1) }, emptyList(), emptySet(), newArtists = false, limit = 20)
        assertEquals(known + fresh, off.tracks())
    }

    @Test
    fun makesTheThirdSuggestionANewArtistWithTheDefaultLimit() {
        val known = (1..4).map { track(it, "Known $it") }
        val fresh = track(7, "Fresh")
        val radios = listOf(seed(track(8)) to known + fresh)
        assertEquals(known.take(2) + fresh, recommend(radios, known.map { stats(it, 1) }, emptyList(), emptySet()).tracks())
        assertEquals(known.take(1), recommend(radios, known.map { stats(it, 1) }, emptyList(), emptySet(), limit = 1).tracks())
    }

    @Test
    fun continuesWithTheRankedSongsAfterThePicks() {
        val known = (1..4).map { track(it, "Known $it") }
        val fresh = track(7, "Fresh")
        val result = recommend(listOf(seed(track(8)) to known + fresh), known.map { stats(it, 1) }, emptyList(), emptySet())
        assertEquals(known.take(2) + fresh, result.tracks())
        assertEquals(known.drop(2), result.continuation)
    }

    @Test
    fun continuationSkipsHiddenExcludedAndThirdSongsOfAnArtist() {
        val same = (1..3).map { track(it, "Same") }
        val others = (4..9).map { track(it) }
        val result = recommend(
            radios = listOf(seed(track(20)) to others.take(3) + same + others.drop(3)),
            stats = emptyList(),
            hidden = listOf(others[4].toHidden(HiddenKind.TRACK, now)),
            exclude = setOf(others[3].id),
            newArtists = false,
        )
        assertEquals(others.take(3), result.tracks())
        assertEquals(same.take(2) + others[5], result.continuation)
    }

    @Test
    fun continuationStopsAtTheQueueCap() {
        val radio = (1..80).map { track(it) }
        val result = recommend(listOf(seed(track(99)) to radio), emptyList(), emptyList(), emptySet(), newArtists = false)
        assertEquals(radio.take(3), result.tracks())
        assertEquals(radio.subList(3, SUGGESTED_QUEUE), result.continuation)
    }
}
