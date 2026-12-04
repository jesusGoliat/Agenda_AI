package mx.ipn.escom.agendaia.agent

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import mx.ipn.escom.agendaia.llm.LlmClient
import mx.ipn.escom.agendaia.llm.LlmException
import mx.ipn.escom.agendaia.llm.dto.ChatMessage
import mx.ipn.escom.agendaia.llm.dto.FunctionDef
import mx.ipn.escom.agendaia.llm.dto.ToolCall
import mx.ipn.escom.agendaia.llm.dto.ToolDef
import mx.ipn.escom.agendaia.settings.AppSettings
import mx.ipn.escom.agendaia.tools.Tool
import mx.ipn.escom.agendaia.tools.ToolGate
import mx.ipn.escom.agendaia.tools.ToolRegistry
import mx.ipn.escom.agendaia.tools.ToolResult
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * El ciclo del agente (diapositiva 5):
 * ```
 * while (respuesta.toolCalls.isNotEmpty() && pasos < MAX_PASOS) {
 *     val resultado = ejecutar(toolCall)
 *     respuesta = modelo.enviar(historial + resultado)
 * }
 * ```
 * Además aplica: herramientas filtradas por permisos (capa 1 y 2), **plan + una sola
 * confirmación** para las acciones que modifican (si «Confirmaciones» está activo) y
 * registro de cada etapa en el historial.
 */
