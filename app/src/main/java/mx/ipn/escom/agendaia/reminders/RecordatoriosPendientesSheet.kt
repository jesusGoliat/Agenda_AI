package mx.ipn.escom.agendaia.reminders

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.ui.Formats

/** Hoja «Recordatorios pendientes»: lista los avisos por entregar y permite cancelar cada uno. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordatoriosPendientesSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheduler = remember { WorkManagerReminderScheduler(context.applicationContext) }
    var items by remember { mutableStateOf<List<PendingReminder>?>(null) }
    var failed by remember { mutableStateOf(false) }

    suspend fun load() {
        try {
            items = scheduler.pending()
            failed = false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
    }

    fun cancel(id: String) {
        scope.launch {
            val message = try {
                if (scheduler.cancel(id)) R.string.recordatorios_cancelado else R.string.recordatorios_tool_no_encontrado
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                R.string.recordatorios_error_cancelar
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            load()
        }
    }

    LaunchedEffect(Unit) { load() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.recordatorios_pendientes_titulo), style = MaterialTheme.typography.titleMedium)
            val list = items
            when {
                failed -> Text(stringResource(R.string.recordatorios_error_listar))
                list == null -> Text(stringResource(R.string.recordatorios_cargando))
                list.isEmpty() -> Text(stringResource(R.string.recordatorios_vacio))
                else -> list.forEach { reminder ->
                    val title = reminder.title ?: stringResource(R.string.recordatorio_notif_titulo_defecto)
                    val description = stringResource(R.string.recordatorios_cancelar_descripcion, title)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                reminder.at?.let { Formats.dateTime(it) } ?: stringResource(R.string.recordatorios_sin_hora),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { cancel(reminder.id) },
                            modifier = Modifier.semantics { contentDescription = description },
                        ) { Text(stringResource(R.string.accion_cancelar)) }
                    }
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.accion_cerrar))
            }
        }
    }
}
