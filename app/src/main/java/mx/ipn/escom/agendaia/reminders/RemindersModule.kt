package mx.ipn.escom.agendaia.reminders

import android.content.Context
import mx.ipn.escom.agendaia.tools.Tool

fun reminderTools(context: Context): List<Tool> =
    listOf(CrearRecordatorioTool(WorkManagerReminderScheduler(context.applicationContext)))
