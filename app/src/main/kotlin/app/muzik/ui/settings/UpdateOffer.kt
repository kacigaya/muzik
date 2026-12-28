package app.muzik.ui.settings

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.kit.update.LastCheck
import app.kit.update.UpdateCheckRow
import app.kit.update.UpdateSheet
import app.kit.update.UpdateState
import app.kit.update.UpdateStrings
import app.muzik.BuildConfig
import app.muzik.R

@Composable
private fun updateStrings(): UpdateStrings {
    val resources = LocalResources.current
    return UpdateStrings(
        title = { resources.getString(R.string.update_title, it) },
        message = stringResource(R.string.update_message, BuildConfig.VERSION_NAME),
        update = stringResource(R.string.update),
        install = stringResource(R.string.update_install),
        tryAgain = stringResource(R.string.try_again),
        later = stringResource(R.string.later),
        cancel = stringResource(R.string.update_cancel),
        downloading = { resources.getString(R.string.update_downloading, it) },
        failed = stringResource(R.string.update_failed),
        downloadingUnknown = stringResource(R.string.update_downloading_unknown),
        verifying = stringResource(R.string.update_verifying),
        hide = stringResource(R.string.update_hide),
    )
}

@Composable
internal fun updateStatus(state: UpdateState, check: LastCheck) = when (state) {
    is UpdateState.Available -> stringResource(R.string.update_available, state.update.version)
    is UpdateState.Downloading -> {
        val progress = state.progress
        when {
            state.verifying -> stringResource(R.string.update_verifying)
            progress == null -> stringResource(R.string.update_downloading_unknown)
            else -> stringResource(R.string.update_downloading, (progress * 100).toInt())
        }
    }
    is UpdateState.Ready -> stringResource(R.string.update_ready, state.update.version)
    is UpdateState.Failed -> stringResource(R.string.update_failed)
    UpdateState.None -> when (check) {
        LastCheck.Never -> stringResource(R.string.update_never)
        LastCheck.Checking -> stringResource(R.string.update_checking)
        is LastCheck.Done -> stringResource(R.string.update_checked, DateUtils.getRelativeTimeSpanString(check.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS))
        LastCheck.Failed -> stringResource(R.string.update_check_failed)
    }
}

@Composable
internal fun UpdateOffer(state: UpdateState, visible: Boolean, onUpdate: () -> Unit, onCancel: () -> Unit, onHide: () -> Unit) =
    UpdateSheet(state, visible, updateStrings(), painterResource(R.drawable.ic_download), onUpdate, onCancel, onHide)

@Composable
internal fun UpdateRow(state: UpdateState, check: LastCheck, onCheck: () -> Unit, onShow: () -> Unit, index: Int, count: Int) =
    UpdateCheckRow(
        stringResource(R.string.settings_app_version, BuildConfig.VERSION_NAME),
        updateStatus(state, check),
        checking = check == LastCheck.Checking,
        checkLabel = stringResource(R.string.update_check),
        checkDescription = stringResource(R.string.update_check_description),
        checkIcon = painterResource(R.drawable.ic_download),
        onCheck = onCheck,
        state = state,
        strings = updateStrings(),
        onShow = onShow,
        icon = painterResource(R.drawable.ic_music_note),
        index = index,
        count = count,
    )
