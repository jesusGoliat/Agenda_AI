package mx.ipn.escom.agendaia.agent

import kotlinx.coroutines.test.runTest
import mx.ipn.escom.agendaia.llm.LlmClient
import mx.ipn.escom.agendaia.llm.LlmException
import mx.ipn.escom.agendaia.llm.LlmReply
import mx.ipn.escom.agendaia.llm.dto.ChatMessage
import mx.ipn.escom.agendaia.llm.dto.FunctionCall
import mx.ipn.escom.agendaia.llm.dto.ToolCall
import mx.ipn.escom.agendaia.llm.dto.ToolDef
import mx.ipn.escom.agendaia.settings.AppSettings
import mx.ipn.escom.agendaia.tools.FakeTool
import mx.ipn.escom.agendaia.tools.Feature
import mx.ipn.escom.agendaia.tools.ToolRegistry
import mx.ipn.escom.agendaia.tools.ToolResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** LLM guionado: devuelve respuestas en orden (la última se repite si [repeatLast]). */
class ScriptedLlm(private val replies: List<ChatMessage>, private val repeatLast: Boolean = false) : LlmClient {
    val receivedMessages = mutableListOf<List<ChatMessage>>()
    val receivedTools = mutableListOf<List<ToolDef>>()
    var failWith: LlmException? = null
    val calls get() = receivedMessages.size

    override suspend fun complete(messages: List<ChatMessage>, tools: List<ToolDef>): LlmReply {
        failWith?.let { throw it }
        receivedMessages += messages.toList()
        receivedTools += tools
        val i = receivedMessages.size - 1
        val m = if (i < replies.size) replies[i] else if (repeatLast) replies.last() else error("guion agotado")
        return LlmReply(m, null)
    }
}

class FakeAgentHistory : AgentHistory {
    data class Step(val kind: StepType, val title: String, val detail: String, val tool: String?, val ok: Boolean?)

    val steps = mutableListOf<Step>()
    var instruction: String? = null
    var status: AgentOutcome.Status? = null
    var answer: String? = null
    override suspend fun startRun(instruction: String): Long { this.instruction = instruction; return 1 }
    override suspend fun step(runId: Long, kind: StepType, title: String, detail: String, toolName: String?, success: Boolean?) {
        steps += Step(kind, title, detail, toolName, success)
    }
    override suspend fun finish(runId: Long, status: AgentOutcome.Status, answer: String?) {
        this.status = status; this.answer = answer
    }
}

class AgentLoopTest {
    private val fixedNow = LocalDateTime.of(2025, 12, 10, 8, 30)

    private fun call(id: String, name: String, args: String = "{}") =
        ToolCall(id = id, function = FunctionCall(name, args))

    private fun toolCalls(vararg c: ToolCall) = ChatMessage("assistant", null, toolCalls = c.toList())
    private fun text(s: String) = ChatMessage.assistant(s)

    private val grant = { _: String -> true }

    private class Env(tools: List<FakeTool>, llm: ScriptedLlm, now: LocalDateTime) {
        val history = FakeAgentHistory()
        val loop = AgentLoop(llm, ToolRegistry(tools), history, { now }, ZoneId.of("America/Mexico_City"))
        var confirmCalls = mutableListOf<List<PlannedAction>>()
    }

    private suspend fun Env.go(
        settings: AppSettings = AppSettings(),
        isGranted: (String) -> Boolean = grant,
        answer: Boolean = true,
    ): AgentOutcome = loop.run("hazlo", emptyList(), settings, isGranted, { confirmCalls += it; answer })

    private val evento = { FakeTool("crear_evento") }
    private val alarma = { FakeTool("poner_alarma") }
    private val nota = { FakeTool("guardar_nota") }

    @Test
    fun fraseDeEjemploUnaConfirmacionYTresEjecuciones() = runTest {
        val tools = listOf(evento(), alarma(), nota())
        val llm = ScriptedLlm(
            listOf(
                toolCalls(call("c1", "crear_evento"), call("c2", "poner_alarma"), call("c3", "guardar_nota")),
                text("Todo listo"),
            ),
        )
        val env = Env(tools, llm, fixedNow)
        val out = env.go()

        assertEquals(AgentOutcome.Status.COMPLETED, out.status)
        assertEquals("Todo listo", out.answer)
        assertEquals(1, env.confirmCalls.size)
        assertEquals(listOf("crear_evento", "poner_alarma", "guardar_nota"), env.confirmCalls[0].map { it.toolName })
        tools.forEach { assertEquals(1, it.executions) }
        assertEquals(2, llm.calls)
        val toolMsgs = llm.receivedMessages[1].filter { it.role == "tool" }
        assertEquals(listOf("c1", "c2", "c3"), toolMsgs.map { it.toolCallId })
        assertEquals(3, out.toolResults.size)
        assertTrue(out.toolResults.all { it.ok })

        val kinds = env.history.steps.map { it.kind }
        assertEquals(StepType.INTERPRETANDO, kinds.first())
        assertEquals(StepType.RESPUESTA, kinds.last())
        assertEquals(
            listOf(StepType.INTERPRETANDO, StepType.PLAN, StepType.CONFIRMACION),
            kinds.take(3),
        )
        assertTrue(StepType.HERRAMIENTA in kinds)
        assertEquals(AgentOutcome.Status.COMPLETED, env.history.status)
        assertEquals("hazlo", env.history.instruction)
    }

