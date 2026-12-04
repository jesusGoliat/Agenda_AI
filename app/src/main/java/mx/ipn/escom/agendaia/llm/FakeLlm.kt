package mx.ipn.escom.agendaia.llm

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import mx.ipn.escom.agendaia.llm.dto.ChatMessage
import mx.ipn.escom.agendaia.llm.dto.FunctionCall
import mx.ipn.escom.agendaia.llm.dto.ToolCall
import mx.ipn.escom.agendaia.llm.dto.ToolDef
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/**
 * Modelo **simulado** (LLM_MOCK=true): reglas simples por palabras clave, sin red ni costo.
 * Sirve para probar la interfaz, para la demo de respaldo y para no gastar presupuesto.
 * No pretende entender lenguaje natural como el modelo real.
 */
class FakeLlm(private val now: () -> LocalDateTime = LocalDateTime::now) : LlmClient {

    private var counter = 0

    override suspend fun complete(messages: List<ChatMessage>, tools: List<ToolDef>): LlmReply {
        val last = messages.last()
        val available = tools.map { it.function.name }.toSet()
        val instruction = normalize(messages.lastOrNull { it.role == "user" }?.content.orEmpty())
        // Las notas se revisan antes que los eventos: «borra la nota…» también empieza con «borra».
        val rawInstruction = messages.lastOrNull { it.role == "user" }?.content.orEmpty().trim()
        noteChange(rawInstruction, messages, available)?.let { return it }
        // También antes de crear: «cancela el recordatorio…» no debe programar uno nuevo.
        reminderRequest(rawInstruction, instruction, messages, available)?.let { return it }
        val deletion = DELETE_REQUEST.matchEntire(instruction)
        if (deletion != null) {
            val lookup = messages.dropLast(1).lastOrNull()?.toolCalls?.singleOrNull()
            if (last.role != "tool") return startDeletion(deletion.groupValues[1], instruction, available)
            if (lookup?.function?.name == "consultar_eventos" && lookup.id == last.toolCallId) {
                return planDeletion(last, available)
            }
        }
        if (last.role == "tool") {
            // Segunda vuelta del ciclo: resumir los resultados de las herramientas.
            val results = messages.takeLastWhile { it.role == "tool" }.mapNotNull { it.content }
            val lines = results.map { r ->
                runCatching { Json.parseToJsonElement(r).jsonObject["mensaje"]?.jsonPrimitive?.content }.getOrNull() ?: r
            }
            return reply(ChatMessage.assistant("(Simulado) Listo:\n" + lines.joinToString("\n") { "• " + it.take(160) }))
        }
        val text = normalize(last.content.orEmpty())
        val calls = mutableListOf<ToolCall>()
        val start = guessDateTime(text)

        fun add(name: String, args: kotlinx.serialization.json.JsonObject) {
            if (name in available) calls += ToolCall(id = "sim_${++counter}", function = FunctionCall(name, args.toString()))
        }

        val title = guessTitle(last.content.orEmpty())
        if (Regex("\\b(agenda|agendar|evento|cita|examen)\\b").containsMatchIn(text) && !text.contains("que tengo")) {
            add("crear_evento", buildJsonObject { put("titulo", title); put("inicio", start.toString()); put("duracion_min", 60) })
        }
        if (text.contains("alarma")) {
            val alarm = if (text.contains("hora antes")) start.minusHours(1) else start
            add("poner_alarma", buildJsonObject { put("fecha_hora", alarm.toString()); put("mensaje", title) })
        }
        if (Regex("\\b(recuerdame|recordatorio)\\b").containsMatchIn(text)) {
            add("crear_recordatorio", buildJsonObject { put("titulo", title); put("fecha_hora", start.toString()) })
        }
        if (Regex("\\b(anota|nota|apunta)\\b").containsMatchIn(text) && !text.contains("busca")) {
            val content = last.content.orEmpty().substringAfter("anota", "").trim().ifEmpty { last.content.orEmpty() }
            add("guardar_nota", buildJsonObject { put("titulo", content.take(60)); put("contenido", content) })
        }
        if (text.contains("busca") && text.contains("nota")) {
            add("buscar_notas", buildJsonObject { put("texto", text.substringAfterLast(" ")) })
        }
        if (text.contains("que tengo") || text.contains("mis eventos")) {
            add("consultar_eventos", buildJsonObject { put("desde", start.toLocalDate().toString()) })
        }

        return if (calls.isEmpty()) {
            reply(ChatMessage.assistant("(Simulado) No identifiqué ninguna acción. Prueba con «agenda…», «ponme una alarma…» o «anota…»."))
        } else {
            reply(ChatMessage(role = "assistant", content = null, toolCalls = calls))
        }
    }

