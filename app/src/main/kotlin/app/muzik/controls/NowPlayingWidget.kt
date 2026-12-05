package app.muzik.controls

import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.appwidget.AppWidgetManager
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.material3.ColorProviders
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.muzik.MainActivity
import app.muzik.MuzikApp
import app.muzik.R
import app.muzik.data.trustedArtworkUrl

private val widgetControl = ActionParameters.Key<String>("playback_control")

class NowPlayingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = NowPlayingWidget()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, javaClass))
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        } else {
            super.onReceive(context, intent)
        }
    }
}

class NowPlayingWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val controls = (context.applicationContext as MuzikApp).controls
        val colors = if (Build.VERSION.SDK_INT >= 31) {
            ColorProviders(dynamicLightColorScheme(context), dynamicDarkColorScheme(context))
        } else {
            ColorProviders(lightColorScheme(), darkColorScheme())
        }
        provideContent {
            val state by controls.state.collectAsState()
            val artwork by controls.artwork.collectAsState()
            val visibleArt = artwork.second.takeIf { artwork.first == trustedArtworkUrl(state.track?.thumbnail) }
            GlanceTheme(colors = colors) {
                WidgetContent(state, visibleArt?.let { ImageProvider(it) })
            }
        }
    }
}

@Composable
private fun WidgetContent(state: ControlState, artwork: ImageProvider?) {
    val colors = GlanceTheme.colors
    val wide = LocalSize.current.width >= 300.dp
    val track = state.track
    Row(
        modifier = GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(20.dp)
            .background(colors.surface).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = artwork ?: ImageProvider(R.drawable.ic_music_note),
            contentDescription = null,
            colorFilter = if (artwork == null) ColorFilter.tint(colors.onSurfaceVariant) else null,
            modifier = GlanceModifier.size(48.dp).cornerRadius(8.dp),
        )
        Column(GlanceModifier.defaultWeight().padding(horizontal = 8.dp).clickable(actionStartActivity<MainActivity>())) {
            Text(
                text = track?.title ?: "Muzik",
                style = TextStyle(color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
            Text(
                text = track?.artist ?: "Open Muzik to play a song",
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp),
                maxLines = 1,
            )
        }
        if (wide && state.previous) ControlButton(PlaybackControl.PREVIOUS, R.drawable.ic_skip_previous, "Previous song")
        if (track != null) {
            ControlButton(
                PlaybackControl.TOGGLE,
                if (state.playing) R.drawable.ic_pause else R.drawable.ic_play_arrow,
                if (state.playing) "Pause" else "Play",
                primary = true,
            )
        }
        if (wide && state.next) ControlButton(PlaybackControl.NEXT, R.drawable.ic_skip_next, "Next song")
    }
}

@Composable
private fun ControlButton(control: PlaybackControl, @DrawableRes icon: Int, label: String, primary: Boolean = false) {
    val colors = GlanceTheme.colors
    val modifier = GlanceModifier.size(48.dp).cornerRadius(24.dp)
        .semantics { contentDescription = label }
        .clickable(actionRunCallback<WidgetPlaybackAction>(actionParametersOf(widgetControl to control.name)))
    Box(
        modifier = if (primary) modifier.background(colors.primaryContainer) else modifier,
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(if (primary) colors.onPrimaryContainer else colors.onSurface),
            modifier = GlanceModifier.size(24.dp),
        )
    }
}

@Keep
class WidgetPlaybackAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val control = PlaybackControl.entries.firstOrNull { it.name == parameters[widgetControl] } ?: return
        controlPlayback(context, control)
    }
}
