@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.kit.ui.Skeleton
import app.muzik.R
import app.muzik.data.discovery.MIX_TARGET
import app.muzik.ui.components.layout.CarouselSkeleton
import app.muzik.ui.components.layout.SongSkeleton
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.sectionTitle

internal fun LazyGridScope.homeSkeleton() {
    sectionTitle("Your mixes")
    full("mixes-loading") { CarouselSkeleton(MIX_TARGET, 220.dp, 16.dp, MaterialTheme.typography.titleLargeEmphasized, STACK_PEEK) }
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
}

private val PICK_BONES = listOf(0.72f, 0.56f, 0.64f)
private val PICK_CHIP_BONES = listOf(0.62f, 0.5f, 0.34f)
