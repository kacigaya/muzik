@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.components.tracks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.work.WorkInfo
import app.muzik.data.model.Download
import app.muzik.download.DOWNLOAD_ID
import app.muzik.download.DOWNLOAD_PROGRESS

data class DownloadBatch(val ids: Set<String>, val active: Set<String>) {
    val done get() = ids.size - active.size
}

data class DownloadInfo(
    val progress: Map<String, Float> = emptyMap(),
    val reasons: Map<String, String> = emptyMap(),
    val online: Boolean = true,
    val batch: DownloadBatch? = null,
) {
    val fraction: Float
        get() = batch?.let { (it.done + it.active.sumOf { id -> (progress[id] ?: 0f).toDouble() }.toFloat()) / it.ids.size } ?: 0f

    val label: String?
        get() = batch?.let {
            if (online) "Downloading ${minOf(it.ids.size, it.done + 1)} of ${it.ids.size}"
            else "Waiting for a connection · ${it.done} of ${it.ids.size} done"
        }
}

fun nextBatch(batch: DownloadBatch?, active: Set<String>): DownloadBatch? =
    if (active.isEmpty()) null else DownloadBatch(batch?.ids.orEmpty() + active, active)

fun downloadInfo(infos: List<WorkInfo>, online: Boolean, batch: DownloadBatch?, rows: List<Download>): DownloadInfo {
    val progress = mutableMapOf<String, Float>()
    for (info in infos) {
        if (info.state != WorkInfo.State.RUNNING) continue
        val id = info.progress.getString(DOWNLOAD_ID) ?: continue
        progress[id] = info.progress.getFloat(DOWNLOAD_PROGRESS, 0f)
    }
    val reasons = rows.mapNotNull { row -> row.failure?.let { row.trackId to it } }.toMap()
    return DownloadInfo(progress, reasons, online, batch)
}

val LocalDownloadInfo = compositionLocalOf<State<DownloadInfo>> { mutableStateOf(DownloadInfo()) }

@Composable
fun DownloadRing(progress: Float, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(progress, WavyProgressIndicatorDefaults.ProgressAnimationSpec, label = "download ring")
    CircularProgressIndicator(
        progress = { shown },
        modifier = modifier.size(16.dp).semantics { contentDescription = "Downloading, ${(progress * 100).toInt()}%" },
        strokeWidth = 2.dp,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        gapSize = 0.dp,
    )
}

@Composable
fun DownloadBar(info: DownloadInfo, title: String, modifier: Modifier = Modifier) {
    val label = info.label ?: return
    val shown by animateFloatAsState(info.fraction, WavyProgressIndicatorDefaults.ProgressAnimationSpec, label = "download bar")
    Column(
        modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp).clearAndSetSemantics {
            contentDescription = title
            stateDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo(info.fraction, 0f..1f)
        },
    ) {
        Text(label, Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LinearWavyProgressIndicator(
            progress = { shown },
            modifier = Modifier.fillMaxWidth(),
            amplitude = { if (info.online) 1f else 0f },
        )
    }
}