    @Test
    fun cancelarNoEjecutaNadaYSoloLlamaUnaVezAlModelo() = runTest {
        val tools = listOf(evento(), alarma())
        val llm = ScriptedLlm(listOf(toolCalls(call("c1", "crear_evento"), call("c2", "poner_alarma")), text("x")))
        val env = Env(tools, llm, fixedNow)
        val out = env.go(answer = false)
        assertEquals(AgentOutcome.Status.CANCELLED, out.status)
        tools.forEach { assertEquals(0, it.executions) }
        assertEquals(1, llm.calls)
        assertEquals(AgentOutcome.Status.CANCELLED, env.history.status)
        assertTrue(out.toolResults.isEmpty())
    }

    @Test
    fun sinConfirmacionesEnAjustesNoPideConfirmarYEjecuta() = runTest {
        val t = evento()
        val llm = ScriptedLlm(listOf(toolCalls(call("c1", "crear_evento")), text("ok")))
        val env = Env(listOf(t), llm, fixedNow)
        val out = env.go(settings = AppSettings(confirmations = false), answer = false)
        assertEquals(0, env.confirmCalls.size)
        assertEquals(1, t.executions)
        assertEquals(AgentOutcome.Status.COMPLETED, out.status)
    }

    @Test
    fun herramientaDeSoloLecturaNoPideConfirmacion() = runTest {
        val t = FakeTool("consultar_eventos", requiresConfirmation = false)
        val llm = ScriptedLlm(listOf(toolCalls(call("c1", "consultar_eventos")), text("nada")))
        val env = Env(listOf(t), llm, fixedNow)
        val out = env.go(answer = false)
        assertEquals(0, env.confirmCalls.size)
        assertEquals(1, t.executions)
        assertEquals(AgentOutcome.Status.COMPLETED, out.status)
    }

    @Test
    fun mezclaSoloConfirmaLasQueModifican() = runTest {
        val lectura = FakeTool("consultar_eventos", requiresConfirmation = false)
        val escritura = evento()
        val llm = ScriptedLlm(listOf(toolCalls(call("c1", "consultar_eventos"), call("c2", "crear_evento")), text("ok")))
        val env = Env(listOf(lectura, escritura), llm, fixedNow)
        env.go()
        assertEquals(listOf("crear_evento"), env.confirmCalls.single().map { it.toolName })
        assertEquals(1, lectura.executions)
        assertEquals(1, escritura.executions)
    }

    @Test
    fun limiteDePasos() = runTest {
        val t = FakeTool("consultar_eventos", requiresConfirmation = false)
        val llm = ScriptedLlm(listOf(toolCalls(call("c", "consultar_eventos"))), repeatLast = true)
        val env = Env(listOf(t), llm, fixedNow)
        val out = env.go()
        assertEquals(AgentLoop.MAX_STEPS, llm.calls)
        assertEquals(AgentOutcome.Status.STEP_LIMIT, out.status)
        assertEquals(AgentOutcome.Status.STEP_LIMIT, env.history.status)
        assertEquals(AgentLoop.MAX_STEPS, t.executions)
    }

    @Test
    fun capa2FeatureApagadaNoSeOfreceNiSeEjecuta() = runTest {
        val cal = FakeTool("crear_evento", feature = Feature.CALENDAR)
        val llm = ScriptedLlm(listOf(toolCalls(call("c1", "crear_evento")), text("no pude")))
        val env = Env(listOf(cal), llm, fixedNow)
        val out = env.go(settings = AppSettings(calendarEnabled = false))
        assertTrue(llm.receivedTools[0].isEmpty())
        assertEquals(0, cal.executions)
        assertEquals(0, env.confirmCalls.size)
        val toolMsg = llm.receivedMessages[1].single { it.role == "tool" }
        assertEquals("c1", toolMsg.toolCallId)
        assertTrue(toolMsg.content!!.contains("desactivada"))
        assertEquals(false, out.toolResults.single().ok)
    }

    @Test
    fun capa1PermisoNoConcedidoNoSeOfrece() = runTest {
        val perm = "android.permission.WRITE_CALENDAR"
        val cal = FakeTool("crear_evento", androidPermissions = listOf(perm))
        val otra = nota()
        val llm = ScriptedLlm(listOf(toolCalls(call("c1", "crear_evento")), text("falta permiso")))
        val env = Env(listOf(cal, otra), llm, fixedNow)
        env.go(isGranted = { false })
        assertEquals(listOf("guardar_nota"), llm.receivedTools[0].map { it.function.name })
        assertEquals(0, cal.executions)
        assertTrue(llm.receivedMessages[1].single { it.role == "tool" }.content!!.contains("WRITE_CALENDAR"))
    }

