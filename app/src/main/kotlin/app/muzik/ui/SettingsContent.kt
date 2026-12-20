package app.muzik.ui

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.kit.theme.ThemeMode
import app.kit.ui.DynamicColorRow
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow
import app.kit.ui.ThemePicker
import app.kit.ui.dynamicColorAvailable
import app.muzik.BuildConfig
import app.muzik.R

private val GROUP = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp)

@Composable
internal fun SettingsContent(model: MuzikViewModel, modifier: Modifier, openSuggestions: () -> Unit, openAbout: () -> Unit) {
    val learnFromSkips by model.learnFromSkips.collectAsStateWithLifecycle()
    val newArtists by model.newArtists.collectAsStateWithLifecycle()
    val hidden by model.hidden.collectAsStateWithLifecycle()
    val backup by model.backup.collectAsStateWithLifecycle()
    val updateCheck by model.updates.lastCheck.collectAsStateWithLifecycle()
    val themeMode by model.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by model.dynamicColor.collectAsStateWithLifecycle()
    val busy = backup == Loadable.Loading
    val haptics = LocalHapticFeedback.current
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            model.saveBackup(it)
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            model.restoreBackup(it)
        }
    }
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp + LocalMiniPlayerInset.current)) {
        SettingsGroup(GROUP, title = stringResource(R.string.settings_appearance)) {
            val count = if (dynamicColorAvailable) 2 else 1
            ThemePicker(
                themeMode,
                {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    model.setThemeMode(it)
                },
                stringResource(R.string.theme),
                {
                    when (it) {
                        ThemeMode.System -> stringResource(R.string.theme_system)
                        ThemeMode.Light -> stringResource(R.string.theme_light)
                        ThemeMode.Dark -> stringResource(R.string.theme_dark)
                    }
                },
                count = count,
            )
            DynamicColorRow(
                dynamicColor,
                {
                    haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    model.setDynamicColor(it)
                },
                stringResource(R.string.dynamic_color),
                stringResource(R.string.dynamic_color_summary),
                index = 1,
                count = count,
            )
        }
        SettingsGroup(GROUP, title = stringResource(R.string.settings_music)) {
            val summary = listOfNotNull(
                stringResource(R.string.suggestions_learns).takeIf { learnFromSkips },
                stringResource(R.string.suggestions_new_artists).takeIf { newArtists },
                stringResource(R.string.suggestions_hidden, hidden.size).takeIf { hidden.isNotEmpty() },
            ).joinToString(" · ").ifEmpty { stringResource(R.string.suggestions_summary) }
            SettingsRow(stringResource(R.string.suggestions), summary = summary, icon = painterResource(R.drawable.ic_queue_music), index = 0, count = 1, onClick = openSuggestions)
        }
        SettingsGroup(GROUP, title = stringResource(R.string.settings_library)) {
            SettingsRow(stringResource(R.string.save_backup), summary = stringResource(R.string.save_backup_summary), icon = painterResource(R.drawable.ic_upload), index = 0, count = 2, enabled = !busy) {
                model.clearBackupStatus()
                save.launch("muzik-backup.json")
            }
            SettingsRow(stringResource(R.string.restore_backup), summary = stringResource(R.string.restore_backup_summary), icon = painterResource(R.drawable.ic_history), index = 1, count = 2, enabled = !busy) {
                model.clearBackupStatus()
                restore.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
            }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
            when (val status = backup) {
                Loadable.Idle -> Unit
                Loadable.Loading -> Note(stringResource(R.string.backup_working), loading = true)
                is Loadable.Ready -> Note(status.value, R.drawable.ic_download_done, MaterialTheme.colorScheme.primary)
                is Loadable.Failed -> Note(status.message, R.drawable.ic_info, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.error)
            }
            Note(stringResource(R.string.backup_note), R.drawable.ic_info)
        }
        SettingsGroup(GROUP, title = "About") {
            val status = when (val check = updateCheck) {
                Loadable.Idle -> "Not checked yet"
                Loadable.Loading -> "Checking for updates"
                is Loadable.Ready -> "Last checked ${DateUtils.getRelativeTimeSpanString(check.value, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)}"
                is Loadable.Failed -> check.message
            }
            SettingsRow("Muzik ${BuildConfig.VERSION_NAME}", summary = status, icon = painterResource(R.drawable.ic_music_note), index = 0, count = 2, trailing = {
                Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                    if (updateCheck == Loadable.Loading) {
                        CheckingIndicator()
                    } else {
                        SmallTonalButton("Check", R.drawable.ic_download, "Check for updates") {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            model.updates.check(force = true)
                        }
                    }
                }
            })
            SettingsRow(stringResource(R.string.about), summary = stringResource(R.string.about_summary), icon = painterResource(R.drawable.ic_info), index = 1, count = 2, onClick = openAbout)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CheckingIndicator() = LoadingIndicator(Modifier.size(32.dp))

@Composable
internal fun segmentColors() = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Note(
    text: String,
    icon: Int? = null,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    loading: Boolean = false,
) {
    Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            loading -> LoadingIndicator(Modifier.size(16.dp))
            icon != null -> Icon(painterResource(icon), null, Modifier.size(16.dp), tint = tint)
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}
