package app.muzik.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RecommendationsTest {
    private val now = 100L * 86_400_000
    private fun track(n: Int, artist: String = "Artist $n") = Track("aaaaaaaa%03d".format(n), "Song $n", artist, null, null, 100)
    private fun stats(track: Track, plays: Int, skips: Int = 0, liked: Boolean = false, daysAgo: Int = 0) =
        TrackStats(track, plays, skips, now - daysAgo * 86_400_000L, liked)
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
            stats(old, 5, daysAgo = 60),
            stats(skipped, 3, skips = 2),
            stats(liked, 0, liked = true),
        )
        assertEquals(
            listOf(Seed(latest, MixReason.LATEST), Seed(loved, MixReason.PLAYED), Seed(liked, MixReason.LIKED), Seed(old, MixReason.PLAYED)),
            recommendationSeeds(latest, list, now),
        )
    }

    @Test
    fun ranksSongsThatSeveralSeedsSuggestAndDropsRecentAndSkippedSongs() {
        val (a, b, c, d, e) = (1..5).map { track(it) }
        val (s1, s2) = listOf(track(8), track(9))
        val result = recommend(
            radios = listOf(seed(s1) to listOf(a, b, c, d), seed(s2) to listOf(c, e, d)),
            stats = listOf(stats(d, 2, skips = 1)),
            hidden = emptyList(),
            exclude = setOf(b.id),
            now = now,
            newArtists = false,
        )
        assertEquals(listOf(c, a, e), result.tracks())
        assertEquals(listOf(s1, s2), result.picks.first().mixes)
        assertEquals(listOf(listOf(a, b, c), listOf(c, e)), result.mixes.map { mix -> mix.picks.map { it.track } })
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
            now = now,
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
            now = now,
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
            now = now,
        )
        assertEquals(known.take(4) + fresh + known.drop(4), result.tracks())
        val off = recommend(listOf(seed(track(8)) to known + fresh), known.map { stats(it, 1) }, emptyList(), emptySet(), now, newArtists = false)
        assertEquals(known + fresh, off.tracks())
    }
}
