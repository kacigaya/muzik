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
import app.kit.ui.ThemePicker
import app.kit.ui.dynamicColorAvailable
import app.muzik.BuildConfig
import app.muzik.R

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
        GroupLabel(stringResource(R.string.settings_appearance))
        SettingsGroup {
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
        GroupLabel("Music")
        SettingsGroup {
            val summary = listOfNotNull(
                "Learns from skips".takeIf { learnFromSkips },
                "Mixes in new artists".takeIf { newArtists },
                "${hidden.size} hidden".takeIf { hidden.isNotEmpty() },
            ).joinToString(" · ").ifEmpty { "Mixes and suggestions" }
            SettingRow(0, 1, R.drawable.ic_queue_music, "Suggestions", summary, onClick = openSuggestions)
        }
        GroupLabel("Your library")
        SettingsGroup {
            SettingRow(0, 2, R.drawable.ic_upload, "Save backup", "Liked songs, playlists, follows, and play history", enabled = !busy) {
                model.clearBackupStatus()
                save.launch("muzik-backup.json")
            }
            SettingRow(1, 2, R.drawable.ic_history, "Restore backup", "Merges a backup file into this library", enabled = !busy) {
                model.clearBackupStatus()
                restore.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
            }
        }
        Column(Modifier.padding(horizontal = 32.dp, vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
            when (val status = backup) {
                Loadable.Idle -> Unit
                Loadable.Loading -> Note("Working on your backup…", loading = true)
                is Loadable.Ready -> Note(status.value, R.drawable.ic_download_done, MaterialTheme.colorScheme.primary)
                is Loadable.Failed -> Note(status.message, R.drawable.ic_info, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.error)
            }
            Note("A backup does not hold downloads. Restored follows download their new songs again.", R.drawable.ic_info)
        }
        GroupLabel("About")
        SettingsGroup {
            val status = when (val check = updateCheck) {
                Loadable.Idle -> "Not checked yet"
                Loadable.Loading -> "Checking for updates"
                is Loadable.Ready -> "Last checked ${DateUtils.getRelativeTimeSpanString(check.value, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)}"
                is Loadable.Failed -> check.message
            }
            SettingInfo(0, 2, R.drawable.ic_music_note, "Muzik ${BuildConfig.VERSION_NAME}", status) {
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
            }
            SettingRow(1, 2, R.drawable.ic_info, stringResource(R.string.about), stringResource(R.string.about_summary), onClick = openAbout)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CheckingIndicator() = LoadingIndicator(Modifier.size(32.dp))

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
    )
}

@Composable
internal fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), content = content)
}

@Composable
private fun SettingIcon(icon: Int) {
    Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun SettingRow(index: Int, count: Int, icon: Int, title: String, detail: String, enabled: Boolean = true, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        enabled = enabled,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = segmentColors(),
        leadingContent = { SettingIcon(icon) },
        supportingContent = { Text(detail) },
    ) { Text(title, style = MaterialTheme.typography.titleMedium) }
}

@Composable
private fun SettingInfo(index: Int, count: Int, icon: Int, title: String, detail: String, trailing: @Composable () -> Unit) {
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = segmentColors(),
        leadingContent = { SettingIcon(icon) },
        supportingContent = { Text(detail) },
        trailingContent = trailing,
    ) { Text(title, style = MaterialTheme.typography.titleMedium) }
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
