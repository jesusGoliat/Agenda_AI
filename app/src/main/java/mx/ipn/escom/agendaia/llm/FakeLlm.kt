package mx.ipn.escom.agendaia.llm

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
        if (last.role == "tool") {
            // Segunda vuelta del ciclo: resumir los resultados de las herramientas.
            val results = messages.takeLastWhile { it.role == "tool" }.mapNotNull { it.content }
            val lines = results.map { r ->
                runCatching { Json.parseToJsonElement(r).jsonObject["mensaje"]?.jsonPrimitive?.content }.getOrNull() ?: r
            }
            return reply(ChatMessage.assistant("(Simulado) Listo:\n" + lines.joinToString("\n") { "• " + it.take(160) }))
        }
        val text = normalize(last.content.orEmpty())
        val available = tools.map { it.function.name }.toSet()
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

    private fun reply(m: ChatMessage) = LlmReply(m, usage = null)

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
