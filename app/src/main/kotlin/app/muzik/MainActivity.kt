package app.muzik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.kit.theme.KitTheme
import app.muzik.ui.MuzikRoot
import app.muzik.ui.MuzikViewModel

class MainActivity : ComponentActivity() {
    private val model: MuzikViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        model.updates.check()
        setContent {
            KitTheme(MuzikBrand) {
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
