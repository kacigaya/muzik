package app.muzik.playback

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.metadata.MetadataOutput
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.video.VideoRendererEventListener
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.extractor.mp4.Mp4Extractor
import androidx.media3.extractor.text.SubtitleParser
import java.nio.ByteBuffer
import java.nio.ByteOrder

@OptIn(UnstableApi::class)
internal class MusicRenderers(private val context: Context, private val isAlternative: (String) -> Boolean) : RenderersFactory {
    override fun createRenderers(
        eventHandler: Handler,
        videoRendererEventListener: VideoRendererEventListener,
        audioRendererEventListener: AudioRendererEventListener,
        textRendererOutput: TextOutput,
        metadataRendererOutput: MetadataOutput,
    ): Array<Renderer> = arrayOf(
        MediaCodecAudioRenderer(
            context,
            MediaCodecSelector.DEFAULT,
            eventHandler,
            audioRendererEventListener,
            LeadingSilenceSink(DefaultAudioSink.Builder(context).build(), isAlternative),
        ),
    )
}

@OptIn(UnstableApi::class)
internal fun musicExtractors() = ExtractorsFactory {
    arrayOf<Extractor>(
        Mp4Extractor(SubtitleParser.Factory.UNSUPPORTED),
        FragmentedMp4Extractor(SubtitleParser.Factory.UNSUPPORTED),
        MatroskaExtractor(SubtitleParser.Factory.UNSUPPORTED),
    )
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
