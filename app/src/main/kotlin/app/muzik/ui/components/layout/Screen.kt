@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.components.layout

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.muzik.R

internal val GRID = GridCells.Adaptive(360.dp)
internal val PAGE = GridCells.Fixed(1)

@Composable
internal fun listPadding() = PaddingValues(bottom = 16.dp + LocalMiniPlayerInset.current)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Screen(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable () -> Unit = {},
    leading: @Composable () -> Unit = {},
    large: Boolean = false,
    contentScroll: TopAppBarScrollBehavior? = null,
    content: @Composable (Modifier) -> Unit,
) {
    val scroll = contentScroll ?: TopAppBarDefaults.enterAlwaysScrollBehavior()
    val navigation: @Composable () -> Unit = {
        if (onBack != null) WithTooltip("Back", below = true) { IconButton(onBack) { Icon(painterResource(R.drawable.ic_arrow_back), "Back") } }
    }
    Scaffold(
        modifier = if (contentScroll == null) Modifier.nestedScroll(scroll.nestedScrollConnection) else Modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        leading()
                        Text(
                            title,
                            style = if (large) MaterialTheme.typography.displaySmallEmphasized else LocalTextStyle.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                expandedHeight = if (large) 88.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                navigationIcon = navigation,
                actions = { actions() },
                scrollBehavior = scroll,
            )
        },
    ) { padding -> content(Modifier.fillMaxSize().padding(padding)) }
}

internal fun LazyGridScope.full(key: String, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

internal fun LazyGridScope.sectionTitle(text: String, key: String = "title-$text") = full(key) {
    Text(
        text,
        style = MaterialTheme.typography.headlineMediumEmphasized,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
    )
}

internal fun count(size: Int, noun: String) = if (size == 1) "1 $noun" else "$size ${noun}s"
