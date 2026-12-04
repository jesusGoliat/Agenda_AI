package mx.ipn.escom.agendaia.calendar

import android.content.Context
import mx.ipn.escom.agendaia.tools.Tool

/** Herramientas del módulo de calendario para el registro del agente. */
fun calendarTools(context: Context): List<Tool> {
    val gateway = AndroidCalendarGateway(context.applicationContext)
    return listOf(
        ConsultarEventosTool(gateway),
        CrearEventoTool(gateway),
        EliminarEventoTool(gateway) { res, args -> context.getString(res, *args) },
    )
}
