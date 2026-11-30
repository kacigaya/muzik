package app.muzik.controls

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.muzik.MuzikApp
import app.muzik.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PlaybackTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var updates: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        updates?.cancel()
        updates = scope.launch {
            (application as MuzikApp).controls.state.collect(::show)
        }
    }

    private fun show(current: ControlState) {
        qsTile?.apply {
            state = when {
                current.track == null -> Tile.STATE_UNAVAILABLE
                current.playing -> Tile.STATE_ACTIVE
                else -> Tile.STATE_INACTIVE
            }
            icon = Icon.createWithResource(this@PlaybackTileService, if (current.playing) R.drawable.ic_pause else R.drawable.ic_play_arrow)
            contentDescription = if (current.playing) "Pause Muzik" else "Play Muzik"
            updateTile()
        }
    }

    override fun onStopListening() {
        updates?.cancel()
        updates = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        scope.launch { controlPlayback(this@PlaybackTileService, PlaybackControl.TOGGLE) }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
