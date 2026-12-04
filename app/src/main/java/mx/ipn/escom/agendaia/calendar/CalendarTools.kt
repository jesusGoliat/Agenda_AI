package mx.ipn.escom.agendaia.calendar

import android.Manifest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.ui.Category
import mx.ipn.escom.agendaia.core.ui.Formats
import mx.ipn.escom.agendaia.tools.Args
import mx.ipn.escom.agendaia.tools.Feature
import mx.ipn.escom.agendaia.tools.Tool
import mx.ipn.escom.agendaia.tools.ToolResult
import mx.ipn.escom.agendaia.tools.ToolSchema
import java.time.temporal.ChronoUnit

/** Lee eventos del calendario. No modifica nada, por eso no pide confirmación. */
class ConsultarEventosTool(private val gateway: CalendarGateway) : Tool {
    override val name = "consultar_eventos"
    override val description =
        "Consulta los eventos del calendario del usuario entre dos fechas (inclusive). " +
            "Úsala para saber qué tiene agendado o para revisar choques de horario antes de crear un evento."
    override val parameters: JsonObject = ToolSchema.obj {
        date("desde", "Primer día a consultar", required = true)
        date("hasta", "Último día a consultar (por defecto, el mismo día de 'desde'; máximo 31 días de rango)")
        string("titulo", "Filtra por texto contenido en el título del evento")
    }
    override val requiresConfirmation = false
    override val feature = Feature.CALENDAR
    override val androidPermissions = listOf(Manifest.permission.READ_CALENDAR)

    override fun summarize(args: JsonObject): String {
        val d = Args.date(args, "desde")
        return if (d == null) "Consultar eventos" else "Consultar eventos desde ${Formats.shortDate(d)}"
    }

    override suspend fun execute(args: JsonObject): ToolResult {
        val desde = Args.date(args, "desde")
            ?: return ToolResult.error("Falta 'desde' o no es una fecha válida (AAAA-MM-DD).")
        val hasta = if (args["hasta"] == null || Args.string(args, "hasta") == null) desde
        else Args.date(args, "hasta") ?: return ToolResult.error("'hasta' no es una fecha válida (AAAA-MM-DD).")
        if (hasta.isBefore(desde)) return ToolResult.error("'hasta' no puede ser anterior a 'desde'.")
        if (ChronoUnit.DAYS.between(desde, hasta) > 31) return ToolResult.error("El rango máximo es de 31 días.")
        return try {
            val title = Args.string(args, "titulo")
            val events = gateway.events(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay())
                .filter { title == null || it.title.contains(title, ignoreCase = true) }
            if (events.isEmpty()) {
                ToolResult.ok("No hay eventos entre ${Formats.shortDate(desde)} y ${Formats.shortDate(hasta)}.", JsonArray(emptyList()))
            } else {
                val text = events.joinToString("\n") { "• ${it.title.ifBlank { "(Sin título)" }}: ${Formats.dateTime(it.start)} a ${Formats.time(it.end.toLocalTime())}" }
                val data = buildJsonArray {
                    events.forEach {
                        add(buildJsonObject {
                            put("id_evento", it.id)
                            put("title", it.title)
                            put("inicio", it.start.toString())
                            put("fin", it.end.toString())
                        })
                    }
                }
                ToolResult.ok("Eventos encontrados (${events.size}):\n$text", data)
            }
        } catch (e: SecurityException) {
            ToolResult.error("No hay permiso para leer el calendario.")
        } catch (e: Exception) {
            ToolResult.error("No se pudo leer el calendario: ${e.message ?: "error desconocido"}")
        }
    }
}

