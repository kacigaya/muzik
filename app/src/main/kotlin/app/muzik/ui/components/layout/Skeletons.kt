@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import app.muzik.R
import app.muzik.ui.components.artwork.artworkShape

@Composable
internal fun BoneLine(style: TextStyle, bone: @Composable () -> Unit = {}) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        Text(" ", style = style, modifier = Modifier.alpha(0f))
        bone()
    }
}

@Composable
internal fun SongSkeleton(widths: List<Float>, numbered: Boolean = false, chips: List<Float>? = null) {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    val chip = MaterialTheme.colorScheme.secondaryContainer
    Skeleton(stringResource(R.string.loading)) {
        Column {
            widths.forEachIndexed { index, width ->
                ListItem(
                    headlineContent = { BoneLine(MaterialTheme.typography.titleMedium) { Bone(Modifier.fillMaxWidth(width).height(16.dp), color = bone) } },
                    supportingContent = {
                        if (chips == null) {
                            BoneLine(LocalTextStyle.current) { Bone(Modifier.fillMaxWidth(0.5f).height(12.dp), color = bone) }
                        } else {
                            Column {
                                BoneLine(LocalTextStyle.current) { Bone(Modifier.fillMaxWidth(0.4f).height(12.dp), color = bone) }
                                Box(Modifier.padding(top = 6.dp).fillMaxWidth(chips[index]).background(chip, CircleShape)) {
                                    Text(" ", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(vertical = 3.dp).alpha(0f))
                                }
                            }
                        }
                    },
                    leadingContent = {
                        if (numbered) {
                            Box(Modifier.widthIn(min = trackNumberWidth()), contentAlignment = Alignment.Center) {
                                Bone(Modifier.size(12.dp, 16.dp), color = bone)
                            }
                        } else {
                            Box(Modifier.size(56.dp).background(bone, artworkShape(56.dp)))
                        }
                    },
                    trailingContent = { Box(Modifier.size(48.dp)) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                )
            }
        }
    }
}

@Composable
internal fun RecentSkeleton() {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest
    Skeleton(stringResource(R.string.loading), Modifier.padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(3) {
                Column(Modifier.width(144.dp).padding(bottom = 8.dp)) {
                    Box(Modifier.size(144.dp).background(bone, artworkShape(144.dp)))
                    Column(Modifier.padding(top = 8.dp)) {
                        BoneLine(MaterialTheme.typography.titleSmall) { Bone(Modifier.fillMaxWidth(0.8f).height(14.dp), color = bone) }
                        BoneLine(MaterialTheme.typography.titleSmall)
                        BoneLine(MaterialTheme.typography.bodySmall) { Bone(Modifier.fillMaxWidth(0.55f).height(10.dp), color = bone) }
                    }
                }
            }
        }
    }
}

internal val TOP_SONG_BONES = listOf(0.62f, 0.48f, 0.7f, 0.54f, 0.66f)
