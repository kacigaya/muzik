package app.muzik.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.foundation.shape.CircleShape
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
import app.kit.ui.KitScreen
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow
import app.kit.ui.ThemePicker
import app.kit.ui.dynamicColorAvailable
import app.muzik.R

@Composable
internal fun SettingsContent(model: MuzikViewModel, onBack: () -> Unit, openSuggestions: () -> Unit, openAbout: () -> Unit) {
    val learnFromSkips by model.learnFromSkips.collectAsStateWithLifecycle()
    val newArtists by model.newArtists.collectAsStateWithLifecycle()
    val hidden by model.hidden.collectAsStateWithLifecycle()
    val backup by model.backup.collectAsStateWithLifecycle()
    val updateState by model.updates.state.collectAsStateWithLifecycle()
    val updateCheck by model.updates.lastCheck.collectAsStateWithLifecycle()
    val themeMode by model.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by model.dynamicColor.collectAsStateWithLifecycle()
    val tiltCover by model.tiltCover.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val canTilt = remember(context) { tiltSensor(context) != null }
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
    KitScreen(
        stringResource(R.string.settings),
        painterResource(R.drawable.ic_arrow_back),
        stringResource(R.string.back),
        onBack,
        kitPage(),
        contentPadding = kitPadding(),
    ) {
        item(key = "appearance") {
            SettingsGroup(title = stringResource(R.string.settings_appearance)) {
                val colorRows = if (dynamicColorAvailable) 1 else 0
                val count = 1 + colorRows + if (canTilt) 1 else 0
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
                    icon = {
                        painterResource(
                            when (it) {
                                ThemeMode.System -> R.drawable.ic_contrast
                                ThemeMode.Light -> R.drawable.ic_light_mode
                                ThemeMode.Dark -> R.drawable.ic_bedtime
                            },
                        )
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
                    icon = painterResource(R.drawable.ic_palette),
                    index = 1,
                    count = count,
                )
                if (canTilt) {
                    SettingsRow(
                        stringResource(R.string.tilt_cover),
                        summary = stringResource(R.string.tilt_cover_summary),
                        icon = painterResource(R.drawable.ic_library_music),
                        index = 1 + colorRows,
                        count = count,
                        checked = tiltCover,
                        onCheckedChange = {
                            haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                            model.setTiltCover(it)
                        },
                    )
                }
            }
        }
        item(key = "music") {
            SettingsGroup(title = stringResource(R.string.settings_music)) {
                val summary = listOfNotNull(
                    stringResource(R.string.suggestions_learns).takeIf { learnFromSkips },
                    stringResource(R.string.suggestions_new_artists).takeIf { newArtists },
                    stringResource(R.string.suggestions_hidden, hidden.size).takeIf { hidden.isNotEmpty() },
                ).joinToString(" · ").ifEmpty { stringResource(R.string.suggestions_summary) }
                SettingsRow(stringResource(R.string.suggestions), summary = summary, icon = painterResource(R.drawable.ic_queue_music), index = 0, count = 1, onClick = openSuggestions)
            }
        }
        item(key = "library") {
            SettingsGroup(title = stringResource(R.string.settings_library)) {
                SettingsRow(stringResource(R.string.save_backup), summary = stringResource(R.string.save_backup_summary), icon = painterResource(R.drawable.ic_upload), index = 0, count = 2, enabled = !busy) {
                    model.clearBackupStatus()
                    save.launch("muzik-backup.json")
                }
                SettingsRow(stringResource(R.string.restore_backup), summary = stringResource(R.string.restore_backup_summary), icon = painterResource(R.drawable.ic_history), index = 1, count = 2, enabled = !busy) {
                    model.clearBackupStatus()
                    restore.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                }
            }
            Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                when (val status = backup) {
                    Loadable.Idle -> Unit
                    Loadable.Loading -> Note(stringResource(R.string.backup_working), loading = true)
                    is Loadable.Ready -> Note(status.value, R.drawable.ic_download_done, MaterialTheme.colorScheme.primary)
                    is Loadable.Failed -> Note(status.message, R.drawable.ic_info, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.error)
                }
                Note(stringResource(R.string.backup_note), R.drawable.ic_info)
            }
        }
        item(key = "about") {
            SettingsGroup(title = stringResource(R.string.about)) {
                UpdateRow(updateState, updateCheck, onCheck = { model.updates.check(force = true) }, onShow = model.updates::show, index = 0, count = 2)
                SettingsRow(stringResource(R.string.about), summary = stringResource(R.string.about_summary), icon = painterResource(R.drawable.ic_info), index = 1, count = 2, onClick = openAbout)
            }
        }
    }
}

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
