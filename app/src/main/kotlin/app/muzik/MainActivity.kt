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
        model.checkForUpdate()
        setContent {
            MuzikTheme {
                MuzikRoot(model)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        model.connect()
    }

    override fun onStop() {
        model.disconnect()
        super.onStop()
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
    listOf(400, 600, 700, 800).map { weight ->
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
    fun TextStyle.text(weight: Int) = copy(fontFamily = text, fontWeight = FontWeight(weight))
    fun TextStyle.display(weight: Int) = copy(fontFamily = display, fontWeight = FontWeight(weight))
    Typography(
        displayLarge = base.displayLarge.display(600),
        displayMedium = base.displayMedium.display(600),
        displaySmall = base.displaySmall.display(600),
        headlineLarge = base.headlineLarge.display(600),
        headlineMedium = base.headlineMedium.display(600),
        headlineSmall = base.headlineSmall.display(600),
        titleLarge = base.titleLarge.text(600),
        titleMedium = base.titleMedium.text(600),
        titleSmall = base.titleSmall.text(600),
        bodyLarge = base.bodyLarge.text(400),
        bodyMedium = base.bodyMedium.text(400),
        bodySmall = base.bodySmall.text(400),
        labelLarge = base.labelLarge.text(600),
        labelMedium = base.labelMedium.text(600),
        labelSmall = base.labelSmall.text(600),
        displayLargeEmphasized = base.displayLargeEmphasized.display(800),
        displayMediumEmphasized = base.displayMediumEmphasized.display(800),
        displaySmallEmphasized = base.displaySmallEmphasized.display(800),
        headlineLargeEmphasized = base.headlineLargeEmphasized.display(800),
        headlineMediumEmphasized = base.headlineMediumEmphasized.display(800),
        headlineSmallEmphasized = base.headlineSmallEmphasized.display(800),
        titleLargeEmphasized = base.titleLargeEmphasized.text(800),
        titleMediumEmphasized = base.titleMediumEmphasized.text(700),
        titleSmallEmphasized = base.titleSmallEmphasized.text(700),
        bodyLargeEmphasized = base.bodyLargeEmphasized.text(700),
        bodyMediumEmphasized = base.bodyMediumEmphasized.text(700),
        bodySmallEmphasized = base.bodySmallEmphasized.text(700),
        labelLargeEmphasized = base.labelLargeEmphasized.text(700),
        labelMediumEmphasized = base.labelMediumEmphasized.text(700),
        labelSmallEmphasized = base.labelSmallEmphasized.text(700),
    )
}