    /**
     * «borra la nota X» y «edita la nota X: texto nuevo»: primero busca y después usa el id devuelto.
     * Se usa el texto original porque la búsqueda de notas distingue acentos.
     */
    private fun noteChange(instruction: String, messages: List<ChatMessage>, available: Set<String>): LlmReply? {
        val delete = NOTE_DELETE.matchEntire(instruction)
        val edit = NOTE_EDIT.matchEntire(instruction)
        val query = (delete ?: edit)?.groupValues?.get(1)?.trim()?.trimEnd('.', '?', '!') ?: return null
        val action = if (delete != null) "eliminar_nota" else "actualizar_nota"
        val last = messages.last()
        if (last.role != "tool") {
            if ("buscar_notas" !in available || action !in available) return null
            return toolReply("buscar_notas", buildJsonObject { put("texto", query) })
        }
        val lookup = messages.dropLast(1).lastOrNull()?.toolCalls?.singleOrNull()
        if (lookup?.function?.name != "buscar_notas" || lookup.id != last.toolCallId) return null
        val data = runCatching { Json.parseToJsonElement(last.content.orEmpty()).jsonObject["datos"] as? JsonArray }
            .getOrNull()
        val id = data?.mapNotNull { (it as? JsonObject)?.get("id_nota")?.jsonPrimitive?.longOrNull }?.singleOrNull()
        if (id != null) {
            return toolReply(action, buildJsonObject {
                put("id_nota", id)
                if (edit != null) put("contenido", edit.groupValues[2].trim())
            })
        }
        val message = when {
            data == null -> "No pude buscar en las notas."
            data.isEmpty() -> "No encontré esa nota."
            else -> "Hay varias notas que coinciden. Usa un texto más específico."
        }
        return reply(ChatMessage.assistant("(Simulado) $message"))
    }

    /** «qué recordatorios tengo» lista; «cancela el recordatorio X» lista y cancela la única coincidencia. */
    private fun reminderRequest(raw: String, instruction: String, messages: List<ChatMessage>, available: Set<String>): LlmReply? {
        val cancel = REMINDER_CANCEL.matchEntire(raw)
        if (cancel == null && !REMINDER_LIST.containsMatchIn(instruction)) return null
        val last = messages.last()
        if (last.role != "tool") {
            val needed = if (cancel != null) listOf("listar_recordatorios", "cancelar_recordatorio") else listOf("listar_recordatorios")
            if (!available.containsAll(needed)) {
                return reply(ChatMessage.assistant("(Simulado) Activa las notificaciones para consultar tus recordatorios."))
            }
            return toolReply("listar_recordatorios", buildJsonObject { })
        }
        val lookup = messages.dropLast(1).lastOrNull()?.toolCalls?.singleOrNull()
        if (cancel == null || lookup?.function?.name != "listar_recordatorios" || lookup.id != last.toolCallId) return null
        val query = cancel.groupValues[1].trim().trimEnd('.', '?', '!')
        val data = runCatching { Json.parseToJsonElement(last.content.orEmpty()).jsonObject["datos"] as? JsonArray }
            .getOrNull()
        val matches = data?.mapNotNull { it as? JsonObject }
            ?.filter { normalize(it["titulo"]?.jsonPrimitive?.content.orEmpty()).contains(normalize(query)) }
        val id = matches?.singleOrNull()?.get("id_recordatorio")?.jsonPrimitive?.content
        if (id != null) return toolReply("cancelar_recordatorio", buildJsonObject { put("id_recordatorio", id) })
        val message = when {
            matches == null -> "No pude consultar los recordatorios."
            matches.isEmpty() -> "No encontré ese recordatorio entre los pendientes."
            else -> "Hay varios recordatorios que coinciden. Usa un título más específico."
        }
        return reply(ChatMessage.assistant("(Simulado) $message"))
    }

    private fun startDeletion(titleAndDate: String, instruction: String, available: Set<String>): LlmReply {
        if ("consultar_eventos" !in available || "eliminar_evento" !in available) {
            return reply(ChatMessage.assistant("(Simulado) Activa el calendario y concede sus permisos para eliminar eventos."))
        }
        val title = titleAndDate.replace(DELETE_DATE, "").removePrefix("evento ").trim().trimEnd('.', '?', '!')
        if (title.isBlank() || title == "evento" || title.startsWith("nota ")) {
            return reply(ChatMessage.assistant("(Simulado) Indica el título y el día del evento que quieres eliminar."))
        }
        val date = if (DELETE_DATE.containsMatchIn(titleAndDate)) guessDateTime(instruction).toLocalDate()
        else now().toLocalDate()
        return toolReply("consultar_eventos", buildJsonObject {
            put("desde", date.toString())
            put("titulo", title)
        })
    }

