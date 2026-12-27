package app.muzik.controls

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import app.muzik.R
import app.muzik.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NowPlayingWidgetTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val track = Track("dQw4w9WgXcQ", "Song", "Artist", null, null, 180)

    private fun show(state: ControlState, wide: Boolean): View =
        widgetViews(context, state, null, wide).apply(context, FrameLayout(context))

    private fun View.visible(id: Int) = findViewById<View>(id).visibility == View.VISIBLE

    @Test
    fun wideWidgetShowsTheControlsThePlayerAllows() {
        val view = show(ControlState(track, playing = true, previous = false, next = true), wide = true)
        assertEquals("Song", view.findViewById<TextView>(R.id.widget_title).text.toString())
        assertEquals("Artist", view.findViewById<TextView>(R.id.widget_artist).text.toString())
        assertEquals("Pause", view.findViewById<View>(R.id.widget_toggle).contentDescription)
        assertEquals(listOf(false, true, true), listOf(R.id.widget_previous, R.id.widget_toggle, R.id.widget_next).map { view.visible(it) })
    }

    @Test
    fun narrowWidgetKeepsOnlyPlay() {
        val view = show(ControlState(track, playing = false, previous = true, next = true), wide = false)
        assertEquals("Play", view.findViewById<View>(R.id.widget_toggle).contentDescription)
        assertEquals(listOf(false, true, false), listOf(R.id.widget_previous, R.id.widget_toggle, R.id.widget_next).map { view.visible(it) })
    }

    @Test
    fun widgetWithoutASongHasNoControls() {
        val view = show(ControlState(), wide = true)
        assertEquals("Muzik", view.findViewById<TextView>(R.id.widget_title).text.toString())
        assertEquals(listOf(false, false, false), listOf(R.id.widget_previous, R.id.widget_toggle, R.id.widget_next).map { view.visible(it) })
    }
}
