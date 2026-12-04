package mx.ipn.escom.agendaia.reminders

import kotlinx.serialization.json.JsonObject
import mx.ipn.escom.agendaia.core.permissions.AppPermissions
import mx.ipn.escom.agendaia.core.ui.Formats
import mx.ipn.escom.agendaia.tools.Args
import mx.ipn.escom.agendaia.tools.Feature
import mx.ipn.escom.agendaia.tools.Tool
import mx.ipn.escom.agendaia.tools.ToolResult
import mx.ipn.escom.agendaia.tools.ToolSchema
import java.time.LocalDateTime

/** Herramienta `crear_recordatorio`: notificación programada con WorkManager. */
class CrearRecordatorioTool(
    private val scheduler: ReminderScheduler,
    private val now: () -> LocalDateTime = { LocalDateTime.now() },
) : Tool {
    override val name = "crear_recordatorio"
    override val description =
        "Programa un recordatorio que llegará como notificación en la fecha y hora indicadas " +
            "(hasta un año). Úsalo para avisos lejanos o sin hora de alarma."
    override val parameters: JsonObject = ToolSchema.obj {
        string("titulo", "Qué hay que recordar", required = true)
        dateTime("fecha_hora", "Momento en que debe llegar el aviso", required = true)
        string("detalle", "Texto adicional de la notificación")
    }
    override val requiresConfirmation = true
    override val feature = Feature.NOTIFICATIONS
    override val androidPermissions: List<String> get() = AppPermissions.notifications

    override fun summarize(args: JsonObject): String {
        val titulo = Args.string(args, "titulo") ?: "recordatorio"
        val whenText = Args.dateTime(args, "fecha_hora")?.let { Formats.dateTime(it) } ?: "fecha por definir"
        return "Crear recordatorio «$titulo» · $whenText"
    }

    override suspend fun execute(args: JsonObject): ToolResult = try {
        val titulo = Args.string(args, "titulo")
            ?: return ToolResult.error("Falta el «titulo» del recordatorio.")
        val at = Args.dateTime(args, "fecha_hora")
            ?: return ToolResult.error("Falta «fecha_hora» o no es válida (usa AAAA-MM-DDTHH:MM).")
        if (!at.isAfter(now())) {
            ToolResult.error("Esa fecha y hora ya pasó. Elige un momento futuro.")
        } else {
            val detalle = Args.string(args, "detalle") ?: titulo
            val r = scheduler.schedule(titulo, detalle, at)
            r.fold(
                onSuccess = { id -> ToolResult.ok("Recordatorio «$titulo» programado para ${Formats.dateTime(at)} (id $id).") },
                onFailure = { ToolResult.error(it.message ?: "No se pudo programar el recordatorio.") },
            )
        }
    } catch (e: Exception) {
        ToolResult.error("No se pudo programar el recordatorio: ${e.message ?: "error desconocido"}")
    }
}
