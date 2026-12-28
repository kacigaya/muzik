package app.muzik.data.discovery

import app.muzik.data.model.BlockPlays
import app.muzik.data.model.Fusion
import app.muzik.data.model.Hidden
import app.muzik.data.model.HiddenKind
import app.muzik.data.model.MixReason
import app.muzik.data.model.Recommendations
import app.muzik.data.model.Seed
import app.muzik.data.model.SessionPlay
import app.muzik.data.model.ShownPick
import app.muzik.data.model.Track
import app.muzik.data.model.TrackStats
import app.muzik.data.model.artistKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RecommendationsTest {
    private val now = 100L * 86_400_000
    private fun track(n: Int, artist: String = "Artist $n") = Track("aaaaaaaa%03d".format(n), "Song $n", artist, null, null, 100)
    private fun stats(track: Track, plays: Int, skips: Int = 0, liked: Boolean = false, daysAgo: Int = 0) =
        TrackStats(track, plays, skips, now - daysAgo * 86_400_000L, liked, (plays - 2.0 * skips) / (1 + daysAgo / 14.0), if (liked) 3.0 else 0.0)
    private fun seed(track: Track) = Seed(track, MixReason.PLAYED)
    private fun Recommendations.tracks() = picks.map { it.track }
    private fun skip(artist: String, minutesAgo: Int, skipped: Boolean = true) = SessionPlay(artist, now - minutesAgo * 60_000L, skipped)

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

    @Test
    fun samplesOnlyTheLastFavoriteSeedFromTheTopFour() {
        val latest = track(1, "Mira")
        val others = (2..8).map { track(it) }
        val list = others.mapIndexed { i, t -> stats(t, 20 - i) }
        val runs = (0 until 200).map { n -> recommendationSeeds(latest, list, now, random = Random(n)).map { it.track } }
        assertEquals(runs, (0 until 200).map { n -> recommendationSeeds(latest, list, now, random = Random(n)).map { it.track } })
        assertEquals(setOf(listOf(latest) + others.take(2)), runs.map { it.take(3) }.toSet())
        assertEquals(others.subList(2, 6).toSet(), runs.map { it[3] }.toSet())
        for (run in runs) assertEquals(others.drop(2) - run[3], run.drop(4))
    }

    @Test
    fun samplesOnlyTheLastPickFromTheTopFour() {
        val radio = (1..9).map { track(it) }
        fun run(n: Int, newArtists: Boolean) =
            recommend(listOf(seed(track(20)) to radio), radio.take(3).map { stats(it, 1) }, emptyList(), emptySet(), newArtists, random = Random(n))
        val runs = (0 until 200).map { run(it, newArtists = false) }
        assertEquals(runs, (0 until 200).map { run(it, newArtists = false) })
        assertEquals(setOf(radio.take(2)), runs.map { it.tracks().take(2) }.toSet())
        assertEquals(radio.subList(2, 6).toSet(), runs.map { it.tracks()[2] }.toSet())
        for (result in runs) assertEquals(radio.drop(2) - result.tracks()[2], result.continuation)
        assertEquals(radio.subList(3, 7).toSet(), (0 until 200).map { run(it, newArtists = true).tracks()[2] }.toSet())
    }

    @Test
    fun keepsTheSampledSeedAndPickWhenASongAboveThemLeaves() {
        val latest = track(1)
        val list = (2..9).mapIndexed { i, n -> stats(track(n), 20 - i) }
        val radio = (11..18).map { track(it) }
        fun picks(n: Int, hidden: List<Hidden>, keep: List<String>) =
            recommend(listOf(seed(track(20)) to radio), emptyList(), hidden, emptySet(), newArtists = false, random = Random(n), keep = keep).tracks()
        for (n in 0 until 50) {
            val seeds = recommendationSeeds(latest, list, now, random = Random(n)).take(MIX_TARGET).map { it.track }
            val later = recommendationSeeds(latest, list.drop(1), now, random = Random(n), keep = seeds.map { it.id })
            assertTrue(seeds[3] in later.take(MIX_TARGET).map { it.track })
            val first = picks(n, emptyList(), emptyList())
            assertTrue(first[2] in picks(n, listOf(first[0].toHidden(HiddenKind.TRACK, now)), first.map { it.id }))
            assertEquals(radio[3], picks(n, emptyList(), listOf(radio[3].id, radio[2].id))[2])
        }
    }

    @Test
    fun lowersSongsShownOftenAndForgetsOldShows() {
        val (a, b, c) = (1..3).map { track(it) }
        fun ranked(shows: Int, daysAgo: Int) = recommend(
            radios = listOf(seed(track(8)) to listOf(a, b, c)),
            stats = emptyList(),
            hidden = emptyList(),
            exclude = emptySet(),
            newArtists = false,
            shown = listOf(ShownPick(a.id, shows, now - daysAgo * 86_400_000L)),
            now = now,
        ).tracks()
        assertEquals(listOf(a, b, c), ranked(shows = 1, daysAgo = 0))
        assertEquals(listOf(b, a, c), ranked(shows = 2, daysAgo = 0))
        assertEquals(listOf(b, c, a), ranked(shows = 4, daysAgo = 0))
        assertEquals(listOf(a, b, c), ranked(shows = 2, daysAgo = 7))
    }

    @Test
    fun addsASeedForTheTimeOfDayBeforeTheRediscoveredSong() {
        val latest = track(1, "Mira")
        val (a, b, c) = (2..4).map { track(it) }
        val old = track(5, "Old")
        val evening = track(6, "Evening")
        val list = listOf(stats(a, 9), stats(b, 8), stats(c, 7), stats(old, 4, daysAgo = 40))
        val block = listOf(BlockPlays(a, 5), BlockPlays(evening, 4), BlockPlays(b, 3))
        assertEquals(
            listOf(
                Seed(latest, MixReason.LATEST),
                Seed(a, MixReason.PLAYED),
                Seed(evening, MixReason.TIME_OF_DAY),
                Seed(old, MixReason.REDISCOVER),
                Seed(b, MixReason.PLAYED),
                Seed(c, MixReason.PLAYED),
            ),
            recommendationSeeds(latest, list, now, block),
        )
        assertEquals(listOf(latest, a, b, evening, c), recommendationSeeds(latest, list.take(3), now, block).map { it.track })
        val sameArtist = track(7, "Artist 3")
        assertEquals(listOf(latest, a, sameArtist, old, c), recommendationSeeds(latest, list, now, listOf(BlockPlays(sameArtist, 12))).map { it.track })
    }

    @Test
    fun needsEnoughPlaysOfAnotherLikedArtistForATimeOfDaySeed() {
        val latest = track(1, "Mira")
        val (a, b, c) = (2..4).map { track(it) }
        val evening = track(6, "Evening")
        val list = listOf(stats(a, 9), stats(b, 8), stats(c, 7))
        fun seeds(block: List<BlockPlays>, stats: List<TrackStats> = list) = recommendationSeeds(latest, stats, now, block).map { it.track }
        val without = listOf(latest, a, b, c)
        assertEquals(without, seeds(listOf(BlockPlays(a, 4), BlockPlays(evening, 4), BlockPlays(b, 3))))
        assertEquals(without, seeds(listOf(BlockPlays(a, 10), BlockPlays(evening, 2))))
        assertEquals(without, seeds(listOf(BlockPlays(track(7, " mira "), 12))))
        assertEquals(without, seeds(listOf(BlockPlays(evening, 12)), list + stats(evening, 3, skips = 3)))
    }

    @Test
    fun findsArtistsSkippedTwiceInTheSession() {
        assertEquals(setOf("ada"), sessionSkippedArtists(listOf(skip("Ada", 5), skip("Bea", 15), skip(" ada ", 25)), now))
        assertEquals(setOf("ada"), sessionSkippedArtists(listOf(skip("Ada", 5), skip("Bea", 30, skipped = false), skip("Ada", 60)), now))
        assertEquals(emptySet<String>(), sessionSkippedArtists(listOf(skip("Ada", 5), skip("Ada", 36)), now))
        assertEquals(emptySet<String>(), sessionSkippedArtists(listOf(skip("Ada", 31), skip("Ada", 32)), now))
        assertEquals(emptySet<String>(), sessionSkippedArtists(listOf(skip(" ", 5), skip(" ", 6)), now))
    }

    @Test
    fun lowersArtistsSkippedInTheSession() {
        val (a, b, c) = (1..3).map { track(it) }
        val radios = listOf(seed(track(8)) to listOf(a, b, c))
        assertEquals(listOf(b, c, a), recommend(radios, emptyList(), emptyList(), emptySet(), sessionSkipped = setOf(a.artistKey)).tracks())
    }

    @Test
    fun reciprocalFusionFavorsTheTopOfOneRadioAndScalesTheBonus() {
        val (top, deep) = (1..2).map { track(it) }
        val filler = (10..38).map { track(it) }
        val shared = filler.take(12) + deep + filler.drop(12)
        val radios = listOf(seed(track(7)) to listOf(top) + filler, seed(track(8)) to shared, seed(track(9)) to shared)
        fun ranked(fusion: Fusion, stats: List<TrackStats> = emptyList()) =
            recommend(radios, stats, emptyList(), filler.map { it.id }.toSet(), newArtists = false, fusion = fusion).tracks()
        assertEquals(listOf(deep, top), ranked(Fusion.RANK_SUM))
        assertEquals(listOf(top, deep), ranked(Fusion.RECIPROCAL))
        assertEquals(listOf(top, deep), ranked(Fusion.RECIPROCAL, listOf(stats(deep, 1, daysAgo = 126))))
        assertEquals(listOf(deep, top), ranked(Fusion.RECIPROCAL, listOf(stats(deep, 1))))
    }

    @Test
    fun keepsTheDistinctReasonsOfEachPick() {
        val (a, b) = (1..2).map { track(it) }
        val radios = listOf(
            Seed(track(7), MixReason.LIKED) to listOf(a),
            Seed(track(8), MixReason.LATEST) to listOf(a, b),
            Seed(track(9), MixReason.LIKED) to listOf(a),
        )
        val result = recommend(radios, emptyList(), emptyList(), emptySet())
        assertEquals(listOf(listOf(MixReason.LIKED, MixReason.LATEST), listOf(MixReason.LATEST)), result.picks.map { it.reasons })
    }

    @Test
    fun dayBlocksCoverEachHourOnce() {
        assertEquals((0..23).toList(), (0..23).map { dayBlock(it) }.distinct().flatten().sorted())
    }
}