class AgentLoop(
    private val llm: LlmClient,
    private val registry: ToolRegistry,
    private val history: AgentHistory,
    private val now: () -> LocalDateTime = LocalDateTime::now,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {

    /**
     * Ejecuta una instrucción completa.
     * @param previous turnos anteriores de la conversación (solo texto de usuario y asistente).
     * @param confirm se llama una vez por turno con las acciones a confirmar; `true` = aplicar todas.
     * @param onStage notifica cada etapa a la interfaz.
     */
    suspend fun run(
        instruction: String,
        previous: List<ChatMessage>,
        settings: AppSettings,
        isGranted: (String) -> Boolean,
        confirm: suspend (List<PlannedAction>) -> Boolean,
        onStage: (AgentStage) -> Unit = {},
    ): AgentOutcome {
        val runId = history.startRun(instruction)
        val available = registry.available(settings, isGranted)
        val toolDefs = available.map { it.toDef() }
        val messages = mutableListOf(ChatMessage.system(systemPrompt()))
        messages += previous.takeLast(MAX_PREVIOUS_MESSAGES)
        messages += ChatMessage.user(instruction)
        val outcomes = mutableListOf<ToolOutcome>()

        suspend fun stage(type: StepType, title: String, detail: String = "", tool: String? = null, ok: Boolean? = null) {
            onStage(AgentStage(title, detail, ok))
            history.step(runId, type, title, detail, tool, ok)
        }

        suspend fun finish(status: AgentOutcome.Status, answer: String): AgentOutcome {
            history.finish(runId, status, answer)
            return AgentOutcome(answer, status, outcomes)
        }

        stage(StepType.INTERPRETANDO, "Interpretando la petición", "${available.size} herramientas disponibles")

        try {
            var steps = 0
            while (steps < MAX_STEPS) {
                steps++
                val reply = llm.complete(messages, toolDefs).message
                val calls = reply.toolCalls.orEmpty()
                messages += reply.copy(content = reply.content, toolCalls = calls.ifEmpty { null })

                if (calls.isEmpty()) {
                    val answer = plainText(reply.content?.trim().orEmpty()).ifEmpty { "Listo." }
                    stage(StepType.RESPUESTA, "Respuesta", answer)
                    return finish(AgentOutcome.Status.COMPLETED, answer)
                }

                // 1) Primero el plan: resolver cada tool call antes de ejecutar nada.
                val planned = calls.map { resolve(it, available, settings, isGranted) }
                stage(
                    StepType.PLAN,
                    "Plan: ${planned.size} acción(es)",
                    planned.joinToString("\n") { "• " + (it.summary ?: "${it.call.function.name}: ${it.error}") },
                )

                // 2) Una sola confirmación para todas las acciones que modifican.
                val toConfirm = planned.filter { it.tool != null && it.error == null && it.tool.requiresConfirmation }
                if (toConfirm.isNotEmpty() && settings.confirmations) {
                    val approved = confirm(toConfirm.map { PlannedAction(it.tool!!.name, it.summary!!) })
                    stage(StepType.CONFIRMACION, if (approved) "Confirmado por el usuario" else "Cancelado por el usuario", ok = approved)
                    if (!approved) {
                        // No se ejecuta nada y no se vuelve a llamar al modelo (ahorra costo).
                        return finish(AgentOutcome.Status.CANCELLED, "Cancelado. No se hizo ningún cambio.")
                    }
                }

                // 3) Ejecutar exactamente lo planeado y devolver cada resultado al modelo.
                for (p in planned) {
                    val result = if (p.tool == null || p.error != null) {
                        ToolResult.error(p.error ?: "Herramienta no disponible.")
                    } else {
                        stage(StepType.HERRAMIENTA, "Ejecutando ${p.tool.name}", p.summary.orEmpty(), p.tool.name)
                        safeExecute(p.tool, p.args!!)
                    }
                    outcomes += ToolOutcome(p.call.function.name, result.ok, result.message)
                    stage(StepType.HERRAMIENTA, "Resultado de ${p.call.function.name}", result.message, p.call.function.name, result.ok)
                    messages += ChatMessage.toolResult(p.call.id, result.toModelContent())
                }
            }
            val msg = "Me detuve tras $MAX_STEPS pasos para no gastar de más. Revisa el historial."
            stage(StepType.ERROR, "Límite de pasos alcanzado", msg, ok = false)
            return finish(AgentOutcome.Status.STEP_LIMIT, msg)
        } catch (e: CancellationException) {
            history.finish(runId, AgentOutcome.Status.CANCELLED, "Interrumpido.")
            throw e
        } catch (e: LlmException) {
            stage(StepType.ERROR, "Error", e.userMessage, ok = false)
            return finish(AgentOutcome.Status.ERROR, e.userMessage)
        } catch (e: Exception) {
            val msg = "Ocurrió un error inesperado: ${e.message ?: e::class.simpleName}"
            stage(StepType.ERROR, "Error", msg, ok = false)
            return finish(AgentOutcome.Status.ERROR, msg)
        }
    }

    private class Planned(val call: ToolCall, val tool: Tool?, val args: JsonObject?, val summary: String?, val error: String?)

    private suspend fun resolve(call: ToolCall, available: List<Tool>, settings: AppSettings, isGranted: (String) -> Boolean): Planned {
        val name = call.function.name
        val tool = available.firstOrNull { it.name == name }
        if (tool == null) {
            // «Sin permiso, sin herramienta» (diapositiva 9).
            val known = registry.find(name)
            val reason = known?.let { ToolGate.blockedReason(it, settings, isGranted) } ?: "La herramienta «$name» no existe."
            return Planned(call, null, null, null, reason)
        }
        val args = try {
            Json.parseToJsonElement(call.function.arguments.ifBlank { "{}" }).jsonObject
        } catch (e: Exception) {
            return Planned(call, tool, null, null, "Argumentos JSON inválidos para $name.")
        }
        val summary = try {
            tool.prepareSummary(args)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Planned(call, tool, args, null, e.message ?: "No se pudo preparar $name.")
        }
        return Planned(call, tool, args, summary, null)
    }

    private suspend fun safeExecute(tool: Tool, args: JsonObject): ToolResult = try {
        tool.execute(args)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ToolResult.error("Falló ${tool.name}: ${e.message ?: e::class.simpleName}")
    }

    private fun ToolResult.toModelContent(): String = buildJsonObject {
        put("ok", ok)
        put("mensaje", message)
        data?.let { put("datos", it) }
    }.toString().take(MAX_TOOL_RESULT_CHARS)

    private fun Tool.toDef() = ToolDef(function = FunctionDef(name, description, parameters))

    internal fun systemPrompt(): String {
        val n = now()
        val es = Locale("es", "MX")
        return """
            Eres Agenda IA, un asistente de agenda en un teléfono Android. Responde en español, breve y claro, en texto plano sin Markdown.
            Hoy es ${n.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", es))}, son las ${n.format(DateTimeFormatter.ofPattern("HH:mm"))} (zona ${zone.id}).
            Usa las herramientas para actuar; puedes pedir varias en una misma respuesta.
            Fechas y horas en ISO-8601 local (AAAA-MM-DDTHH:MM). Calcula tú las fechas relativas («el viernes», «una hora antes»).
            Si falta un dato indispensable, pregúntalo en lugar de inventarlo. No afirmes que algo se hizo si la herramienta falló.
            Si una función está desactivada o sin permiso, explícalo y sugiere activarla en Ajustes.
        """.trimIndent()
    }

    companion object {
        /** El chat muestra texto plano: quita negritas, cursivas y encabezados de Markdown si el modelo los usa. */
        internal fun plainText(text: String): String = text
            .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
            .replace(Regex("""(?m)^#{1,6}\s+"""), "")
            .replace(Regex("""(?m)^\s*[-*]\s+"""), "• ")

        const val MAX_STEPS = 5
        const val MAX_PREVIOUS_MESSAGES = 12
        const val MAX_TOOL_RESULT_CHARS = 1_500
    }
}
