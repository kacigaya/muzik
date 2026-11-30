package app.muzik

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.activity.viewModels
import app.muzik.ui.MuzikRoot
import app.muzik.ui.MuzikViewModel

class MainActivity : ComponentActivity() {
    private val model: MuzikViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        model.connect()
        setContent {
            MuzikTheme {
                MuzikRoot(model)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MuzikTheme(dark: Boolean = isSystemInDarkTheme(), dynamic: Boolean = true, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = when {
        dynamic && Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialExpressiveTheme(colorScheme = colors, motionScheme = MotionScheme.expressive(), typography = AlloTypography, content = content)
}

private fun allo(opticalSize: Float) = FontFamily(
    listOf(400, 500, 600, 700).map { weight ->
        Font(
            R.font.allo,
            FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.Setting("opsz", opticalSize)),
        )
    },
)

private val AlloTypography: Typography = run {
    val text = allo(14f)
    val display = allo(32f)
    val base = Typography()
    fun TextStyle.text() = copy(fontFamily = text)
    fun TextStyle.display() = copy(fontFamily = display)
    Typography(
        displayLarge = base.displayLarge.display(),
        displayMedium = base.displayMedium.display(),
        displaySmall = base.displaySmall.display(),
        headlineLarge = base.headlineLarge.display(),
        headlineMedium = base.headlineMedium.display(),
        headlineSmall = base.headlineSmall.display(),
        titleLarge = base.titleLarge.text(),
        titleMedium = base.titleMedium.text(),
        titleSmall = base.titleSmall.text(),
        bodyLarge = base.bodyLarge.text(),
        bodyMedium = base.bodyMedium.text(),
        bodySmall = base.bodySmall.text(),
        labelLarge = base.labelLarge.text(),
        labelMedium = base.labelMedium.text(),
        labelSmall = base.labelSmall.text(),
        displayLargeEmphasized = base.displayLargeEmphasized.display(),
        displayMediumEmphasized = base.displayMediumEmphasized.display(),
        displaySmallEmphasized = base.displaySmallEmphasized.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        headlineLargeEmphasized = base.headlineLargeEmphasized.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        headlineMediumEmphasized = base.headlineMediumEmphasized.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        headlineSmallEmphasized = base.headlineSmallEmphasized.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        titleLargeEmphasized = base.titleLargeEmphasized.text(),
        titleMediumEmphasized = base.titleMediumEmphasized.text(),
        titleSmallEmphasized = base.titleSmallEmphasized.text(),
        bodyLargeEmphasized = base.bodyLargeEmphasized.text(),
        bodyMediumEmphasized = base.bodyMediumEmphasized.text(),
        bodySmallEmphasized = base.bodySmallEmphasized.text(),
        labelLargeEmphasized = base.labelLargeEmphasized.text(),
        labelMediumEmphasized = base.labelMediumEmphasized.text(),
        labelSmallEmphasized = base.labelSmallEmphasized.text(),
    )
}
