package app.muzik.ui.components.tracks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.muzik.R
import app.muzik.data.model.Pick
import app.muzik.data.model.Track
import app.muzik.ui.components.artwork.Artwork

fun Pick.reason(inMix: Track? = null): String? = when {
    inMix == null && newArtist -> "New artist"
    mixes.size >= 2 -> "On ${mixes.size} of your mixes"
    inMix == null -> mixes.firstOrNull()?.let { "${it.title} mix" }
    else -> null
}

@Composable
internal fun ReasonChip(pick: Pick, reason: String, newArtist: Boolean) {
    val container = if (newArtist) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val covers = if (newArtist) emptyList() else pick.mixes.take(3)
    Row(
        Modifier.padding(top = 6.dp).background(container, CircleShape)
            .padding(start = if (covers.isEmpty()) 10.dp else 3.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (covers.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                covers.forEach { Artwork(it.thumbnail, 18.dp, Modifier.border(2.dp, container, CircleShape), shape = CircleShape) }
            }
        }
        Text(
            reason,
            style = MaterialTheme.typography.labelMedium,
            color = if (newArtist) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun WhyCard(pick: Pick, artistPlays: suspend (String) -> Int) {
    val plays by produceState(0, pick.track.artist) { value = artistPlays(pick.track.artist) }
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Why you see this", style = MaterialTheme.typography.titleSmallEmphasized, modifier = Modifier.semantics { heading() })
            val mixes = pick.mixes.map { it.title }
            if (mixes.size >= 2) WhyLine(R.drawable.ic_queue_music, "On ${mixes.size} of your mixes: ${mixes.joinToString()}")
            else if (mixes.isNotEmpty()) WhyLine(R.drawable.ic_queue_music, "From your ${mixes.single()} mix")
            if (plays > 0) WhyLine(R.drawable.ic_history, "You played ${pick.track.artist} ${if (plays == 1) "once" else "$plays times"} this month")
            if (pick.newArtist) WhyLine(R.drawable.ic_music_note, "You haven't played ${pick.track.artist} yet")
        }
    }
}

@Composable
private fun WhyLine(icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(painterResource(icon), null, Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
