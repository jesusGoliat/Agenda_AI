package mx.ipn.escom.agendaia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.ipn.escom.agendaia.core.ui.navigation.AppNavigation
import mx.ipn.escom.agendaia.core.ui.theme.AgendaTheme
import mx.ipn.escom.agendaia.settings.AppSettings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsFlow = appContainer.settings.settings
        setContent {
            val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            AgendaTheme(darkTheme = settings.darkMode) {
                AppNavigation(settings = settings)
            }
        }
    }
}
