package mx.ipn.escom.agendaia.agent

/** Acción que el agente propone y que el usuario confirma o cancela (diapositiva 7). */
data class PlannedAction(val toolName: String, val summary: String)

/** Etapa visible del ciclo, para la línea de tiempo en vivo. */
data class AgentStage(val title: String, val detail: String = "", val success: Boolean? = null)

/** Resultado final de una instrucción. */
data class AgentOutcome(val answer: String, val status: Status, val toolResults: List<ToolOutcome>) {
    enum class Status { COMPLETED, CANCELLED, ERROR, STEP_LIMIT }
}

data class ToolOutcome(val toolName: String, val ok: Boolean, val message: String)

/**
 * Registro del historial visto desde el agente. La implementación real
 * ([RoomAgentHistory]) usa el HistoryRepository del módulo de historial.
 */
interface AgentHistory {
    suspend fun startRun(instruction: String): Long
    suspend fun step(runId: Long, kind: StepType, title: String, detail: String = "", toolName: String? = null, success: Boolean? = null)
    suspend fun finish(runId: Long, status: AgentOutcome.Status, answer: String?)
}

enum class StepType { INTERPRETANDO, PLAN, CONFIRMACION, HERRAMIENTA, RESPUESTA, ERROR }
