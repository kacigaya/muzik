package app.muzik

import androidx.media3.common.Player
import app.muzik.data.artwork.ArtworkCrop
import app.muzik.data.artwork.artworkCandidates
import app.muzik.data.artwork.artworkCrop
import app.muzik.data.artwork.artworkUrl
import app.muzik.data.artwork.isDarkBand
import app.muzik.data.artwork.isVideoFrame
import app.muzik.data.artwork.mediaArtworkUrl
import app.muzik.data.artwork.trustedArtworkUrl
import app.muzik.data.discovery.TopResult
import app.muzik.data.discovery.mergeSearchSuggestions
import app.muzik.data.discovery.recentSearchHistory
import app.muzik.data.discovery.songsBy
import app.muzik.data.discovery.topResult
import app.muzik.data.model.Artist
import app.muzik.data.model.CollectionKind
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.Track
import app.muzik.data.remote.LyricLine
import app.muzik.data.remote.currentLine
import app.muzik.data.remote.parseLrc
import app.muzik.data.remote.youtube.AlbumHit
import app.muzik.data.remote.youtube.SearchResults
import app.muzik.data.remote.youtube.albumResults
import app.muzik.data.remote.youtube.alternatePicks
import app.muzik.data.remote.youtube.artistAlbums
import app.muzik.data.remote.youtube.bestAudio
import app.muzik.data.remote.youtube.channelId
import app.muzik.data.remote.youtube.namesSong
import app.muzik.data.remote.youtube.newReleases
import app.muzik.download.FollowStatus
import app.muzik.download.fetch.contentRangeTotal
import app.muzik.download.fetch.downloadFailure
import app.muzik.download.fetch.fetchInChunks
import app.muzik.download.followStatus
import app.muzik.playback.session.Sleep
import app.muzik.playback.session.playbackFailure
import app.muzik.playback.session.runSleepTimer
import app.muzik.ui.components.artwork.panAmount
import app.muzik.ui.components.layout.queueShift
import app.muzik.ui.components.layout.queueTarget
import app.muzik.ui.nextRepeatMode
import app.muzik.ui.player.lyrics.offsetLabel
import app.muzik.ui.player.sheetTarget
import app.muzik.ui.player.swipeFadeAmount
import app.muzik.ui.player.transport.neighborIndex
import app.muzik.ui.player.transport.skipDirection
import app.muzik.ui.player.transport.sleepLabel
import app.muzik.ui.restoreOrder
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import java.io.File
import java.io.IOException

class MuzikTest {
    @Test
    fun parsesSyncedLyricsWithRepeatedStamps() {
        val lines = parseLrc("[ar: Artist]\n[00:12.5]Hello\n[01:02.034][00:03]Chorus\nplain line\n[00:20.10]")
        assertEquals(
            listOf(LyricLine(3000, "Chorus"), LyricLine(12500, "Hello"), LyricLine(20100, ""), LyricLine(62034, "Chorus")),
            lines,
        )
    }

    @Test
    fun plainLyricsHaveNoSyncedLines() {
        assertEquals(emptyList<LyricLine>(), parseLrc("Just words\nMore words"))
    }

    @Test
    fun findsTheLineForAPosition() {
        val lines = listOf(LyricLine(1000, "a"), LyricLine(5000, "b"))
        assertEquals(-1, currentLine(lines, 500))
        assertEquals(0, currentLine(lines, 4999))
        assertEquals(1, currentLine(lines, 5000))
    }

    @Test
    fun readsTheTotalFromContentRange() {
        assertEquals(3_456_789L, contentRangeTotal("bytes 0-4194303/3456789"))
        assertNull(contentRangeTotal("bytes 0-10/*"))
        assertNull(contentRangeTotal(null))
    }

