package mx.ipn.escom.agendaia.reminders

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.permissions.AppPermissions
import mx.ipn.escom.agendaia.core.ui.Formats
import mx.ipn.escom.agendaia.tools.Args
import mx.ipn.escom.agendaia.tools.Feature
import mx.ipn.escom.agendaia.tools.Tool
import mx.ipn.escom.agendaia.tools.ToolResult
import mx.ipn.escom.agendaia.tools.ToolSchema

/** `listar_recordatorios`: solo lectura; entrega los ids que usa `cancelar_recordatorio`. */
class ListarRecordatoriosTool(
    private val scheduler: ReminderScheduler,
    private val text: (Int, Array<out Any>) -> String,
) : Tool {
    override val name = "listar_recordatorios"
    override val description =
        "Lista los recordatorios pendientes con su id_recordatorio, título y fecha."
    override val parameters: JsonObject = ToolSchema.obj { }
    override val requiresConfirmation = false
    override val feature = Feature.NOTIFICATIONS
    override val androidPermissions: List<String> get() = AppPermissions.notifications

    override fun summarize(args: JsonObject): String = message(R.string.recordatorios_tool_resumen_listar)

    override suspend fun execute(args: JsonObject): ToolResult = try {
        val pending = scheduler.pending()
        if (pending.isEmpty()) {
            ToolResult.ok(message(R.string.recordatorios_vacio), JsonArray(emptyList()))
        } else {
            val lines = pending.joinToString("\n") {
                "• ${title(it)}: ${whenText(it)}"
            }
            val data = JsonArray(pending.map {
                buildJsonObject {
                    put("id_recordatorio", it.id)
                    put("titulo", title(it))
                    put("fecha_hora", it.at?.toString().orEmpty())
                }
            })
            ToolResult.ok(message(R.string.recordatorios_tool_lista, pending.size, lines), data)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ToolResult.error(message(R.string.recordatorios_error_listar))
    }

    private fun title(r: PendingReminder) = r.title ?: message(R.string.recordatorio_notif_titulo_defecto)
    private fun whenText(r: PendingReminder) =
        r.at?.let { Formats.dateTime(it) } ?: message(R.string.recordatorios_sin_hora)

    private fun message(id: Int, vararg args: Any): String = text(id, args)
}

/** `cancelar_recordatorio`: cancela un aviso pendiente después de la confirmación. */
class CancelarRecordatorioTool(
    private val scheduler: ReminderScheduler,
    private val text: (Int, Array<out Any>) -> String,
) : Tool {
    override val name = "cancelar_recordatorio"
    override val description =
        "Cancela un recordatorio pendiente. Usa primero listar_recordatorios y toma id_recordatorio. " +
            "Si hay varias coincidencias, pide aclaración antes de elegir."
    override val parameters: JsonObject = ToolSchema.obj {
        string("id_recordatorio", "Identificador devuelto por listar_recordatorios", required = true)
    }
    override val requiresConfirmation = true
    override val feature = Feature.NOTIFICATIONS
    override val androidPermissions: List<String> get() = AppPermissions.notifications

    override fun summarize(args: JsonObject): String = message(R.string.recordatorios_tool_resumen_cancelar_simple)

    override suspend fun prepareSummary(args: JsonObject): String {
        val id = requireNotNull(Args.string(args, "id_recordatorio")) { message(R.string.recordatorios_tool_falta_id) }
        val found = requireNotNull(scheduler.pending().firstOrNull { it.id == id }) {
            message(R.string.recordatorios_tool_no_encontrado)
        }
        return message(
            R.string.recordatorios_tool_resumen_cancelar,
            found.title ?: message(R.string.recordatorio_notif_titulo_defecto),
            found.at?.let { Formats.dateTime(it) } ?: message(R.string.recordatorios_sin_hora),
        )
    }

    override suspend fun execute(args: JsonObject): ToolResult {
        val id = Args.string(args, "id_recordatorio")
            ?: return ToolResult.error(message(R.string.recordatorios_tool_falta_id))
        return try {
            if (scheduler.cancel(id)) ToolResult.ok(message(R.string.recordatorios_cancelado))
            else ToolResult.error(message(R.string.recordatorios_tool_no_encontrado))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ToolResult.error(message(R.string.recordatorios_error_cancelar))
        }
    }

    private fun message(id: Int, vararg args: Any): String = text(id, args)
}
