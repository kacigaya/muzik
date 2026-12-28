@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.muzik.R
import app.muzik.data.model.PlaySource
import app.muzik.data.model.Seed
import app.muzik.data.model.Track
import app.muzik.ui.Loadable
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.components.artwork.Artwork
import app.muzik.ui.components.layout.Message
import app.muzik.ui.components.layout.PAGE
import app.muzik.ui.components.layout.Screen
import app.muzik.ui.components.layout.SongSkeleton
import app.muzik.ui.components.layout.TOP_SONG_BONES
import app.muzik.ui.components.layout.count
import app.muzik.ui.components.layout.full
import app.muzik.ui.components.layout.listPadding
import app.muzik.ui.components.layout.sectionTitle
import app.muzik.ui.components.tracks.PlayButtons
import app.muzik.ui.components.tracks.PlayExtra
import app.muzik.ui.components.tracks.TrackActions

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MixScreen(model: MuzikViewModel, seed: Seed, actions: TrackActions, onBack: (() -> Unit)?, onSave: (List<Track>) -> Unit) {
    LaunchedEffect(seed.track.id) { model.openMix(seed) }
    val state by model.mix.collectAsStateWithLifecycle()
    val liked by model.likedIds.collectAsStateWithLifecycle()
    val downloads by model.downloads.collectAsStateWithLifecycle()
    val player by model.player.collectAsStateWithLifecycle()
    val mix = (state as? Loadable.Ready)?.value?.takeIf { it.seed.track.id == seed.track.id }
    val tracks = mix?.picks?.map { it.track }.orEmpty()
    Screen("", onBack) { modifier ->
        LazyVerticalGrid(PAGE, modifier, contentPadding = listPadding()) {
            full("header") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Artwork(seed.track.thumbnail, 200.dp, shape = MaterialShapes.Cookie9Sided.toShape())
                    Text(
                        "${seed.track.title} mix",
                        style = MaterialTheme.typography.headlineMediumEmphasized,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 20.dp).semantics { heading() },
                    )
                    Text(
                        "Built from ${seed.track.title} by ${seed.track.artist}\n${mix?.let { count(it.picks.size, "song") } ?: " "}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            val failed = state as? Loadable.Failed
            when {
                failed != null -> full("failed") { Message(failed.message, "Try again") { model.openMix(seed) } }
                mix == null -> {
                    full("actions-loading") {
                        PlayButtons({}, {}, loading = true) { PlayExtra(R.drawable.ic_playlist_add, "Save as playlist", enabled = false) {} }
                    }
                    sectionTitle("Up next in this mix")
                    full("songs-loading") { SongSkeleton(TOP_SONG_BONES) }
                }
                else -> {
                    full("actions") {
                        PlayButtons(onPlay = { model.play(tracks, source = PlaySource.MIX) }, onShuffle = { model.play(tracks.shuffled(), source = PlaySource.MIX) }, enabled = tracks.isNotEmpty()) {
                            PlayExtra(R.drawable.ic_playlist_add, "Save as playlist", enabled = tracks.isNotEmpty()) { onSave(tracks) }
                        }
                    }
                    sectionTitle("Up next in this mix")
                    if (mix.picks.isEmpty()) full("empty") { Message("You hid every song in this mix.") }
                    else picks(model, mix.picks, seed.track, liked, downloads, player.current?.id, !player.playing, actions, "mix", PlaySource.MIX)
                }
            }
        }
    }
}