/** Crea un evento. Modifica el teléfono, así que aparece en el plan a confirmar. */
class CrearEventoTool(private val gateway: CalendarGateway) : Tool {
    override val name = "crear_evento"
    override val description =
        "Crea un evento en el calendario del usuario con título, fecha y hora de inicio y duración."
    override val parameters: JsonObject = ToolSchema.obj {
        string("titulo", "Título del evento", required = true)
        dateTime("inicio", "Inicio del evento", required = true)
        integer("duracion_min", "Duración en minutos (5 a 1440, por defecto 60)")
        string("descripcion", "Descripción o notas del evento")
        enum("categoria", "Categoría del evento", Category.labels)
    }
    override val requiresConfirmation = true
    override val feature = Feature.CALENDAR
    override val androidPermissions = listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)

    override fun summarize(args: JsonObject): String {
        val titulo = Args.string(args, "titulo") ?: "(sin título)"
        val inicio = Args.dateTime(args, "inicio")
        val dur = Args.int(args, "duracion_min") ?: DEFAULT_MIN
        val cuando = inicio?.let { Formats.dateTime(it) } ?: "fecha por definir"
        return "Crear evento “$titulo” · $cuando ($dur min)"
    }

    override suspend fun execute(args: JsonObject): ToolResult {
        val titulo = Args.string(args, "titulo") ?: return ToolResult.error("Falta el título del evento.")
        val inicio = Args.dateTime(args, "inicio")
            ?: return ToolResult.error("Falta 'inicio' o no es una fecha y hora válida (AAAA-MM-DDTHH:MM).")
        val dur = if (Args.string(args, "duracion_min") == null) DEFAULT_MIN
        else Args.int(args, "duracion_min") ?: return ToolResult.error("'duracion_min' debe ser un número entero.")
        if (dur !in 5..1440) return ToolResult.error("La duración debe estar entre 5 y 1440 minutos.")
        val event = NewEvent(
            title = titulo,
            start = inicio,
            durationMinutes = dur,
            description = Args.string(args, "descripcion").orEmpty(),
            category = Category.fromLabel(Args.string(args, "categoria")),
        )
        return try {
            val id = gateway.insert(event)
            ToolResult.ok("Evento “$titulo” creado para ${Formats.dateTime(inicio)} ($dur min). id=$id")
        } catch (e: SecurityException) {
            ToolResult.error("No hay permiso para escribir en el calendario.")
        } catch (e: Exception) {
            ToolResult.error("No se pudo crear el evento: ${e.message ?: "error desconocido"}")
        }
    }

    private companion object { const val DEFAULT_MIN = 60 }
}

/** El plan usa el título del proveedor de calendario y el ID que se eliminará. */
class EliminarEventoTool(
    private val gateway: CalendarGateway,
    private val text: (Int, Array<out Any>) -> String,
) : Tool {
    override val name = "eliminar_evento"
    override val description =
        "Elimina un evento del calendario. Usa primero consultar_eventos con la fecha y el título " +
            "y toma id_evento del resultado. Si hay varias coincidencias, pide aclaración antes de elegir. " +
            "Eliminar un evento recurrente elimina toda su serie."
    override val parameters: JsonObject = ToolSchema.obj {
        integer("id_evento", "Identificador del evento devuelto por consultar_eventos", required = true)
    }
    override val requiresConfirmation = true
    override val feature = Feature.CALENDAR
    override val androidPermissions = listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)

    override fun summarize(args: JsonObject): String = eventId(args)?.let {
        message(R.string.cal_eliminar_resumen_id, it)
    } ?: message(R.string.cal_eliminar_titulo)

    override suspend fun prepareSummary(args: JsonObject): String {
        val id = eventId(args) ?: throw IllegalArgumentException(message(R.string.cal_eliminar_id_invalido))
        val title = try {
            gateway.eventTitle(id)
        } catch (e: SecurityException) {
            throw IllegalArgumentException(message(R.string.cal_eliminar_sin_permiso), e)
        }
        requireNotNull(title) { message(R.string.cal_eliminar_no_encontrado_id, id) }
        return message(R.string.cal_eliminar_resumen, title.ifBlank { message(R.string.cal_evento_sin_titulo) }, id)
    }

    override suspend fun execute(args: JsonObject): ToolResult {
        val id = eventId(args) ?: return ToolResult.error(message(R.string.cal_eliminar_id_invalido))
        return try {
            if (gateway.delete(id)) ToolResult.ok(message(R.string.cal_eliminado_id, id))
            else ToolResult.error(message(R.string.cal_eliminar_no_encontrado_id, id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            ToolResult.error(message(R.string.cal_eliminar_sin_permiso))
        } catch (e: Exception) {
            ToolResult.error(message(R.string.cal_eliminar_error))
        }
    }

    private fun eventId(args: JsonObject): Long? = Args.string(args, "id_evento")?.toLongOrNull()?.takeIf { it > 0 }

    private fun message(id: Int, vararg args: Any): String = text(id, args)
}
