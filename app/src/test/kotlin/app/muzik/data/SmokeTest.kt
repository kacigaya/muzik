package app.muzik.data

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.schabi.newpipe.extractor.NewPipe
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SmokeTest {
    @Test
    fun replaysTheRecordedAlbumMixesAndAudioLookup() {
        val assets = File("src/smoke/assets")
        val original = NewPipe.getDownloader()
        try {
            Smoke.replay(assets.resolve(Smoke.FIXTURE).inputStream(), assets.resolve(Smoke.PLAYER).inputStream())
            val audio = Smoke.run()
            assertEquals(140, audio.itag)
            assertEquals("lYBUbBu4W08", audio.videoId)
        } finally {
            NewPipe.init(original)
        }
    }
}
