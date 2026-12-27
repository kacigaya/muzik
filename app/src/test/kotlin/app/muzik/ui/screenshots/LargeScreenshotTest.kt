package app.muzik.ui.screenshots

import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import app.muzik.ui.Loadable
import app.muzik.ui.fixtures.ScreenshotCase
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w1280dp-h800dp-xhdpi")
class LargeScreenshotTest : ScreenshotCase() {
    @Test
    fun albumListDetail() {
        show()
        search()
        openAlbum()
        capture("collection/album_large")
    }

    @Test
    fun mixListDetail() {
        seedMixes()
        show()
        awaitRoom { (model.suggestions.value as? Loadable.Ready)?.value?.mixes?.size == 2 }
        compose.onNodeWithText("Mix · Your last song").performSemanticsAction(SemanticsActions.OnClick)
        awaitRoom { model.mix.value is Loadable.Ready }
        capture("home/mix_large")
    }
}
