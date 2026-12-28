package app.muzik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.SystemBarIcons
import app.kit.theme.setAppNightMode
import app.muzik.ui.MuzikViewModel
import app.muzik.ui.navigation.MuzikRoot
import app.muzik.ui.theme.MuzikTheme

class MainActivity : ComponentActivity() {
    private val model: MuzikViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        model.updates.check()
        setAppNightMode(this, model.themeMode.value)
        setContent {
            val themeMode by model.themeMode.collectAsStateWithLifecycle()
            val dynamicColor by model.dynamicColor.collectAsStateWithLifecycle()
            SystemBarIcons(themeMode)
            MuzikTheme(themeMode, dynamicColor) {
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
