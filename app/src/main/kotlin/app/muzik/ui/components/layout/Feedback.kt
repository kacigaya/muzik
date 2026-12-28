package app.muzik.ui.components.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import app.kit.ui.StatusMessage
import app.muzik.R
import app.muzik.ui.components.artwork.artworkShape

@Composable
fun Message(text: String, action: String? = null, onAction: () -> Unit = {}) = StatusMessage(text, actionLabel = action, onAction = onAction)

internal val BONE_WIDTHS = listOf(0.62f, 0.48f, 0.7f, 0.54f, 0.66f, 0.44f)

@Composable
fun TrackSkeleton(count: Int, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    Skeleton(stringResource(R.string.loading), modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            repeat(count) { index ->
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).background(color, artworkShape(56.dp)))
                    Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Bone(Modifier.fillMaxWidth(BONE_WIDTHS[index % BONE_WIDTHS.size]).height(14.dp), color = color)
                        Bone(Modifier.fillMaxWidth(0.36f).height(10.dp), color = color)
                    }
                }
            }
        }
    }
}
