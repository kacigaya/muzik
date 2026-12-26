package app.muzik.ui

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kit.ui.Choice
import app.kit.ui.ChoiceButtons
import app.kit.ui.KitScreen
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow
import androidx.compose.ui.res.stringResource
import app.muzik.R
import app.muzik.data.Fusion
import app.muzik.data.HiddenKind
import app.muzik.data.HitRate
import app.muzik.data.MixReason
import app.muzik.data.NEW_ARTIST_REASON
import kotlin.math.roundToInt

private val STAT_LABELS = MixReason.entries.associate { it.name to it.label } + Fusion.entries.associate { it.name to it.label } + (NEW_ARTIST_REASON to "New artist")

@Composable
internal fun SuggestionSettings(model: MuzikViewModel, onBack: () -> Unit) {
    val learnFromSkips by model.learnFromSkips.collectAsStateWithLifecycle()
    val newArtists by model.newArtists.collectAsStateWithLifecycle()
    val hidden by model.hidden.collectAsStateWithLifecycle()
    var clearing by rememberSaveable { mutableStateOf(false) }
    var stats by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    KitScreen(
        stringResource(R.string.suggestions),
        painterResource(R.drawable.ic_arrow_back),
        stringResource(R.string.back),
        onBack,
        kitPage(),
        contentPadding = kitPadding(),
    ) {
        item(key = "learning") {
            SettingsGroup {
                val toggle = { on: Boolean, set: (Boolean) -> Unit ->
                    haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    set(on)
                }
                SettingsRow(stringResource(R.string.learn_from_skips), summary = stringResource(R.string.learn_from_skips_summary), index = 0, count = 2, checked = learnFromSkips, onCheckedChange = { toggle(it, model::setLearnFromSkips) })
                SettingsRow(stringResource(R.string.new_artists), summary = stringResource(R.string.new_artists_summary), index = 1, count = 2, checked = newArtists, onCheckedChange = { toggle(it, model::setNewArtists) })
            }
        }
        item(key = "hidden") {
            Text(
                "Hidden",
                style = MaterialTheme.typography.titleLargeEmphasized,
                modifier = Modifier.padding(bottom = 8.dp).semantics { heading() },
            )
            if (hidden.isEmpty()) {
                Text(
                    "Songs you mark as not interested, and artists you see less of, appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                hidden.forEachIndexed { index, item ->
                    val artist = item.kind == HiddenKind.ARTIST
                    ListItem(
                        headlineContent = { Text(item.title, style = MaterialTheme.typography.rowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = {
                            Text(if (artist) "Suggest less" else "Not interested · ${item.subtitle}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        leadingContent = { Artwork(item.thumbnail, 48.dp, shape = if (artist) CircleShape else artworkShape(48.dp)) },
                        trailingContent = {
                            WithTooltip("Show again") { IconButton({
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                model.unhide(item)
                            }) { Icon(painterResource(R.drawable.ic_close), "Show ${item.title} again") } }
                        },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.clip(segmentShape(index, hidden.size)),
                    )
                }
            }
        }
        item(key = "note") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(painterResource(R.drawable.ic_info), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Muzik ranks suggestions on this phone. YouTube only sees the songs Muzik asks it to build mixes from.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "actions") {
            TextButton(
                { clearing = true },
                Modifier.offset(x = (-12).dp),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Clear skip history") }
            TextButton({ stats = true }, Modifier.offset(x = (-12).dp)) { Text("Suggestion stats") }
        }
    }
    if (stats) SuggestionStatsSheet(model) { stats = false }
    if (clearing) {
        AlertDialog(
            onDismissRequest = { clearing = false },
            title = { Text("Clear skip history?") },
            text = { Text("Songs you skipped can show up in your suggestions again.") },
            confirmButton = {
                TextButton({
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    clearing = false
                    model.clearSkips()
                }) { Text("Clear") }
            },
            dismissButton = { TextButton({ clearing = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuggestionStatsSheet(model: MuzikViewModel, onDismiss: () -> Unit) {
    val stats by model.stats.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { model.loadStats() }
    val fusion by model.fusion.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            SheetTitle("Suggestion stats")
            Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
                stats?.let { loaded ->
                    if (loaded.reasons.isEmpty()) {
                        StatLine("No suggestions recorded yet.")
                    } else {
                        StatTitle("Played suggestions, by reason")
                        loaded.reasons.forEach { StatLine(it.sentence()) }
                        StatTitle("By ranking method")
                        loaded.fusions.forEach { StatLine(it.sentence()) }
                        StatLine("A song counts as played when you start it from Suggested for you and do not skip it. Clear skip history, and Learn from skips turned off, make these counts too high.")
                    }
                    if (loaded.sources.isNotEmpty()) {
                        StatTitle("Plays in the last 90 days, by source")
                        loaded.sources.forEach { StatLine("${it.source?.label ?: "Not recorded"}: ${count(it.plays, "play")}, ${it.skips} skipped") }
                    }
                }
                StatTitle("Ranking method (experimental)")
                ChoiceButtons(
                    Fusion.entries.map { Choice(it.label) },
                    fusion.ordinal,
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        model.setFusion(Fusion.entries[it])
                    },
                )
                StatLine("Reciprocal rank is experimental. No data yet shows that it is better.")
            }
        }
    }
}

private fun HitRate.sentence() = "${STAT_LABELS[label] ?: label}: $played of ${count(shown, "song")} played (${(100f * played / shown).roundToInt()}%), shown ${count(shows, "time")}"

@Composable
private fun StatTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMediumEmphasized, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() })
}

@Composable
private fun StatLine(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 4.dp))
}
