package app.muzik

import app.muzik.data.LyricLine
import app.muzik.data.artworkUrl
import app.muzik.data.bestAudio
import app.muzik.data.channelId
import app.muzik.data.currentLine
import app.muzik.data.parseLrc
import app.muzik.download.contentRangeTotal
import app.muzik.ui.nextRepeatMode
import app.muzik.ui.playbackMessage
import app.muzik.ui.queueTarget
import app.muzik.ui.sheetTarget
import app.muzik.ui.sleepLabel
import app.muzik.playback.Sleep
import app.muzik.playback.runSleepTimer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import androidx.media3.common.Player
import java.io.IOException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod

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
        assertEquals("YouTube blocked this network. Try another network, such as mobile data.", playbackMessage(RuntimeException(blocked)))
        assertEquals("Could not play this track. Check your connection and try again.", playbackMessage(IOException("offline")))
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
    fun playerSettlesByVelocityThenPosition() {
        assertEquals(1f, sheetTarget(0.2f, -2f))
        assertEquals(0f, sheetTarget(0.9f, 2f))
        assertEquals(1f, sheetTarget(0.6f, 0f))
        assertEquals(0f, sheetTarget(0.4f, 0.2f))
    }
}
