package mx.ipn.escom.agendaia.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.alarms.NuevaAlarmaSheet
import mx.ipn.escom.agendaia.calendar.NuevoEventoSheet
import mx.ipn.escom.agendaia.notes.NuevaNotaSheet
import mx.ipn.escom.agendaia.reminders.NuevoRecordatorioSheet
import mx.ipn.escom.agendaia.reminders.RecordatoriosPendientesSheet
import java.time.LocalTime

private enum class QuickAction { EVENTO, ALARMA, NOTA, RECORDATORIO, PENDIENTES }

/** Pantalla de inicio: saludo, acceso al agente y capturas manuales (diapositiva 11). */
@Composable
fun HomeScreen(userName: String, onOpenAgent: () -> Unit, onOpenHistory: () -> Unit) {
    var sheet by remember { mutableStateOf<QuickAction?>(null) }
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> stringResource(R.string.saludo_manana)
        in 12..18 -> stringResource(R.string.saludo_tarde)
        else -> stringResource(R.string.saludo_noche)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            if (userName.isBlank()) "¡$greeting!" else "¡$greeting, $userName!",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(stringResource(R.string.inicio_subtitulo), color = MaterialTheme.colorScheme.onSurfaceVariant)

        // Tarjeta principal del agente.
        Box(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED))),
                    RoundedCornerShape(20.dp),
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.inicio_tarjeta_etiqueta), color = Color.White.copy(alpha = 0.8f))
                Text(
                    stringResource(R.string.inicio_tarjeta_titulo),
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(stringResource(R.string.inicio_tarjeta_ejemplo), color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onOpenAgent,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF4F46E5)),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.inicio_hablar_agente))
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.inicio_accesos),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onOpenHistory) {
                Icon(Icons.Default.History, contentDescription = null)
                Spacer(Modifier.size(4.dp))
                Text(stringResource(R.string.nav_historial))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile(stringResource(R.string.rapido_evento), Icons.Default.Event, Modifier.weight(1f)) { sheet = QuickAction.EVENTO }
            QuickTile(stringResource(R.string.rapido_alarma), Icons.Default.Alarm, Modifier.weight(1f)) { sheet = QuickAction.ALARMA }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile(stringResource(R.string.rapido_nota), Icons.Default.StickyNote2, Modifier.weight(1f)) { sheet = QuickAction.NOTA }
            QuickTile(stringResource(R.string.rapido_recordatorio), Icons.Default.NotificationsActive, Modifier.weight(1f)) { sheet = QuickAction.RECORDATORIO }
        }
        QuickTile(stringResource(R.string.recordatorios_pendientes_titulo), Icons.Default.Notifications, Modifier.fillMaxWidth()) {
            sheet = QuickAction.PENDIENTES
        }
    }

    val close = { sheet = null }
    when (sheet) {
        QuickAction.EVENTO -> NuevoEventoSheet(onDismiss = close)
        QuickAction.ALARMA -> NuevaAlarmaSheet(onDismiss = close)
        QuickAction.NOTA -> NuevaNotaSheet(onDismiss = close)
        QuickAction.RECORDATORIO -> NuevoRecordatorioSheet(onDismiss = close)
        QuickAction.PENDIENTES -> RecordatoriosPendientesSheet(onDismiss = close)
        null -> Unit
    }
}

@Composable
private fun QuickTile(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable(role = Role.Button, onClickLabel = label, onClick = onClick)) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
