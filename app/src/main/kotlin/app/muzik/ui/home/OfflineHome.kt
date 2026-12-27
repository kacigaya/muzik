@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.muzik.R
import app.muzik.data.model.MusicCollection
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.listPadding
import app.muzik.ui.components.layout.sectionTitle
import app.muzik.ui.components.layout.segmentColors
import app.muzik.ui.theme.rowTitle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OfflineHome(model: MuzikViewModel, modifier: Modifier, openDownloads: () -> Unit, openCollection: (MusicCollection) -> Unit) {
    val downloaded by model.downloadedTracks.collectAsStateWithLifecycle()
    val saved by model.offlineCollections.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    LazyVerticalGrid(GridCells.Fixed(1), modifier, contentPadding = listPadding()) {
        full("offline-note") {
            Surface(
                color = scheme.tertiaryContainer,
                contentColor = scheme.onTertiaryContainer,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(R.drawable.ic_wifi_off), null)
                    Column {
                        Text("You're offline", style = MaterialTheme.typography.titleSmallEmphasized)
                        Text(
                            "Downloads and the saved copies of followed playlists still play. Mixes come back with the connection.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
        sectionTitle("Ready offline")
        val rows = 1 + saved.size
        full("offline-downloads") {
            SegmentedListItem(
                onClick = openDownloads,
                shapes = ListItemDefaults.segmentedShapes(0, rows),
                colors = segmentColors(),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = ListItemDefaults.SegmentedGap),
                leadingContent = {
                    Box(Modifier.size(56.dp).background(scheme.secondaryContainer, MaterialShapes.Cookie4Sided.toShape()), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_download_done), null, tint = scheme.onSecondaryContainer)
                    }
                },
                supportingContent = { Text(count(downloaded.size, "song")) },
            ) { Text("Downloads", style = MaterialTheme.typography.rowTitle) }
        }
        itemsIndexed(saved, key = { _, item -> "offline-${item.collection.id}" }) { index, item ->
            SegmentedListItem(
                onClick = { openCollection(item.collection) },
                shapes = ListItemDefaults.segmentedShapes(index + 1, rows),
                colors = segmentColors(),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = ListItemDefaults.SegmentedGap),
                leadingContent = { Artwork(item.collection.thumbnail, 56.dp) },
                supportingContent = { Text("${item.downloaded} of ${item.size} downloaded", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            ) { Text(item.collection.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.rowTitle) }
        }
    }
}
