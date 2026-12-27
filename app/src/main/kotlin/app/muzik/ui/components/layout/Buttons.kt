@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.muzik.ui.components.layout

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun SmallTonalButton(label: String, icon: Int, description: String, primary: Boolean = false, onClick: () -> Unit) {
    val height = ButtonDefaults.ExtraSmallContainerHeight
    val modifier = Modifier.heightIn(height).semantics { contentDescription = description }
    val padding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)
    val content: @Composable RowScope.() -> Unit = {
        Icon(painterResource(icon), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
        Text(label, Modifier.padding(start = 4.dp).clearAndSetSemantics {}, style = ButtonDefaults.textStyleFor(height))
    }
    if (primary) Button(onClick, modifier, contentPadding = padding, content = content) else FilledTonalButton(onClick, modifier, contentPadding = padding, content = content)
}
