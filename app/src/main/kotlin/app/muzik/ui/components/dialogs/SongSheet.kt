package app.muzik.ui.components.dialogs

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kit.ui.SheetAction
import app.muzik.data.model.Track
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.layout.formatTime
import app.muzik.ui.components.motion.RecedePage
import kotlinx.coroutines.launch

@Composable
fun sheetAction(label: String, icon: Int, summary: String? = null, enabled: Boolean = true, destructive: Boolean = false, onClick: () -> Unit) =
    SheetAction(label, painterResource(icon), summary, enabled, destructive, onClick)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongSheet(onDismiss: () -> Unit, actions: List<SheetAction>, primary: List<SheetAction> = emptyList(), header: @Composable () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var chosen by remember { mutableStateOf(false) }
    val choose = { action: SheetAction ->
        if (!chosen) {
            chosen = true
            scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss(); action.onClick() }
        }
    }
    if (sheet.targetValue != SheetValue.Hidden) RecedePage()
    ModalBottomSheet(onDismiss, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            header()
            if (primary.isNotEmpty()) PrimaryActions(primary, choose)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (group in actions.partition { !it.destructive }.toList().filter { it.isNotEmpty() }) {
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        group.forEachIndexed { index, action -> SheetRow(action, index, group.size) { choose(action) } }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PrimaryActions(actions: List<SheetAction>, choose: (SheetAction) -> Unit) {
    if (LocalDensity.current.fontScale >= 1.5f) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            actions.forEachIndexed { index, action ->
                PrimaryAction(action, index == 0, Modifier.fillMaxWidth(), remember { MutableInteractionSource() }) { choose(action) }
            }
        }
        return
    }
    ButtonGroup(overflowIndicator = {}, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.forEachIndexed { index, action ->
            customItem(
                buttonGroupContent = {
                    val touch = remember { MutableInteractionSource() }
                    PrimaryAction(action, index == 0, Modifier.weight(1f).animateWidth(touch), touch) { choose(action) }
                },
                menuContent = {},
            )
        }
    }
}

@Composable
private fun PrimaryAction(action: SheetAction, filled: Boolean, modifier: Modifier, touch: MutableInteractionSource, onClick: () -> Unit) {
    val height = ButtonDefaults.MediumContainerHeight
    Button(
        onClick,
        ButtonDefaults.shapesFor(height),
        modifier.heightIn(height),
        action.enabled,
        colors = if (filled) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
        contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
        interactionSource = touch,
    ) {
        Icon(action.icon, null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
        Text(
            action.label,
            Modifier.padding(start = ButtonDefaults.iconSpacingFor(height)),
            style = ButtonDefaults.textStyleFor(height),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SheetRow(action: SheetAction, index: Int, count: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val content = if (action.destructive) scheme.error else scheme.onSurface
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        enabled = action.enabled,
        colors = ListItemDefaults.segmentedColors(
            containerColor = scheme.surfaceContainer,
            contentColor = content,
            disabledContainerColor = scheme.surfaceContainer,
        ),
        leadingContent = {
            Icon(action.icon, null, Modifier.size(20.dp).alpha(if (action.enabled) 1f else 0.38f), if (action.destructive) content else scheme.onSurfaceVariant)
        },
        supportingContent = action.summary?.let { { Text(it) } },
        content = { Text(action.label) },
    )
}

@Composable
fun TrackSheetHeader(track: Track) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Artwork(track.thumbnail, 48.dp)
        Column(Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val details = if (track.durationSeconds > 0) "${track.artist} · ${formatTime(track.durationSeconds * 1000)}" else track.artist
            Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun SheetTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLargeEmphasized,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp).semantics { heading() },
    )
}
