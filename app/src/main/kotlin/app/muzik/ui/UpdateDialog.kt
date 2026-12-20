package app.muzik.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.kit.update.UpdateDialog
import app.kit.update.UpdateState
import app.kit.update.UpdateStrings
import app.muzik.BuildConfig
import app.muzik.R

@Composable
internal fun UpdateOffer(state: UpdateState, onUpdate: () -> Unit, onDismiss: () -> Unit) {
    val resources = LocalResources.current
    UpdateDialog(
        state,
        UpdateStrings(
            title = { resources.getString(R.string.update_title, it) },
            message = stringResource(R.string.update_message, BuildConfig.VERSION_NAME),
            update = stringResource(R.string.update),
            install = stringResource(R.string.update_install),
            tryAgain = stringResource(R.string.try_again),
            later = stringResource(R.string.later),
            cancel = stringResource(R.string.cancel),
            downloading = { resources.getString(R.string.update_downloading, it) },
            failed = stringResource(R.string.update_failed),
        ),
        painterResource(R.drawable.ic_download),
        onUpdate,
        onDismiss,
    )
}
