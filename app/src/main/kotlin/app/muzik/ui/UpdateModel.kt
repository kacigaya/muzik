package app.muzik.ui

import android.content.Context
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import app.muzik.BuildConfig
import app.muzik.MuzikApp
import app.muzik.data.AppUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface UpdateState {
    data object None : UpdateState
    data class Available(val update: AppUpdate) : UpdateState
    data class Downloading(val update: AppUpdate, val progress: Float) : UpdateState
    data class Failed(val update: AppUpdate) : UpdateState
}

private const val UPDATE_CHECK_INTERVAL_MS = 12 * 60 * 60 * 1000L

internal class UpdateModel(private val scope: CoroutineScope, private val app: MuzikApp) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.None)
    val state: StateFlow<UpdateState> = _state.asStateFlow()
    private var job: Job? = null
    private val preferences = app.getSharedPreferences("updates", Context.MODE_PRIVATE)
    @VisibleForTesting internal var latestUpdate: suspend () -> AppUpdate? = { app.updates.latest(BuildConfig.VERSION_NAME) }
    @VisibleForTesting internal var downloadUpdate: suspend (AppUpdate, suspend (Float) -> Unit) -> File = app.updates::download

    private val _lastCheck = MutableStateFlow<Loadable<Long>>(
        preferences.getLong("succeeded", 0).let { if (it > 0) Loadable.Ready(it) else Loadable.Idle },
    )
    val lastCheck: StateFlow<Loadable<Long>> = _lastCheck.asStateFlow()

    fun check(now: Long = System.currentTimeMillis(), force: Boolean = false) {
        if (_lastCheck.value == Loadable.Loading) return
        if (!force && now - preferences.getLong("checked", 0) in 0 until UPDATE_CHECK_INTERVAL_MS) return
        preferences.edit { putLong("checked", now) }
        _lastCheck.value = Loadable.Loading
        scope.launch {
            when (val result = load { latestUpdate() }) {
                is Loadable.Ready -> {
                    preferences.edit { putLong("succeeded", now) }
                    _lastCheck.value = Loadable.Ready(now)
                    val update = result.value
                    if (update != null && _state.value == UpdateState.None) _state.value = UpdateState.Available(update)
                }
                else -> _lastCheck.value = Loadable.Failed("Could not check for updates.")
            }
        }
    }

    fun install() {
        val update = when (val state = _state.value) {
            is UpdateState.Available -> state.update
            is UpdateState.Failed -> state.update
            else -> return
        }
        _state.value = UpdateState.Downloading(update, 0f)
        job = scope.launch {
            var pending: File? = null
            try {
                val file = downloadUpdate(update) { progress ->
                    withContext(Dispatchers.Main.immediate) {
                        this@launch.ensureActive()
                        _state.value = UpdateState.Downloading(update, progress)
                    }
                }
                pending = file
                ensureActive()
                app.updates.install(file)
                pending = null
                _state.value = UpdateState.None
            } catch (cause: CancellationException) {
                throw cause
            } catch (cause: Exception) {
                ensureActive()
                Log.w("MuzikUpdate", cause.javaClass.name)
                _state.value = UpdateState.Failed(update)
            } finally {
                pending?.delete()
            }
        }
    }

    fun dismiss() {
        job?.cancel()
        _state.value = UpdateState.None
    }
}
