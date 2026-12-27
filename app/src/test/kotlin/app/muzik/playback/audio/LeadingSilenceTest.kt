package app.muzik.playback.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.SinglePeriodTimeline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(UnstableApi::class)
class LeadingSilenceTest {
    private val played = mutableListOf<Long>()
    private var discontinuities = 0
    private var partial = false
    private val output = object : ForwardingAudioSink(DefaultAudioSink.Builder(RuntimeEnvironment.getApplication()).build()) {
        override fun handleDiscontinuity() {
            discontinuities++
        }

        override fun handleBuffer(buffer: ByteBuffer, presentationTimeUs: Long, encodedAccessUnitCount: Int): Boolean {
            if (partial) {
                partial = false
                buffer.position(buffer.position() + 4)
                return false
            }
            played += presentationTimeUs
            buffer.position(buffer.limit())
            return true
        }
    }
    private val sink = LeadingSilenceSink(output) { it == "alternative" }

    private fun start(id: String, offset: Long = 0, delay: Int = 0, encoding: Int = C.ENCODING_PCM_16BIT) {
        val item = MediaItem.Builder().setMediaId(id).setUri("muzik://track/$id").build()
        val timeline = SinglePeriodTimeline(200_000_000L, true, false, false, null, item)
        val format = Format.Builder().setSampleMimeType(MimeTypes.AUDIO_RAW).setPcmEncoding(encoding)
            .setSampleRate(48_000).setChannelCount(2).setEncoderDelay(delay).build()
        sink.setOutputStreamOffsetUs(offset)
        sink.configure(
            AudioSink.AudioSinkConfig.Builder(format).setTimeline(timeline)
                .setMediaPeriodId(MediaSource.MediaPeriodId(timeline.getUidOfPeriod(0))).build(),
        )
    }

    private fun send(time: Long, right: Short = 0) {
        val buffer = ByteBuffer.allocateDirect(8).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putShort(0, 1000).putShort(6, right).position(4)
        assertTrue(sink.handleBuffer(buffer, time, 1))
        assertEquals(0, buffer.remaining())
    }

    @Test
    fun onlySkipsTheAlternativeIntroAcrossGaplessChanges() {
        start("original")
        send(0)
        start("alternative", 200_000_000)
        send(200_000_000)
        send(200_020_000, -4)
        send(200_040_000, -100)
        send(200_060_000)
        start("original", 400_000_000)
        send(400_000_000)
        assertEquals(listOf(0L, 200_040_000L, 200_060_000L, 400_000_000L), played)
        assertEquals(1, discontinuities)
    }

    @Test
    fun preservesPausesAfterSeekingAndRestartsAtZero() {
        start("alternative")
        send(0, 500)
        sink.flush()
        send(2_000_000)
        sink.flush()
        send(0)
        send(20_000, 500)
        assertEquals(listOf(0L, 2_000_000L, 20_000L), played)
    }

    @Test
    fun respectsEncoderDelayAndStopsAfterTenSeconds() {
        start("alternative", delay = 2)
        send(20_000)
        send(20_021)
        send(20_042)
        send(10_000_000)
        assertEquals(listOf(20_000L, 20_021L, 10_000_000L), played)
    }

    @Test
    fun finishesPartialPaddingWritesBeforeSkipping() {
        start("alternative", delay = 1)
        val buffer = ByteBuffer.allocateDirect(8).order(ByteOrder.LITTLE_ENDIAN)
        partial = true
        assertFalse(sink.handleBuffer(buffer, 0, 1))
        assertTrue(sink.handleBuffer(buffer, 0, 1))
        send(42)
        send(63, 500)
        assertEquals(listOf(0L, 63L), played)
    }

    @Test
    fun leavesOtherEncodingsAlone() {
        start("alternative", encoding = C.ENCODING_PCM_FLOAT)
        send(0)
        assertEquals(listOf(0L), played)
    }
}