    @Test
    fun cancelledDownloadStopsBetweenChunks() = runBlocking<Unit> {
        val target = File.createTempFile("track", ".m4a").also { it.delete() }
        var requests = 0
        lateinit var job: Job
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            requests += 1
            job.cancel()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(206).message("Partial Content")
                .header("Content-Range", "bytes 0-3/8").body(ByteArray(4).toResponseBody()).build()
        }.build()
        job = launch(Dispatchers.IO, CoroutineStart.LAZY) { fetchInChunks(client, "https://example.googlevideo.com/videoplayback", target) }
        job.join()
        assertEquals(1, requests)
        assertFalse(target.exists())
        File(target.path + ".part").delete()
    }

    @Test
    fun fullDownloadReplyStopsAtTheSizeCap() = runBlocking<Unit> {
        val target = File.createTempFile("track", ".m4a").also { it.delete() }
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(ByteArray(64).toResponseBody()).build()
        }.build()
        val error = runCatching { fetchInChunks(client, "https://example.googlevideo.com/videoplayback", target, maxBytes = 8) }.exceptionOrNull()
        val partial = File(target.path + ".part")
        assertEquals("The file is too large.", error?.message)
        assertEquals("File too large", downloadFailure(error!!).message)
        assertEquals(9L, partial.length())
        assertFalse(target.exists())
        partial.delete()
    }

    private fun stream(id: String, format: MediaFormat, bitrate: Int, type: AudioTrackType? = null, delivery: DeliveryMethod = DeliveryMethod.PROGRESSIVE_HTTP) =
        AudioStream.Builder().setId(id).setContent("https://example.googlevideo.com/$id", true)
            .setMediaFormat(format).setDeliveryMethod(delivery).setAverageBitrate(bitrate)
            .apply { type?.let(::setAudioTrackType) }.build()

    @Test
    fun picksTheBestOriginalProgressiveAudio() {
        val streams = listOf(
            stream("m4a", MediaFormat.M4A, 128),
            stream("opus", MediaFormat.WEBMA_OPUS, 160),
            stream("dubbed", MediaFormat.WEBMA_OPUS, 256, AudioTrackType.DUBBED),
            stream("dash", MediaFormat.M4A, 512, delivery = DeliveryMethod.DASH),
        )
        assertEquals("opus", bestAudio(streams, m4aOnly = false)?.id)
        assertEquals("m4a", bestAudio(streams, m4aOnly = true)?.id)
        assertNull(bestAudio(streams.drop(1).filter { it.format != MediaFormat.M4A }, m4aOnly = true))
    }

    @Test
    fun explainsABlockedNetwork() {
        val blocked = IOException("wrapped", SignInConfirmNotBotException("bot"))
        assertEquals("YouTube blocked this network. Try another network, such as mobile data.", playbackFailure(RuntimeException(blocked)).message)
        assertEquals("Could not play this track. Check your connection and try again.", playbackFailure(IOException("offline")).message)
    }

    @Test
    fun cyclesRepeatModes() {
        assertEquals(Player.REPEAT_MODE_ALL, nextRepeatMode(Player.REPEAT_MODE_OFF))
        assertEquals(Player.REPEAT_MODE_ONE, nextRepeatMode(Player.REPEAT_MODE_ALL))
        assertEquals(Player.REPEAT_MODE_OFF, nextRepeatMode(Player.REPEAT_MODE_ONE))
    }

    @Test
    fun dropsADraggedQueueItemOnTheNearestSlot() {
        assertEquals(3, queueTarget(1, 130f, 64, 5))
        assertEquals(1, queueTarget(1, 20f, 64, 5))
        assertEquals(0, queueTarget(2, -500f, 64, 5))
        assertEquals(4, queueTarget(2, 900f, 64, 5))
    }

    @Test
    fun rowsMakeRoomForADraggedQueueItem() {
        assertEquals(listOf(0f, 0f, -1f, -1f, 0f), (0..4).map { queueShift(it, from = 1, to = 3) })
        assertEquals(listOf(1f, 1f, 1f, 0f, 0f), (0..4).map { queueShift(it, from = 3, to = 0) })
        assertEquals(List(5) { 0f }, (0..4).map { queueShift(it, from = 2, to = 2) })
    }

    @Test
    fun picturesMoveAgainstTheirCard() {
        assertEquals(0f, panAmount(200f, 0f, 400f), 0f)
        assertEquals(-0.5f, panAmount(300f, 0f, 400f), 0f)
        assertEquals(1f, panAmount(-900f, 0f, 400f), 0f)
        assertEquals(0f, panAmount(10f, 0f, 0f), 0f)
    }

    @Test
    fun findsTheSongASwipeBringsIn() {
        assertEquals(3, neighborIndex(2, 1, 5, repeatAll = false))
        assertEquals(1, neighborIndex(2, -1, 5, repeatAll = false))
        assertNull(neighborIndex(4, 1, 5, repeatAll = false))
        assertNull(neighborIndex(0, -1, 5, repeatAll = false))
        assertEquals(0, neighborIndex(4, 1, 5, repeatAll = true))
        assertEquals(4, neighborIndex(0, -1, 5, repeatAll = true))
        assertNull(neighborIndex(0, 1, 1, repeatAll = true))
    }

    @Test
    fun fadesTheMiniPlayerOnlyWhileItMoves() {
        assertEquals(0f, swipeFadeAmount(0f, 0f), 0f)
        assertEquals(1f, swipeFadeAmount(0.4f, 0f), 0f)
        assertEquals(0f, swipeFadeAmount(1.02f, 0f), 0f)
        assertEquals(0.5f, swipeFadeAmount(0f, 0.5f), 0f)
    }

    @Test
    fun slidesSongsInTheSkipDirection() {
        assertEquals(1, skipDirection(1, 2, 5))
        assertEquals(-1, skipDirection(2, 1, 5))
        assertEquals(1, skipDirection(4, 0, 5))
        assertEquals(-1, skipDirection(0, 4, 5))
        assertEquals(-1, skipDirection(1, 0, 2))
        assertEquals(1, skipDirection(0, 1, 2))
        assertEquals(1, skipDirection(1, 0, 2, step = 1))
        assertEquals(-1, skipDirection(0, 1, 2, step = -1))
        assertEquals(1, skipDirection(1, 2, 5, step = -1))
        assertEquals(-1, skipDirection(3, 1, 5, step = 1))
    }

    @Test
    fun readsFollowStatusAndIgnoresAStaleCheck() {
        val now = 100_000_000L
        val status = followStatus(
            mapOf(
                "checked-OLAK5uy_a" to now - 7_200_000, "added-OLAK5uy_a" to 2,
                "checking-PLb" to now - 60_000,
                "checking-PLc" to now - 3_600_000, "checked-PLc" to now - 1,
            ),
            now,
        )
        assertEquals(FollowStatus(checkedAt = now - 7_200_000, added = 2), status["OLAK5uy_a"])
        assertEquals(FollowStatus(checking = true), status["PLb"])
        assertEquals(FollowStatus(checkedAt = now - 1), status["PLc"])
    }

    @Test
    fun restoresTheOrderBeforeShuffle() {
        assertEquals(listOf(1, 2, 0), restoreOrder(listOf("c", "a", "b"), listOf("a", "b", "c")))
        assertEquals(listOf(1, 0, 2), restoreOrder(listOf("b", "a", "new"), listOf("a", "b")))
        assertEquals(listOf(1, 2, 0), restoreOrder(listOf("b", "a", "a"), listOf("a", "a", "b")))
    }

    @Test
    fun describesTheSleepTimer() {
        assertNull(sleepLabel(Sleep.Off, 0))
        assertEquals("Pauses after this song", sleepLabel(Sleep.EndOfTrack, 0))
        assertEquals("Pauses in 15 min", sleepLabel(Sleep.At(900_000), 0))
        assertEquals("Pauses in 15 min", sleepLabel(Sleep.At(900_000), 1))
        assertEquals("Pauses in 1 min", sleepLabel(Sleep.At(900_000), 900_000))
    }

    @Test
    fun sleepTimerPausesOnceAndTurnsOff() = runBlocking {
        val sleep = MutableStateFlow<Sleep>(Sleep.Off)
        val atEnd = mutableListOf<Boolean>()
        var pauses = 0
        val timer = launch { runSleepTimer(sleep, { 0L }, { atEnd += it }, { pauses += 1 }) }
        withTimeout(5_000) {
            while (atEnd.isEmpty()) yield()
            sleep.value = Sleep.EndOfTrack
            while (atEnd.size < 2) yield()
            sleep.value = Sleep.At(30)
            while (atEnd.size < 4) yield()
        }
        timer.cancel()
        assertEquals(1, pauses)
        assertEquals(Sleep.Off, sleep.value)
        assertEquals(listOf(false, true, false, false), atEnd)
    }

    @Test
    fun readsOnlyValidChannelIds() {
        assertEquals("UCRr1xG_2WIDs18a6cIiCxeA", channelId("https://www.youtube.com/channel/UCRr1xG_2WIDs18a6cIiCxeA"))
        assertEquals("UCRr1xG_2WIDs18a6cIiCxeA", channelId("https://music.youtube.com/channel/UCRr1xG_2WIDs18a6cIiCxeA/videos?x=1"))
        assertNull(channelId("https://www.youtube.com/channel/UC..%2F..%2Fetc000000000000"))
        assertNull(channelId("https://www.youtube.com/@daftpunk"))
        assertNull(channelId(null))
    }

    @Test
    fun readsAlbumsFromArtistPage() {
        fun item(id: String, title: String, subtitle: String) = """{"musicTwoRowItemRenderer":{
            "title":{"runs":[{"text":"$title"}]},"subtitle":{"runs":[{"text":"$subtitle"}]},
            "thumbnailRenderer":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[
                {"url":"https://yt3.googleusercontent.com/a=w226-h226-l90-rj"},{"url":"https://yt3.googleusercontent.com/a=w544-h544-l90-rj"}]}}},
            "thumbnailOverlay":{"musicItemThumbnailOverlayRenderer":{"content":{"musicPlayButtonRenderer":{
                "playNavigationEndpoint":{"watchPlaylistEndpoint":{"playlistId":"$id"}}}}}}}}"""
        val album = "OLAK5uy_mHQiAK1MsFIu5U4sG29NauB_Jt86KaP6c"
        val json = """{"contents":[{"musicCarouselShelfRenderer":{"contents":[
            ${item(album, "Les étoiles vagabondes : expansion", "2019")},
            ${item("OLAK5uy_kumOBZQ3HNKqlUtEOaz9DFye9hOKq-5to", "Paradis Artificiel", "Single • 2022")},
            ${item(album, "Duplicate", "2019")},
            ${item("RDCLAK5uy_lsgbsKWdu4Y3WNHzqWLlfsUAel-NRgco8", "Featured playlist", "Playlist")},
            ${item("OLAK5uy_../../etc", "Bad ID", "2020")}]}}]}"""
        assertEquals(
            listOf(
                MusicCollection(album, CollectionKind.ALBUM, "Les étoiles vagabondes : expansion", "Nekfeu · 2019", "https://yt3.googleusercontent.com/a=w544-h544-l90-rj"),
                MusicCollection("OLAK5uy_kumOBZQ3HNKqlUtEOaz9DFye9hOKq-5to", CollectionKind.ALBUM, "Paradis Artificiel", "Nekfeu · Single · 2022", "https://yt3.googleusercontent.com/a=w544-h544-l90-rj"),
            ),
            artistAlbums(json, "Nekfeu"),
        )
    }

    @Test
    fun findsOnlyRecentReleasesThatAreNotKnown() {
        fun release(id: String, subtitle: String) = MusicCollection(id, CollectionKind.ALBUM, id, subtitle, null)
        val known = release("known", "1995 · 2026")
        val single = release("single", "1995 · Single · 2026")
        val lastYear = release("lastYear", "1995 · 2025")
        val old = release("old", "1995 · 2024")
        val undated = release("undated", "1995 · Single")
        val releases = listOf(known, single, lastYear, old, undated)
        assertEquals(listOf(single, lastYear, undated), newReleases(releases, setOf("known"), 2026))
        assertEquals(emptyList<MusicCollection>(), newReleases(releases, null, 2026))
    }

    @Test
    fun readsPremiumAlbumsFromSearch() {
        fun item(title: String, subtitle: String, page: String, overlay: String, menu: String) = """{"musicResponsiveListItemRenderer":{
            "thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[
                {"url":"https://yt3.googleusercontent.com/a=w226-h226-l90-rj"},{"url":"https://yt3.googleusercontent.com/a=w544-h544-l90-rj"}]}}},
            "overlay":{"musicItemThumbnailOverlayRenderer":{"content":{"musicPlayButtonRenderer":{"playNavigationEndpoint":$overlay}}}},
            "flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"$title"}]}}},
                {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"$subtitle"}]}}}],
            "menu":{"menuRenderer":{"items":[{"toggleMenuServiceItemRenderer":{"toggledServiceEndpoint":{"likeEndpoint":{"target":{"playlistId":"$menu"}}}}}]}},
            "navigationEndpoint":{"browseEndpoint":{"browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"$page"}}}}}}"""
        val free = "OLAK5uy_kVe22OQB8Qt8uLdwT2pdXX1wTZrYvWhQs"
        val premium = "OLAK5uy_mHQiAK1MsFIu5U4sG29NauB_Jt86KaP6c"
        val play = """{"watchPlaylistEndpoint":{"playlistId":"$free"}}"""
        val upsell = """{"showDialogCommand":{"panelLoadingStrategy":{"requestTemplate":{"panelId":"PApremium_upsell"}}}}"""
        val album = "MUSIC_PAGE_TYPE_ALBUM"
        val json = """{"contents":[
            ${item("Cyborg", "Album • Nekfeu • 2016", album, play, "")},
            ${item("Les étoiles vagabondes : expansion", "Album • Nekfeu • 2019", album, upsell, premium)},
            ${item("Duplicate", "Album • Nekfeu • 2016", album, play, "")},
            ${item("Mauvais dans le fond", "Single • S-Crew, PLK & Doums", album, upsell, "OLAK5uy_mcH1Xv0aOCNOPQuQ2cz7chNKOZsC1OJXU")},
            ${item("A playlist", "Playlist • Someone", "MUSIC_PAGE_TYPE_PLAYLIST", upsell, "OLAK5uy_lcNY7rNU392ZK4uuvp54frcmbNphth_EY")},
            ${item("Bad ID", "Album • Nekfeu • 2020", album, upsell, "OLAK5uy_../../etc")}]}"""
        val cover = "https://yt3.googleusercontent.com/a=w544-h544-l90-rj"
        assertEquals(
            listOf(
                AlbumHit(MusicCollection(free, CollectionKind.ALBUM, "Cyborg", "Nekfeu", cover), premium = false),
                AlbumHit(MusicCollection(premium, CollectionKind.ALBUM, "Les étoiles vagabondes : expansion", "Nekfeu", cover), premium = true),
                AlbumHit(MusicCollection("OLAK5uy_mcH1Xv0aOCNOPQuQ2cz7chNKOZsC1OJXU", CollectionKind.ALBUM, "Mauvais dans le fond", "S-Crew, PLK & Doums", cover), premium = true),
            ),
            albumResults(json),
        )
    }

    @Test
    fun findsPremiumSongsNamedInTheQuery() {
        val cheum = Track("aaaaaaaaaa1", "Cheum", "Nekfeu", "Les étoiles vagabondes : expansion", null, 197)
        assertTrue(namesSong("Nekfeu cheum", cheum))
        assertTrue(namesSong("CHEUM", cheum))
        assertFalse(namesSong("Nekfeu", cheum))
        assertFalse(namesSong("Nekfeu mauvaise graine", cheum))
        assertTrue(namesSong("etoiles vagabondes", cheum.copy(title = "Les étoiles vagabondes")))
    }

    @Test
    fun requestsArtworkAtTheShownSize() {
        val song = "https://lh3.googleusercontent.com/abc_DEF=w120-h120-l90-rj"
        assertEquals("https://lh3.googleusercontent.com/abc_DEF=w226-h226-l90-rj", artworkUrl(song, 144))
        assertEquals("https://lh3.googleusercontent.com/abc_DEF=w1200-h1200-l90-rj", artworkUrl(song, 960))
        assertEquals("https://yt3.ggpht.com/xyz=s544-c-k-c0x00ffffff-no-rj", artworkUrl("https://yt3.ggpht.com/xyz=s88-c-k-c0x00ffffff-no-rj", 336))
        assertEquals("https://lh3.googleusercontent.com/wide=w544-h306", artworkUrl("https://lh3.googleusercontent.com/wide=w1280-h720", 400))
        val video = "https://i.ytimg.com/vi/aaaaaaaaaa1/hqdefault.jpg?sqp=x"
        assertEquals(video, artworkUrl(video, 960))
        assertEquals("https://lh3.googleusercontent.com/plain", artworkUrl("https://lh3.googleusercontent.com/plain", 960))
        assertNull(artworkUrl(null, 960))
    }

    @Test
    fun resizesSquareMusicCoversWithSmallerFallbacks() {
        val root = "https://yt3.googleusercontent.com/CVvHUexm5663YPLyXe6B52BCivT33agz9wULampkVSrcmTHVtXnRpdSyA7SeK_xpreHg7MoBnj0VQMz0GQ"
        val song = "$root=w120-h120-l90-rj"
        assertEquals(
            listOf("$root=w1200-h1200-l90-rj", "$root=w544-h544-l90-rj", "$root=w226-h226-l90-rj", song),
            artworkCandidates(song, 960),
        )
        assertEquals(listOf("$root=w226-h226-l90-rj", song), artworkCandidates(song, 192))
        assertEquals("$root=w1200-h1200-l90-rj", artworkUrl(song, 960))
        assertEquals("$root=w544-h544-l90-rj", mediaArtworkUrl(song, 544))
        assertEquals(song, trustedArtworkUrl(song))
        assertEquals(ArtworkCrop(), artworkCrop(song))
        assertFalse(isVideoFrame(song))
    }

    @Test
    fun usesVideoVariantsAndKeepsTheSignedFallback() {
        val root = "https://i.ytimg.com/vi/YysBIuW9Ec4"
        val frame = "$root/hqdefault.jpg?sqp=-oaymwEcCNACELwBSFXyq4qpAw4IARUAAIhCGAFwAcABBg==&rs=AOn4CLBpGqvmetU_dWv5WOcZ19L7PSIWYA"
        val hq = "$root/hqdefault.jpg"
        val sd = "$root/sddefault.jpg"
        val hd = "$root/maxresdefault.jpg"
        assertEquals(listOf(hd, "$root/hq720.jpg", sd, hq, frame), artworkCandidates(frame, 960))
        assertEquals(listOf(sd, hq, frame), artworkCandidates(frame, 320))
        assertEquals(listOf(hq, frame), artworkCandidates(frame, 192))
        assertEquals(hq, mediaArtworkUrl(frame, 544))
        assertEquals(hd, mediaArtworkUrl(hd, 544))
        assertEquals(ArtworkCrop(), artworkCrop(frame))
        assertEquals(ArtworkCrop(), artworkCrop(hd))
        assertEquals(ArtworkCrop(top = 0.125f, bottom = 0.875f), artworkCrop(sd))
        assertEquals(ArtworkCrop(top = 46f / 360, bottom = 314f / 360), artworkCrop(hq))
        assertTrue(isVideoFrame(frame))
        assertTrue(isVideoFrame(hd))
        assertFalse(isVideoFrame("http://i.ytimg.com/vi/YysBIuW9Ec4/hqdefault.jpg"))
    }

    @Test
    fun onlyRewritesTrustedArtworkWithValidVideoIds() {
        val urls = listOf(
            "http://yt3.googleusercontent.com/cover=w120-h120-l90-rj",
            "https://yt3.googleusercontent.com:444/cover=w120-h120-l90-rj",
            "https://user@yt3.googleusercontent.com/cover=w120-h120-l90-rj",
            "https://yt3.googleusercontent.com.example.org/cover=w120-h120-l90-rj",
            "https://i.ytimg.com/vi/%2FYysBIuW9E/hqdefault.jpg",
            "https://i.ytimg.com/vi/not-a-video-id/hqdefault.jpg",
        )
        urls.forEach { assertEquals(listOf(it), artworkCandidates(it, 960)) }
        assertNull(mediaArtworkUrl(urls.first(), 544))
        assertEquals(emptyList<String>(), artworkCandidates(null, 960))
    }

    @Test
    fun ranksExactArtistAndAlbumMatchesBeforeFallbacks() {
        val artist = Artist("artist", "Beyoncé", null)
        val album = MusicCollection("album", CollectionKind.ALBUM, "Beyonce\u0301", "", null)
        val song = Track("abcdefghijk", "Halo", artist.name, null, null, 0)
        val results = SearchResults(listOf(song), listOf(album), emptyList(), listOf(artist))
        assertEquals(TopResult.ArtistResult(artist), topResult("BEYONCE", results))
        assertEquals(TopResult.AlbumResult(album), topResult("beyoncé", results.copy(artists = emptyList())))
        assertEquals(TopResult.SongResult(song), topResult("halo", results))
        assertEquals(TopResult.AlbumResult(album), topResult("other", results.copy(songs = emptyList())))
        assertEquals(TopResult.ArtistResult(artist), topResult("other", results.copy(songs = emptyList(), albums = emptyList())))
        val playlists = listOf(album.copy(kind = CollectionKind.PLAYLIST))
        assertNull(topResult("beyonce", SearchResults(emptyList(), emptyList(), playlists)))
    }

    @Test
    fun playsOnlySongsByTheTopArtist() {
        fun song(id: Char, artist: String) = Track("abcdefghij$id", "Song", artist, null, null, 0)
        val songs = listOf(song('a', "Heart"), song('b', "Heartless Bastards"), song('c', "Ann, HEART & Nancy"), song('d', "Beyonce\u0301"))
        assertEquals(listOf(songs[0], songs[2]), songsBy("Heart", songs))
        assertEquals(listOf(songs[3]), songsBy("Beyoncé", songs))
        assertEquals(emptyList<Track>(), songsBy("Nobody", songs))
        val bands = listOf(song('e', "Of Monsters & Men"), song('f', "Earth, Wind & Fire, Guest"), song('g', "Earth"))
        assertEquals(listOf(bands[0]), songsBy("Of Monsters & Men", bands))
        assertEquals(listOf(bands[1]), songsBy("Earth, Wind & Fire", bands))
        assertEquals(listOf(song('h', "Heart (")), songsBy("Heart (", songs + song('h', "Heart (")))
    }

    @Test
    fun boundsRecentSearchesAndKeepsNewestSpelling() {
        val longQuery = "a".repeat(99) + "🎵"
        val queries = listOf("  Daft Punk ", "", "daft punk", longQuery) + (1..10).map { "query $it" }
        assertEquals(listOf("Daft Punk", "a".repeat(99)) + (1..8).map { "query $it" }, recentSearchHistory(queries))
        assertEquals(listOf("b".repeat(100)), recentSearchHistory(listOf("b".repeat(105))))
    }

    @Test
    fun mergesMatchingHistoryBeforeDistinctRemoteSuggestions() {
        val history = listOf("Daft Punk", "Idir", "Daft Punk Live")
        val remote = listOf(" daft punk ", "", "Discovery", "DISCOVERY") + (1..8).map { "Daft $it" }
        assertEquals(
            listOf("Daft Punk", "Daft Punk Live", "Discovery") + (1..5).map { "Daft $it" },
            mergeSearchSuggestions(" DAFT ", history, remote),
        )
        assertEquals(emptyList<String>(), mergeSearchSuggestions(" ", history, remote))
    }

    @Test
    fun playerSettlesByVelocityThenPosition() {
        assertEquals(1f, sheetTarget(0.2f, -2f))
        assertEquals(0f, sheetTarget(0.9f, 2f))
        assertEquals(1f, sheetTarget(0.6f, 0f))
        assertEquals(0f, sheetTarget(0.4f, 0.2f))
    }

    @Test
    fun labelsTheLyricOffsetWithASign() {
        assertEquals("0.0 s", offsetLabel(0))
        assertEquals("-1.5 s", offsetLabel(-1500))
        assertEquals("+0.5 s", offsetLabel(500))
    }

    @Test
    fun cropsOnlyRealLetterboxBars() {
        assertEquals(true, isDarkBand(IntArray(100) { 0xFF050505.toInt() }))
        assertEquals(false, isDarkBand(IntArray(100) { if (it < 50) 0xFF000000.toInt() else 0xFF8899AA.toInt() }))
        assertEquals(true, isDarkBand(IntArray(0)))
    }

    private fun video(id: String, title: String, uploader: String, duration: Long) =
        StreamInfoItem(0, "https://www.youtube.com/watch?v=$id", title, StreamType.VIDEO_STREAM).apply {
            uploaderName = uploader
            this.duration = duration
        }

    @Test
    fun picksPublicUploadsForAPremiumTrack() {
        val track = Track("9XOy4j6yOA4", "Alunissons", "Nekfeu", "Les étoiles vagabondes : expansion", null, 279)
        assertEquals(
            listOf("_YaN-EG2Dx8", "G2wFugf2MvQ", "9WYztTUOh7g", "ZDDGdq-hawI"),
            alternatePicks(
                track,
                listOf(
                    video("9WYztTUOh7g", "Nekfeu  Alunissons (AMV)", "Optical Melody", 260),
                    video("G2wFugf2MvQ", "Nekfeu - Alunissons ( Clip + Paroles )", "Life In Song", 240),
                    video("ZDDGdq-hawI", "Nekfeu-Alunissons", "JB Rap", 237),
                    video("_YaN-EG2Dx8", "Nekfeu - Alunissons - (AUDIO - LYRICS)", "KYLLAW LYRICS", 231),
                    video("PbVux2MhHF0", "Nekfeu-Alunissons-[Slowed Down and Reverb]", "BZ Flex", 256),
                    video("7mK7-f2uMag", "Nekfeu - Alunissons 1h | 1 hour", "1 hour", 3682),
                    video("o3eVlSlYnqU", "Nekfeu - Alunissons (Clip non officiel)", "YUJYZE ツ", 127),
                    video("2GTtx0UOLII", "Nekfeu - Programmé", "Nekfeu", 217),
                    video("short", "Nekfeu - Alunissons", "JB Rap", 237),
                ),
            ),
        )
    }

    @Test
    fun matchesAlternateTitlesWithoutAccentsAndCase() {
        val track = Track("xj_cC1hcVMk", "L'air du temps", "Nekfeu", null, null, 172)
        assertEquals(
            listOf("aaaaaaaaaa1"),
            alternatePicks(
                track,
                listOf(
                    video("aaaaaaaaaa1", "NEKFEU - L'AIR DU TEMPS (Audio)", "Nekfeu", 168),
                    video("bbbbbbbbbb2", "L'air du temps", "S-Crew Officiel", 170),
                ),
            ),
        )
    }

    @Test
    fun keepsAlternateDurationsCloseToTheTrack() {
        val track = Track("u_Q9zIwC0uA", "Cheum", "Nekfeu", null, null, 197)
        assertEquals(
            listOf("aaaaaaaaaa1", "eeeeeeeeee5", "bbbbbbbbbb2"),
            alternatePicks(
                track,
                listOf(
                    video("aaaaaaaaaa1", "Nekfeu - Cheum (Audio)", "Nekfeu", 150),
                    video("eeeeeeeeee5", "Nekfeu - Cheum", "JB Rap", 250),
                    video("bbbbbbbbbb2", "Nekfeu - Cheum", "JB Rap", 0),
                    video("cccccccccc3", "Nekfeu - Cheum", "JB Rap", 300),
                    video("dddddddddd4", "Nekfeu - Cheum", "JB Rap", 117),
                    video("ffffffffff6", "Nekfeu - Cheum", "JB Rap", 260),
                ),
            ),
        )
        val untimed = track.copy(title = "Les étoiles vagabondes", durationSeconds = 0)
        assertEquals(
            listOf("aaaaaaaaaa1"),
            alternatePicks(untimed, listOf(video("aaaaaaaaaa1", "Nekfeu - Les étoiles vagabondes", "JB Rap", 9999))),
        )
    }

    @Test
    fun rejectsLiveStreamsAndShortTitlesWithoutADuration() {
        assertEquals(
            emptyList<String>(),
            alternatePicks(
                Track("9XOy4j6yOA4", "Alunissons", "Nekfeu", null, null, 279),
                listOf(
                    StreamInfoItem(0, "https://www.youtube.com/watch?v=9WYztTUOh7g", "Nekfeu - Alunissons (Live)", StreamType.LIVE_STREAM)
                        .apply { uploaderName = "Nekfeu"; duration = 280 },
                ),
            ),
        )
        assertEquals(
            emptyList<String>(),
            alternatePicks(Track("K65a_7gSBug", "Intro", "Nekfeu", null, null, 0), listOf(video("9WYztTUOh7g", "Nekfeu - Intro", "Nekfeu", 222))),
        )
    }

    @Test
    fun allowsRejectWordsThatAreInTheTrackTitle() {
        val track = Track("X79IUVicoqM", "Écrire (Live)", "Nekfeu", null, null, 222)
        assertEquals(
            listOf("aaaaaaaaaa1"),
            alternatePicks(
                track,
                listOf(
                    video("aaaaaaaaaa1", "Nekfeu - Écrire (Live) (Audio)", "Nekfeu", 210),
                    video("bbbbbbbbbb2", "Nekfeu - Écrire (cover)", "JB Rap", 210),
                ),
            ),
        )
    }

    @Test
    fun allowsRejectWordsThatAreInTheArtistName() {
        val track = Track("bbbbbbbbbb2", "Selling the Drama", "Live", null, null, 222)
        assertEquals(
            listOf("aaaaaaaaaa1"),
            alternatePicks(track, listOf(video("aaaaaaaaaa1", "Live - Selling the Drama (Audio)", "Live", 220))),
        )
    }

    @Test
    fun rejectsConcertRecordingsEvenFromTheArtist() {
        val track = Track("9XOy4j6yOA4", "Alunissons", "Nekfeu", null, null, 279)
        val labels = listOf("Concert", "En concert", "Festival", "Tour", "Live session", "FANCAM")
        val videos = labels.mapIndexed { index, label ->
            video("aaaaaaaaaa$index", "Alunissons ($label)", "Nekfeu", 279)
        }
        assertEquals(emptyList<String>(), alternatePicks(track, videos))
    }

    @Test
    fun skipsTheLockedVideoAndRecognizesArtistSuffixesAndLyricVideos() {
        val track = Track("9XOy4j6yOA4", "Alunissons", "Nekfeu", null, null, 279)
        val videos = listOf(
            video(track.id, "Alunissons (Audio)", "Nekfeu - Topic", 279),
            video("dddddddddd4", "Nekfeu - Alunissons (Paroles)", "Fans", 279),
            video("cccccccccc3", "Nekfeu - Alunissons (Official Lyric Video)", "Fans", 278),
            video("bbbbbbbbbb2", "Alunissons", "Nekfeu Music", 277),
            video("aaaaaaaaaa1", "Alunissons", "Nekfeu Officiel", 278),
        )
        assertEquals(listOf("aaaaaaaaaa1", "bbbbbbbbbb2", "cccccccccc3", "dddddddddd4"), alternatePicks(track, videos))
    }

    @Test
    fun prefersMoreViewsWithinTheSameUploadGroupThenBreaksTiesByDuration() {
        val track = Track("9XOy4j6yOA4", "Alunissons", "Nekfeu", null, null, 279)
        val videos = listOf(
            video("eeeeeeeeee5", "Nekfeu - Alunissons", "Fans", 279).apply { viewCount = 1_000_000 },
            video("dddddddddd4", "Nekfeu - Alunissons (Audio)", "Fans", 279).apply { viewCount = -1 },
            video("cccccccccc3", "Nekfeu - Alunissons (Audio)", "Fans", 278).apply { viewCount = 100 },
            video("bbbbbbbbbb2", "Nekfeu - Alunissons (Audio)", "Fans", 270).apply { viewCount = 500 },
            video("aaaaaaaaaa1", "Nekfeu - Alunissons (Audio)", "Fans", 275).apply { viewCount = 500 },
        )
        assertEquals(
            listOf("aaaaaaaaaa1", "bbbbbbbbbb2", "cccccccccc3", "dddddddddd4", "eeeeeeeeee5"),
            alternatePicks(track, videos),
        )
    }

    @Test
    fun prefersArtistThenAudioThenLyricsThenParolesBeforeDuration() {
        val track = Track("9XOy4j6yOA4", "Alunissons", "Nekfeu", null, null, 279)
        assertEquals(
            listOf("aaaaaaaaaa1", "bbbbbbbbbb2", "cccccccccc3", "dddddddddd4", "eeeeeeeeee5", "ffffffffff6"),
            alternatePicks(
                track,
                listOf(
                    video("ffffffffff6", "Nekfeu - Alunissons", "Nekfeu Fans", 279),
                    video("eeeeeeeeee5", "Nekfeu - Alunissons (Paroles)", "Life In Song", 278),
                    video("dddddddddd4", "Nekfeu - Alunissons (Lyrics)", "JB Rap", 277),
                    video("cccccccccc3", "Nekfeu - Alunissons (Audio)", "JB Rap", 276),
                    video("bbbbbbbbbb2", "Alunissons", "Nekfeu", 275),
                    video("aaaaaaaaaa1", "Alunissons", "NekfeuVEVO", 274).apply { isUploaderVerified = true },
                ),
            ),
        )
    }
}
