package app.muzik.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder

@OptIn(UnstableApi::class)
internal class MusicRenderers(context: Context, private val isAlternative: (String) -> Boolean) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioOutputPlaybackParameters: Boolean): AudioSink {
        val sink = super.buildAudioSink(context, enableFloatOutput, enableAudioOutputPlaybackParameters)
        return LeadingSilenceSink(checkNotNull(sink), isAlternative)
    }
}

@OptIn(UnstableApi::class)
internal class LeadingSilenceSink(sink: AudioSink, private val isAlternative: (String) -> Boolean) : ForwardingAudioSink(sink) {
    private enum class Intro { START, PADDING, SKIPPING, DONE }

    private var offsetUs = C.TIME_UNSET
    private var eligible = false
    private var intro = Intro.START
    private var encoderDelayBytes = 0L
    private var paddingLeft = 0L

    override fun configure(config: AudioSink.AudioSinkConfig) {
        super.configure(config)
        val format = config.format
        val timeline = config.timeline
        val index = config.mediaPeriodId?.let { timeline.getIndexOfPeriod(it.periodUid) } ?: C.INDEX_UNSET
        eligible = false
        if (index == C.INDEX_UNSET || format.sampleMimeType != MimeTypes.AUDIO_RAW ||
            format.pcmEncoding != C.ENCODING_PCM_16BIT || format.channelCount <= 0
        ) return
        val window = timeline.getPeriod(index, Timeline.Period()).windowIndex
        eligible = isAlternative(timeline.getWindow(window, Timeline.Window()).mediaItem.mediaId)
        encoderDelayBytes = 2L * format.encoderDelay * format.channelCount
    }

    override fun setOutputStreamOffsetUs(outputStreamOffsetUs: Long) {
        super.setOutputStreamOffsetUs(outputStreamOffsetUs)
        offsetUs = outputStreamOffsetUs
        intro = Intro.START
    }

    override fun flush() {
        super.flush()
        intro = Intro.START
    }

    override fun handleBuffer(buffer: ByteBuffer, presentationTimeUs: Long, encodedAccessUnitCount: Int): Boolean {
        if (intro != Intro.DONE) {
            val positionUs = presentationTimeUs - offsetUs
            val atStart = intro != Intro.START || positionUs in -50_000L..50_000L
            if (eligible && atStart && positionUs < 10_000_000L && buffer.isQuiet()) {
                if (intro == Intro.START) paddingLeft = encoderDelayBytes
                if (paddingLeft > 0) {
                    intro = Intro.PADDING
                    val before = buffer.remaining()
                    val handled = super.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
                    val consumed = before - buffer.remaining()
                    paddingLeft = (paddingLeft - consumed).coerceAtLeast(if (handled) 0L else 1L)
                    return handled
                }
                intro = Intro.SKIPPING
                buffer.position(buffer.limit())
                return true
            } else {
                if (intro == Intro.SKIPPING) super.handleDiscontinuity()
                intro = Intro.DONE
            }
        }
        return super.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
    }

    private fun ByteBuffer.isQuiet(): Boolean {
        if (order() != ByteOrder.LITTLE_ENDIAN || remaining() % 2 != 0) return false
        for (i in position() until limit() step 2) {
            if (getShort(i).toInt() !in -32..32) return false
        }
        return true
    }
}
