@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.muzik.R
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.layout.WithTooltip
import app.muzik.ui.components.layout.listPadding

private val MOODS = listOf(
    Triple("Chill", "chill playlist", MaterialShapes.Cookie9Sided),
    Triple("Focus", "focus music", MaterialShapes.Clover4Leaf),
    Triple("Workout", "workout playlist", MaterialShapes.Burst),
    Triple("Party", "party hits", MaterialShapes.Sunny),
    Triple("Sleep", "sleep music", MaterialShapes.Pill),
    Triple("Throwback", "throwback hits", MaterialShapes.Flower),
)

@Composable
internal fun SearchBrowse(model: MuzikViewModel, recent: List<String>, onSearch: (String) -> Unit) {
    val artists by model.playedArtists.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding()) {
        if (recent.isNotEmpty()) {
            item(key = 0) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent searches", style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.weight(1f).semantics { heading() })
                    val haptics = LocalHapticFeedback.current
                    TextButton({
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        model.search.clearRecent()
                    }) { Text("Clear all") }
                }
            }
            items(recent, key = { "term-$it" }) { item ->
                SearchTermRow(item, "", past = true, onClick = { onSearch(item) }, onRemove = { model.search.removeRecent(item) }, onEdit = null)
            }
        }
        if (artists.isNotEmpty()) {
            item(key = 1) { SearchSectionTitle("Artists you play") }
            item(key = 2) {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    itemsIndexed(artists, key = { _, artist -> artist.name }) { index, artist ->
                        Column(
                            Modifier.width(88.dp).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClickLabel = "Search") { onSearch(artist.name) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Artwork(artist.thumbnail, 88.dp, shape = (if (index == 0) MaterialShapes.Cookie9Sided else MaterialShapes.Circle).toShape())
                            Text(
                                artist.name,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                            )
                        }
                    }
                }
            }
        }
        item(key = 3) { SearchSectionTitle("Moods and genres") }
        item(key = 4) { MoodTiles(onSearch) }
    }
}

@Composable
private fun MoodTiles(onSearch: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palettes = listOf(
        scheme.primaryContainer to scheme.onPrimaryContainer,
        scheme.tertiaryContainer to scheme.onTertiaryContainer,
        scheme.secondaryContainer to scheme.onSecondaryContainer,
    )
    BoxWithConstraints(Modifier.padding(horizontal = 16.dp)) {
        val columns = (maxWidth / 180.dp).toInt().coerceAtLeast(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MOODS.chunked(columns).forEachIndexed { row, chunk ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    chunk.forEachIndexed { column, (label, query, shape) ->
                        val (container, content) = palettes[(row * columns + column) % palettes.size]
                        Surface(
                            onClick = { onSearch(query) },
                            color = container,
                            contentColor = content,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 88.dp),
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                Box(
                                    Modifier.align(Alignment.TopEnd).offset(x = 18.dp, y = (-14).dp).size(76.dp).rotate(-12f)
                                        .background(content.copy(alpha = 0.14f), shape.toShape()),
                                )
                                Text(label, style = MaterialTheme.typography.titleMediumEmphasized, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
                            }
                        }
                    }
                    repeat(columns - chunk.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLargeEmphasized,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp).semantics { heading() },
    )
}

private fun completion(typed: String, term: String) = buildAnnotatedString {
    if (typed.isNotEmpty() && term.length > typed.length && term.startsWith(typed, ignoreCase = true)) {
        append(term.take(typed.length))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(term.drop(typed.length)) }
    } else {
        append(term)
    }
}

@Composable
internal fun SearchTermRow(
    term: String,
    typed: String,
    past: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    compact: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    val leading: @Composable () -> Unit = {
        Icon(painterResource(if (past) R.drawable.ic_history else R.drawable.ic_search), null)
    }
    val trailing: (@Composable () -> Unit)? = when {
        onRemove != null -> {
            { WithTooltip("Remove from recent searches") { IconButton({
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onRemove()
                }) { Icon(painterResource(R.drawable.ic_close), "Remove $term from recent searches") } } }
        }
        onEdit != null -> {
            { WithTooltip("Edit search") { IconButton(onEdit) { Icon(painterResource(R.drawable.ic_arrow_back), "Edit $term", Modifier.rotate(45f)) } } }
        }
        else -> null
    }
    val label: @Composable () -> Unit = {
        Text(completion(typed, term), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    if (compact) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = "Search", onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.padding(horizontal = 8.dp)) { leading() }
            Box(Modifier.weight(1f).padding(horizontal = 8.dp)) { label() }
            trailing?.invoke()
        }
    } else {
        ListItem(
            onClick = onClick,
            leadingContent = leading,
            trailingContent = trailing,
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            content = label,
        )
    }
}
