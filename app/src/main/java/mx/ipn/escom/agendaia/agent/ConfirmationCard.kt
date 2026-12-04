package mx.ipn.escom.agendaia.agent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mx.ipn.escom.agendaia.R

/**
 * «Primero el plan» y «Una confirmación para todo» (diapositiva 7): se listan las acciones
 * que el agente identificó y el usuario aplica todas o ninguna.
 */
@Composable
fun ConfirmationCard(actions: List<PlannedAction>, onConfirm: () -> Unit, onCancel: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Checklist, contentDescription = null)
                Text(
                    stringResource(R.string.agente_plan_titulo, actions.size),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() },
                )
            }
            actions.forEachIndexed { i, a ->
                Text("${i + 1}. ${a.summary}", style = MaterialTheme.typography.bodyMedium)
            }
            Text(stringResource(R.string.agente_plan_nota), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.accion_cancelar)) }
                Button(onClick = onConfirm, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.agente_confirmar_todo)) }
            }
        }
    }
}