    private fun planDeletion(result: ChatMessage, available: Set<String>): LlmReply {
        val data = runCatching { Json.parseToJsonElement(result.content.orEmpty()).jsonObject["datos"] as? JsonArray }
            .getOrNull()
        val id = data?.mapNotNull { (it as? JsonObject)?.get("id_evento")?.jsonPrimitive?.longOrNull }
            ?.distinct()?.singleOrNull()
        if (id != null && "eliminar_evento" in available) {
            return toolReply("eliminar_evento", buildJsonObject { put("id_evento", id) })
        }
        val message = when {
            data == null -> "No pude consultar el calendario."
            data.isEmpty() -> "No encontré el evento en esa fecha."
            else -> "Hay varias coincidencias. Indica un título más específico o una fecha distinta."
        }
        return reply(ChatMessage.assistant("(Simulado) $message"))
    }

    private fun toolReply(name: String, args: JsonObject): LlmReply = reply(ChatMessage(
        role = "assistant",
        toolCalls = listOf(ToolCall(id = "sim_${++counter}", function = FunctionCall(name, args.toString()))),
    ))

    private fun reply(m: ChatMessage) = LlmReply(m, usage = null)

    private companion object {
        val REMINDER_CANCEL = Regex("""(?i)^(?:cancela|cancelar|borra|borrar|elimina|eliminar)\s+(?:el\s+)?recordatorio\s+(?:(?:de|sobre)\s+)?(.+)$""")
        val REMINDER_LIST = Regex("""\b(?:que|cuales|mis|lista|listar|muestra|ver)\b.*\brecordatorios\b""")
        val NOTE_DELETE = Regex("""(?i)^(?:borra|borrar|elimina|eliminar)\s+(?:la\s+)?nota\s+(?:(?:de|sobre)\s+)?(.+)$""")
        val NOTE_EDIT = Regex("""(?i)^(?:edita|editar|actualiza|actualizar|cambia|cambiar)\s+(?:la\s+)?nota\s+(?:(?:de|sobre)\s+)?([^:]+):\s*(.+)$""")
        val DELETE_REQUEST = Regex("""^(?:borra|borrar|elimina|eliminar)\s+(?:(?:el|la)\s+)?(.+)$""")
        val DELETE_DATE = Regex("""\s+(?:(?:del|el|este)\s+)?(?:lunes|martes|miercoles|jueves|viernes|sabado|domingo|hoy|manana)\b.*$""")
    }

    private fun normalize(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")

    private fun guessTitle(original: String): String {
        val m = Regex("(?i)(?:agenda|agendar|recuérdame|recuerdame)\\s+(?:el|la|un|una)?\\s*([^,.]+?)(?:\\s+(?:el|este|mañana|hoy|a las)\\b|[,.]|$)")
            .find(original)
        return m?.groupValues?.get(1)?.trim()?.replaceFirstChar { it.uppercase() }?.take(60) ?: "Pendiente"
    }

    private fun guessDateTime(text: String): LocalDateTime {
        val today = now().toLocalDate()
        val days = mapOf(
            "lunes" to DayOfWeek.MONDAY, "martes" to DayOfWeek.TUESDAY, "miercoles" to DayOfWeek.WEDNESDAY,
            "jueves" to DayOfWeek.THURSDAY, "viernes" to DayOfWeek.FRIDAY, "sabado" to DayOfWeek.SATURDAY,
            "domingo" to DayOfWeek.SUNDAY,
        )
        val date: LocalDate = when {
            text.contains("pasado manana") -> today.plusDays(2)
            text.contains("manana") -> today.plusDays(1)
            text.contains("hoy") -> today
            else -> days.entries.firstOrNull { text.contains(it.key) }?.let { today.with(TemporalAdjusters.next(it.value)) }
                ?: today.plusDays(1)
        }
        val hour = Regex("a las (\\d{1,2})(?::(\\d{2}))?").find(text)
        val time = hour?.let {
            LocalTime.of(it.groupValues[1].toInt().coerceIn(0, 23), it.groupValues[2].ifEmpty { "0" }.toInt().coerceIn(0, 59))
        } ?: LocalTime.of(10, 0)
        return LocalDateTime.of(date, time)
    }
}
