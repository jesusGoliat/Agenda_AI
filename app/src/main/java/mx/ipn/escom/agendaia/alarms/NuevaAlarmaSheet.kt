package mx.ipn.escom.agendaia.alarms

import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.ui.Category
import mx.ipn.escom.agendaia.core.ui.CategoryField
import mx.ipn.escom.agendaia.core.ui.DateTimeRow
import mx.ipn.escom.agendaia.core.ui.FormSheet
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Captura manual de alarma: reutiliza [AlarmPlanner] para no duplicar reglas con la herramienta. */
@Composable
fun NuevaAlarmaSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val launcher = remember { AndroidAlarmLauncher(context.applicationContext) }
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var time by remember { mutableStateOf(LocalTime.now().plusHours(1).withSecond(0).withNano(0)) }
    var category by remember { mutableStateOf(Category.PERSONAL) }

    FormSheet(
        title = stringResource(R.string.alarma_titulo),
        icon = Icons.Default.Alarm,
        onDismiss = onDismiss,
        saveEnabled = true,
        onSave = {
            val label = name.trim().ifEmpty { category.label }
            when (val plan = AlarmPlanner.plan(LocalDateTime.of(date, time), LocalDateTime.now(), label)) {
                is AlarmPlan.Error -> Toast.makeText(context, plan.message, Toast.LENGTH_LONG).show()
                is AlarmPlan.Ok -> {
                    val r = launcher.setAlarm(plan.request)
                    if (r.isSuccess) {
                        val msg = plan.warning ?: context.getString(R.string.alarma_programada)
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        onDismiss()
                    } else {
                        Toast.makeText(context, r.exceptionOrNull()?.message.orEmpty(), Toast.LENGTH_LONG).show()
                    }
                }
            }
        },
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.alarma_nombre)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        DateTimeRow(date, time, { date = it }, { time = it })
        CategoryField(category, { category = it })
    }
}
