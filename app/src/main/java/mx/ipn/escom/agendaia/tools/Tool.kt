package mx.ipn.escom.agendaia.tools

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Función del teléfono que el agente puede usar (diapositiva 6 del PDF).
 *
 * Cada herramienta se describe al modelo con [name], [description] y un esquema
 * JSON de [parameters]. El modelo devuelve una *tool call* con argumentos JSON y
 * la app ejecuta [execute].
 */
interface Tool {
    /** Nombre exacto que verá el modelo, p. ej. `crear_evento`. */
    val name: String

    /** Qué hace la herramienta y cuándo usarla (en español, para el modelo). */
    val description: String

    /** Esquema JSON (`type: object`) de los argumentos. Ver [ToolSchema]. */
    val parameters: JsonObject

    /** `true` si modifica algo del teléfono y debe aparecer en el plan a confirmar. */
    val requiresConfirmation: Boolean

    /** Interruptor de la app (capa 2) del que depende. */
    val feature: Feature

    /** Permisos de Android (capa 1) que deben estar concedidos para ofrecerla al modelo. */
    val androidPermissions: List<String>

    /** Frase corta para la tarjeta de confirmación, p. ej. «Crear evento “Examen” el vie 12 dic, 10:00». */
    fun summarize(args: JsonObject): String

    /** Permite consultar datos del dispositivo para preparar un resumen antes de confirmar. */
    suspend fun prepareSummary(args: JsonObject): String = runCatching { summarize(args) }.getOrDefault(name)

    /** Ejecuta la acción. No debe lanzar excepciones: los errores se devuelven en [ToolResult]. */
    suspend fun execute(args: JsonObject): ToolResult
}

/** Interruptores por función de Ajustes (capa 2 de permisos, diapositiva 9). */
enum class Feature { CALENDAR, MICROPHONE, NOTIFICATIONS, NONE }

/**
 * Resultado de una herramienta. [message] es lo que se le devuelve al modelo y lo
 * que se guarda en el historial; [data] es opcional (p. ej. la lista de eventos).
 */
data class ToolResult(
    val ok: Boolean,
    val message: String,
    val data: JsonElement? = null,
) {
    companion object {
        fun ok(message: String, data: JsonElement? = null) = ToolResult(true, message, data)
        fun error(message: String) = ToolResult(false, message)
    }
}
