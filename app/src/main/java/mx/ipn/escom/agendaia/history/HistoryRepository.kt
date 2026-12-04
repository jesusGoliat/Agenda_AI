package mx.ipn.escom.agendaia.history

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Bitácora del agente: el bucle del agente llama estas funciones para que el usuario
 * pueda auditar qué se interpretó, qué se confirmó y qué herramientas se ejecutaron.
 */
class HistoryRepository(
    private val dao: HistoryDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun startRun(instruction: String): Long =
        dao.insertRun(AgentRunEntity(instruction = instruction, startedAt = clock(), status = RunStatus.EN_CURSO.name))

    suspend fun addStep(
        runId: Long,
        kind: StepKind,
        title: String,
        detail: String = "",
        toolName: String? = null,
        success: Boolean? = null,
    ) {
        dao.insertStep(
            AgentStepEntity(runId = runId, at = clock(), kind = kind.name, title = title, detail = detail, toolName = toolName, success = success),
        )
    }

    suspend fun finishRun(runId: Long, status: RunStatus, finalAnswer: String?) {
        dao.finishRun(runId, status.name, clock(), finalAnswer)
    }

    /** Los pasos se ordenan aquí (por hora y luego id) porque @Relation no garantiza orden. */
    fun observeRuns(): Flow<List<RunWithSteps>> = dao.observeRuns().map { runs ->
        runs.map { r -> r.copy(steps = r.steps.sortedWith(compareBy({ it.at }, { it.id }))) }
    }

    suspend fun clear() = dao.clearAll()
}
