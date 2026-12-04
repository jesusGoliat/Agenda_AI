package mx.ipn.escom.agendaia.agent

import mx.ipn.escom.agendaia.history.HistoryRepository
import mx.ipn.escom.agendaia.history.RunStatus
import mx.ipn.escom.agendaia.history.StepKind

/** Adaptador: guarda las etapas del agente con el HistoryRepository (Room) del módulo de historial. */
class RoomAgentHistory(private val repo: HistoryRepository) : AgentHistory {

    override suspend fun startRun(instruction: String): Long = repo.startRun(instruction)

    override suspend fun step(runId: Long, kind: StepType, title: String, detail: String, toolName: String?, success: Boolean?) =
        repo.addStep(runId, StepKind.valueOf(kind.name), title, detail, toolName, success)

    override suspend fun finish(runId: Long, status: AgentOutcome.Status, answer: String?) =
        repo.finishRun(
            runId,
            when (status) {
                AgentOutcome.Status.COMPLETED -> RunStatus.COMPLETADO
                AgentOutcome.Status.CANCELLED -> RunStatus.CANCELADO
                AgentOutcome.Status.ERROR, AgentOutcome.Status.STEP_LIMIT -> RunStatus.ERROR
            },
            answer,
        )
}
