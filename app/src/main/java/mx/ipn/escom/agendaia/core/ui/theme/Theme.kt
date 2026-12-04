package mx.ipn.escom.agendaia.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta tomada de las capturas del PDF (diapositivas 10 y 11): índigo sobre gris claro.
private val Indigo = Color(0xFF4F46E5)
private val IndigoLight = Color(0xFF8B85FF)

private val LightColors = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E6FD),
    onPrimaryContainer = Color(0xFF1E1A78),
    secondary = Color(0xFF6366F1),
    background = Color(0xFFF5F6FA),
    surface = Color.White,
    surfaceVariant = Color(0xFFEFF0F6),
    onSurfaceVariant = Color(0xFF5B5F73),
    error = Color(0xFFDC2626),
)

private val DarkColors = darkColorScheme(
    primary = IndigoLight,
    onPrimary = Color(0xFF14105C),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0DEFF),
    secondary = Color(0xFF818CF8),
    background = Color(0xFF0F1117),
    surface = Color(0xFF181B24),
    surfaceVariant = Color(0xFF232733),
    onSurfaceVariant = Color(0xFFA9AEC2),
    error = Color(0xFFF87171),
)

@Composable
fun AgendaTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
