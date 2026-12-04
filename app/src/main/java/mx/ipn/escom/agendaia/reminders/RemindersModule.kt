package mx.ipn.escom.agendaia.reminders

import android.content.Context
import mx.ipn.escom.agendaia.tools.Tool

fun reminderTools(context: Context): List<Tool> {
    val app = context.applicationContext
    val scheduler = WorkManagerReminderScheduler(app)
    val text: (Int, Array<out Any>) -> String = { res, args -> app.getString(res, *args) }
    return listOf(
        CrearRecordatorioTool(scheduler),
        ListarRecordatoriosTool(scheduler, text),
        CancelarRecordatorioTool(scheduler, text),
    )
}
