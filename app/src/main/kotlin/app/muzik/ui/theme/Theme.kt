package app.muzik.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import app.kit.theme.KitTheme
import app.kit.theme.ThemeMode
import app.muzik.MuzikBrand

val Typography.rowTitle: TextStyle get() = titleMedium.copy(fontWeight = FontWeight.SemiBold)
val Typography.cardTitle: TextStyle get() = titleSmall.copy(fontWeight = FontWeight.SemiBold)

@Composable
fun MuzikTheme(themeMode: ThemeMode = ThemeMode.System, dynamicColor: Boolean = true, content: @Composable () -> Unit) {
    KitTheme(MuzikBrand, themeMode, dynamicColor) {
        val base = MaterialTheme.typography
        val typography = remember(base) {
            base.copy(
                headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
                titleLargeEmphasized = base.titleLargeEmphasized.copy(fontWeight = FontWeight.Bold),
                titleMediumEmphasized = base.titleMediumEmphasized.copy(fontWeight = FontWeight.Bold),
                titleSmallEmphasized = base.titleSmallEmphasized.copy(fontWeight = FontWeight.Bold),
            )
        }
        MaterialTheme(typography = typography, content = content)
    }
}
