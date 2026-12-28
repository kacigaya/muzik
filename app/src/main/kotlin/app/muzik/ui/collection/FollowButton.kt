@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.collection

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.muzik.R
import app.muzik.data.model.MusicCollection
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.layout.WithTooltip
import kotlinx.coroutines.launch

@Composable
private fun rememberFollowToggle(model: MuzikViewModel, collection: MusicCollection, message: String, notify: (String) -> Unit): Pair<Boolean, (Boolean) -> Unit> {
    val follows by model.follows.collectAsStateWithLifecycle()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val haptics = LocalHapticFeedback.current
    val onChange: (Boolean) -> Unit = { follow ->
        haptics.performHapticFeedback(if (follow) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        if (follow && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        model.toggleFollow(collection)
        if (follow) notify(message)
    }
    return Pair(follows.any { it.id == collection.id }, onChange)
}

private fun followIcon(following: Boolean) = if (following) R.drawable.ic_notifications_active else R.drawable.ic_notifications_outline

@Composable
internal fun FollowButton(model: MuzikViewModel, collection: MusicCollection, message: String, notify: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (following, onChange) = rememberFollowToggle(model, collection, message, notify)
    ToggleButton(
        checked = following,
        onCheckedChange = onChange,
        colors = ToggleButtonDefaults.colors(
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
            checkedContainerColor = scheme.secondaryContainer,
            checkedContentColor = scheme.onSecondaryContainer,
        ),
        contentPadding = ButtonDefaults.SmallContentPadding,
        modifier = Modifier.padding(start = 4.dp, end = 8.dp).heightIn(40.dp, 40.dp * LocalDensity.current.fontScale),
    ) {
        Icon(painterResource(followIcon(following)), null, Modifier.size(ButtonDefaults.SmallIconSize))
        Text(if (following) "Following" else "Follow", Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
}

@Composable
internal fun FollowIconButton(model: MuzikViewModel, collection: MusicCollection, message: String, notify: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (following, onChange) = rememberFollowToggle(model, collection, message, notify)
    WithTooltip(if (following) "Following" else "Follow") {
        FilledIconToggleButton(
            checked = following,
            onCheckedChange = onChange,
            shapes = IconButtonDefaults.toggleableShapes(),
            modifier = Modifier.size(ButtonDefaults.MediumContainerHeight),
            colors = IconButtonDefaults.filledIconToggleButtonColors(
                containerColor = Color.Transparent,
                contentColor = scheme.onSurface,
                checkedContainerColor = scheme.secondaryContainer,
                checkedContentColor = scheme.onSecondaryContainer,
            ),
        ) { Icon(painterResource(followIcon(following)), "Follow") }
    }
}
