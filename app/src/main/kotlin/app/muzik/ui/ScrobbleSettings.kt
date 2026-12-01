package app.muzik.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.muzik.data.validListenBrainzToken

@Composable
internal fun ScrobbleSettings(model: MuzikViewModel, modifier: Modifier) {
    val status by model.scrobbleStatus.collectAsState()
    val change by model.scrobbleChange.collectAsState()
    var token by remember { mutableStateOf("") }
    val busy = change == Loadable.Loading
    LaunchedEffect(change) {
        if (change is Loadable.Ready) token = ""
    }
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp).padding(bottom = LocalMiniPlayerInset.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("ListenBrainz", style = MaterialTheme.typography.titleLarge)
        Text("Muzik sends the song, artist, album when available, and listen time when you turn this on. Listens wait on your phone while you are offline.")
        Text(if (status.enabled) "On" else "Off", style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value = token,
            onValueChange = { token = it.take(200) },
            label = { Text("ListenBrainz user token") },
            supportingText = { Text("Find your token in ListenBrainz settings.") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        )
        if (status.enabled) Text("Changing the token clears listens queued under the old token.")
        Button(
            onClick = { model.configureScrobbling(token.trim()) },
            enabled = !busy && validListenBrainzToken(token.trim()),
        ) { Text(if (status.enabled) "Save token" else "Turn on") }
        if (status.enabled) {
            OutlinedButton(onClick = { model.configureScrobbling(null) }, enabled = !busy) {
                Text("Turn off and clear queued listens")
            }
        }
        val error = (change as? Loadable.Failed)?.message ?: status.error
        if (error != null) {
            Text(error, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
        }
    }
}
