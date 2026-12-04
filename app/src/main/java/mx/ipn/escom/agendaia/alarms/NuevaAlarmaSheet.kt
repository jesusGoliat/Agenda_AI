package mx.ipn.escom.agendaia.alarms

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import mx.ipn.escom.agendaia.core.ui.FormSheet

// STUB del PR base: se reemplaza en el PR del módulo «alarms».
@Composable
fun NuevaAlarmaSheet(onDismiss: () -> Unit) {
    FormSheet(title = "Nueva alarma", icon = Icons.Default.Alarm, onDismiss = onDismiss, onSave = {}, saveEnabled = false) {
        Text("Disponible cuando se integre el módulo «alarms».")
    }
}
