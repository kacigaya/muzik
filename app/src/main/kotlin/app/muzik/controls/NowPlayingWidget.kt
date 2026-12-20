package app.muzik.controls

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Build
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.os.BundleCompat
import app.muzik.MainActivity
import app.muzik.MuzikApp
import app.muzik.R
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val WIDE_DP = 300

class NowPlayingWidgetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val control = PlaybackControl.entries.firstOrNull { it.name == intent.action }
        val controls = (context.applicationContext as MuzikApp).controls
        val pending = goAsync()
        MainScope().launch {
            try {
                withTimeoutOrNull(8_000) {
                    if (control != null) controlPlayback(context, control) else controls.showWidgets()
                }
            } finally {
                pending.finish()
            }
        }
    }
}

internal fun widgetIds(context: Context): IntArray =
    AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, NowPlayingWidgetReceiver::class.java))

internal fun updateWidgets(context: Context, state: ControlState, artwork: Bitmap?) {
    val manager = AppWidgetManager.getInstance(context)
    for (id in widgetIds(context)) {
        val options = manager.getAppWidgetOptions(id)
        val sizes = if (Build.VERSION.SDK_INT >= 31) {
            BundleCompat.getParcelableArrayList(options, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java).orEmpty()
        } else {
            emptyList()
        }
        val views = if (Build.VERSION.SDK_INT >= 31 && sizes.isNotEmpty()) {
            RemoteViews(sizes.associateWith { widgetViews(context, state, artwork, it.width >= WIDE_DP) })
        } else {
            RemoteViews(
                widgetViews(context, state, artwork, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH) >= WIDE_DP),
                widgetViews(context, state, artwork, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) >= WIDE_DP),
            )
        }
        manager.updateAppWidget(id, views)
    }
}

internal fun widgetViews(context: Context, state: ControlState, artwork: Bitmap?, wide: Boolean): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_now_playing)
    val light = if (Build.VERSION.SDK_INT >= 31) dynamicLightColorScheme(context) else lightColorScheme()
    val dark = if (Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(context) else darkColorScheme()
    val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    fun color(id: Int, method: String, role: (ColorScheme) -> Color) {
        if (Build.VERSION.SDK_INT >= 31) {
            views.setColorInt(id, method, role(light).toArgb(), role(dark).toArgb())
        } else {
            views.setInt(id, method, role(if (night) dark else light).toArgb())
        }
    }

    fun button(id: Int, control: PlaybackControl, shown: Boolean, label: String) {
        val intent = Intent(context, NowPlayingWidgetReceiver::class.java).setAction(control.name)
        views.setViewVisibility(id, if (shown) View.VISIBLE else View.GONE)
        views.setContentDescription(id, label)
        views.setOnClickPendingIntent(id, PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE))
    }

    val track = state.track
    color(R.id.widget_surface, "setColorFilter") { it.surface }
    if (artwork != null) {
        views.setImageViewBitmap(R.id.widget_art, artwork)
        views.setInt(R.id.widget_art, "setColorFilter", 0)
    } else {
        views.setImageViewResource(R.id.widget_art, R.drawable.ic_music_note)
        color(R.id.widget_art, "setColorFilter") { it.onSurfaceVariant }
    }
    views.setTextViewText(R.id.widget_title, track?.title ?: "Muzik")
    views.setTextViewText(R.id.widget_artist, track?.artist ?: "Open Muzik to play a song")
    color(R.id.widget_title, "setTextColor") { it.onSurface }
    color(R.id.widget_artist, "setTextColor") { it.onSurfaceVariant }
    views.setOnClickPendingIntent(
        R.id.widget_text,
        PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE),
    )
    button(R.id.widget_previous, PlaybackControl.PREVIOUS, wide && state.previous, "Previous song")
    button(R.id.widget_toggle, PlaybackControl.TOGGLE, track != null, if (state.playing) "Pause" else "Play")
    button(R.id.widget_next, PlaybackControl.NEXT, wide && state.next, "Next song")
    views.setImageViewResource(R.id.widget_toggle_icon, if (state.playing) R.drawable.ic_pause else R.drawable.ic_play_arrow)
    color(R.id.widget_previous, "setColorFilter") { it.onSurface }
    color(R.id.widget_next, "setColorFilter") { it.onSurface }
    color(R.id.widget_toggle_fill, "setColorFilter") { it.primaryContainer }
    color(R.id.widget_toggle_icon, "setColorFilter") { it.onPrimaryContainer }
    return views
}
