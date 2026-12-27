@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.navigation3.runtime.NavKey
import app.muzik.data.LicenseKind
import app.muzik.data.model.Artist
import app.muzik.data.model.MusicCollection
import app.muzik.data.model.Seed
import kotlinx.serialization.Serializable

@Serializable data object HomeKey : NavKey
@Serializable data object SearchKey : NavKey
@Serializable data object LibraryKey : NavKey
@Serializable data object LikedKey : NavKey
@Serializable data object DownloadsKey : NavKey
@Serializable data object ImportPlaylistKey : NavKey
@Serializable data class CollectionKey(val collection: MusicCollection) : NavKey
@Serializable data class PlaylistKey(val id: Long) : NavKey
@Serializable data class ArtistKey(val artist: Artist) : NavKey
@Serializable data class MixKey(val seed: Seed) : NavKey
@Serializable data object SuggestionsKey : NavKey
@Serializable data object SettingsKey : NavKey
@Serializable data object AboutKey : NavKey
@Serializable data object LicensesKey : NavKey
@Serializable data class LicenseTextKey(val title: String, val kind: LicenseKind) : NavKey
