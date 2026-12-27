@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.kit.ui.Bone
import app.kit.ui.Skeleton
import app.muzik.R
import app.muzik.data.discovery.MIX_TARGET
import app.muzik.ui.components.layout.BoneLine
import app.muzik.ui.components.layout.RecentSkeleton
import app.muzik.ui.components.layout.SongSkeleton
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.sectionTitle

internal fun LazyGridScope.homeSkeleton() {
    sectionTitle("Your mixes", "title-mixes-loading")
    full("mixes-loading") { MixSkeleton() }
    full("title-suggestions-loading") {
        SuggestedTitle { compact ->
            val width = if (compact) 40.dp else 112.dp
            Skeleton(stringResource(R.string.loading), Modifier.size(width = width + if (compact) 8.dp else 0.dp, height = 48.dp)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = width, height = 40.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape))
                }
            }
        }
    }
    full("suggestions-loading") { SongSkeleton(PICK_BONES, chips = PICK_CHIP_BONES) }
    sectionTitle("Recently played", "title-recent-loading")
    full("recent-loading") { RecentSkeleton() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MixSkeleton() {
    val label = MaterialTheme.colorScheme.surfaceContainerLow
    Skeleton(stringResource(R.string.loading)) {
        HorizontalMultiBrowseCarousel(
            state = rememberCarouselState { MIX_TARGET },
            preferredItemWidth = 220.dp,
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            userScrollEnabled = false,
            modifier = Modifier.fillMaxWidth().height(220.dp + STACK_PEEK),
        ) {
            Box(Modifier.padding(top = STACK_PEEK).fillMaxSize().maskClip(MaterialTheme.shapes.extraLarge).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    BoneLine(MaterialTheme.typography.titleLargeEmphasized) { Bone(Modifier.fillMaxWidth(0.7f).height(18.dp), color = label) }
                    BoneLine(MaterialTheme.typography.bodySmall) { Bone(Modifier.fillMaxWidth(0.45f).height(10.dp), color = label) }
                }
            }
        }
    }
}

private val PICK_BONES = listOf(0.72f, 0.56f, 0.64f)
private val PICK_CHIP_BONES = listOf(0.62f, 0.5f, 0.34f)
