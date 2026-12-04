package mx.ipn.escom.agendaia.history

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeHistoryDao : HistoryDao {
    private val runs = MutableStateFlow<List<AgentRunEntity>>(emptyList())
    private val steps = MutableStateFlow<List<AgentStepEntity>>(emptyList())
    private var runId = 1L
    private var stepId = 1L

    override suspend fun insertRun(run: AgentRunEntity): Long {
        val r = run.copy(id = runId++)
        runs.value = runs.value + r
        return r.id
    }
    override suspend fun updateRun(run: AgentRunEntity) { runs.value = runs.value.map { if (it.id == run.id) run else it } }
    override suspend fun finishRun(id: Long, status: String, finishedAt: Long, finalAnswer: String?) {
        runs.value = runs.value.map { if (it.id == id) it.copy(status = status, finishedAt = finishedAt, finalAnswer = finalAnswer) else it }
    }
    override suspend fun insertStep(step: AgentStepEntity): Long {
        val s = step.copy(id = stepId++)
        steps.value = steps.value + s
        return s.id
    }
    override fun observeRuns(): Flow<List<RunWithSteps>> = runs.map { rs ->
        rs.sortedByDescending { it.startedAt }.map { r -> RunWithSteps(r, steps.value.filter { it.runId == r.id }.reversed()) }
    }
    override suspend fun clearAll() { runs.value = emptyList(); steps.value = emptyList() }
}

class HistoryRepositoryTest {
    private var now = 100L
    private val repo = HistoryRepository(FakeHistoryDao()) { now++ }

    @Test fun runLifecycle() = runTest {
        val id = repo.startRun("Agenda examen")
        repo.addStep(id, StepKind.INTERPRETANDO, "Interpretando")
        repo.addStep(id, StepKind.HERRAMIENTA, "Crear evento", toolName = "crear_evento", success = true)
        repo.finishRun(id, RunStatus.COMPLETADO, "Listo")
        val run = repo.observeRuns().first().single()
        assertEquals("COMPLETADO", run.run.status)
        assertNotNull(run.run.finishedAt)
        assertEquals("Listo", run.run.finalAnswer)
        assertEquals(listOf("INTERPRETANDO", "HERRAMIENTA"), run.steps.map { it.kind })
        assertTrue(run.run.finishedAt!! > run.run.startedAt)
    }

    @Test fun clearRemovesEverything() = runTest {
        repo.startRun("x")
        repo.clear()
        assertTrue(repo.observeRuns().first().isEmpty())
    }
}