    @Test
    fun conPermisoConcedidoSeOfrece() = runTest {
        val cal = FakeTool("crear_evento", androidPermissions = listOf("p.X"))
        val llm = ScriptedLlm(listOf(text("hola")))
        Env(listOf(cal), llm, fixedNow).go(isGranted = { it == "p.X" })
        assertEquals(listOf("crear_evento"), llm.receivedTools[0].map { it.function.name })
    }

    @Test
    fun herramientaInexistenteDevuelveError() = runTest {
        val llm = ScriptedLlm(listOf(toolCalls(call("c1", "no_existe")), text("ok")))
        val env = Env(listOf(evento()), llm, fixedNow)
        val out = env.go()
        assertEquals(AgentOutcome.Status.COMPLETED, out.status)
        assertTrue(llm.receivedMessages[1].single { it.role == "tool" }.content!!.contains("no existe"))
    }

    @Test
    fun argumentosJsonInvalidosDanErrorSinExcepcion() = runTest {
        val t = evento()
        val llm = ScriptedLlm(listOf(toolCalls(call("c1", "crear_evento", "{no es json")), text("ok")))
        val env = Env(listOf(t), llm, fixedNow)
        val out = env.go()
        assertEquals(AgentOutcome.Status.COMPLETED, out.status)
        assertEquals(0, t.executions)
        assertEquals(false, out.toolResults.single().ok)
        assertTrue(llm.receivedMessages[1].single { it.role == "tool" }.content!!.contains("inválidos"))
        assertEquals(0, env.confirmCalls.size)
    }

    @Test
    fun argumentosVaciosSeTratanComoObjetoVacio() = runTest {
        val t = evento()
        val llm = ScriptedLlm(listOf(toolCalls(call("c1", "crear_evento", "")), text("ok")))
        Env(listOf(t), llm, fixedNow).go()
        assertEquals(1, t.executions)
    }

    @Test
    fun herramientaFallidaSeReportaAlModelo() = runTest {
        val t = FakeTool("crear_evento", result = ToolResult.error("sin calendario"))
        val llm = ScriptedLlm(listOf(toolCalls(call("c1", "crear_evento")), text("falló")))
        val out = Env(listOf(t), llm, fixedNow).go()
        assertEquals(false, out.toolResults.single().ok)
        assertTrue(llm.receivedMessages[1].single { it.role == "tool" }.content!!.contains("sin calendario"))
    }

    @Test
    fun llmExceptionDaStatusErrorConUserMessage() = runTest {
        val llm = ScriptedLlm(emptyList()).also { it.failWith = LlmException("Sin conexión") }
        val env = Env(listOf(evento()), llm, fixedNow)
        val out = env.go()
        assertEquals(AgentOutcome.Status.ERROR, out.status)
        assertEquals("Sin conexión", out.answer)
        assertEquals(AgentOutcome.Status.ERROR, env.history.status)
        assertEquals(StepType.ERROR, env.history.steps.last().kind)
    }

    @Test
    fun systemPromptContieneLaFechaInyectada() = runTest {
        val llm = ScriptedLlm(listOf(text("hola")))
        val env = Env(listOf(evento()), llm, fixedNow)
        env.go()
        val system = llm.receivedMessages[0].first()
        assertEquals("system", system.role)
        assertTrue(system.content!!, system.content!!.contains("10 de diciembre de 2025"))
        assertTrue(system.content!!.contains("08:30"))
        assertTrue(system.content!!.contains("America/Mexico_City"))
    }

    @Test
    fun respuestaVaciaDaListo() = runTest {
        val llm = ScriptedLlm(listOf(ChatMessage.assistant("  ")))
        val out = Env(emptyList(), llm, fixedNow).go()
        assertEquals("Listo.", out.answer)
    }

    @Test
    fun soloSeEnvianUltimosMensajesPrevios() = runTest {
        val llm = ScriptedLlm(listOf(text("ok")))
        val env = Env(emptyList(), llm, fixedNow)
        val prev = (1..30).map { ChatMessage.user("m$it") }
        env.loop.run("ahora", prev, AppSettings(), grant, { true })
        // system + 12 previos + instrucción
        assertEquals(1 + AgentLoop.MAX_PREVIOUS_MESSAGES + 1, llm.receivedMessages[0].size)
        assertEquals("m30", llm.receivedMessages[0][llm.receivedMessages[0].size - 2].content)
    }

    @Test
    fun respuestaSeMuestraSinMarkdown() {
        assertEquals(
            "Nota:\n• Título: Repasar\n• Contenido: integrales",
            AgentLoop.plainText("## Nota:\n- **Título:** Repasar\n- **Contenido:** integrales"),
        )
    }
}
