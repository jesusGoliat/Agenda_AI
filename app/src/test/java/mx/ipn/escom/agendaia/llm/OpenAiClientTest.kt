package mx.ipn.escom.agendaia.llm

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import mx.ipn.escom.agendaia.llm.dto.ChatMessage
import mx.ipn.escom.agendaia.llm.dto.FunctionDef
import mx.ipn.escom.agendaia.llm.dto.ToolDef
import mx.ipn.escom.agendaia.llm.usage.UsageStore
import mx.ipn.escom.agendaia.llm.usage.UsageTotals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FakeUsageStore(var spent: Double = 0.0) : UsageStore {
    data class Rec(val model: String, val prompt: Int, val completion: Int)

    val records = mutableListOf<Rec>()
    override suspend fun record(model: String, promptTokens: Int, completionTokens: Int) {
        records += Rec(model, promptTokens, completionTokens)
    }

    override suspend fun totals() = UsageTotals(records.size, 0, 0, spent)
    override fun observeTotals(): Flow<UsageTotals> = flowOf(UsageTotals(costUsd = spent))
}

class OpenAiClientTest {
    private val config = LlmConfig("sk-test", "gpt-4o-mini", 300, 1.0, mock = false)
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private val okBody = """
        {"id":"x","choices":[{"index":0,"finish_reason":"tool_calls","message":{"role":"assistant","content":null,
        "tool_calls":[{"id":"call_1","type":"function","function":{"name":"crear_evento","arguments":"{\"titulo\":\"A\"}"}}]}}],
        "usage":{"prompt_tokens":100,"completion_tokens":20,"total_tokens":120}}
    """.trimIndent()

    private val tool = ToolDef(function = FunctionDef("crear_evento", "d", buildJsonObject { put("type", "object") }))
    private val msgs = listOf(ChatMessage.system("s"), ChatMessage.user("hola"))

    private class Harness(
        val requests: MutableList<HttpRequestData>,
        val bodies: MutableList<String>,
        val client: OpenAiClient,
        val usage: FakeUsageStore,
    )

    private fun harness(
        config: LlmConfig = this.config,
        usage: FakeUsageStore = FakeUsageStore(),
        budgetLimit: Double = 1.0,
        responder: (Int) -> Pair<HttpStatusCode, String>,
    ): Harness {
        val requests = mutableListOf<HttpRequestData>()
        val bodies = mutableListOf<String>()
        val engine = MockEngine { req ->
            requests += req
            bodies += String(req.body.toByteArray())
            val (status, body) = responder(requests.size)
            respond(body, status, jsonHeaders)
        }
        val client = OpenAiClient(config, usage, BudgetGuard(usage, budgetLimit), engine, retryDelayMs = 0)
        return Harness(requests, bodies, client, usage)
    }

    @Test
    fun solicitudLlevaModeloMaxTokensToolsYAuth() = runTest {
        val h = harness { HttpStatusCode.OK to okBody }
        h.client.complete(msgs, listOf(tool))
        assertEquals(1, h.requests.size)
        val req = h.requests[0]
        assertEquals("Bearer sk-test", req.headers[HttpHeaders.Authorization])
        assertTrue(req.url.toString().endsWith("/chat/completions"))
        val body = Json.parseToJsonElement(h.bodies[0]).jsonObject
        assertEquals("gpt-4o-mini", body["model"]!!.jsonPrimitive.content)
        assertEquals(300, body["max_tokens"]!!.jsonPrimitive.int)
        assertEquals("auto", body["tool_choice"]!!.jsonPrimitive.content)
        assertEquals("crear_evento", body["tools"]!!.jsonArray[0].jsonObject["function"]!!.jsonObject["name"]!!.jsonPrimitive.content)
        assertEquals(2, body["messages"]!!.jsonArray.size)
    }

    @Test
    fun sinToolsNoEnviaToolsNiToolChoice() = runTest {
        val h = harness { HttpStatusCode.OK to okBody }
        h.client.complete(msgs, emptyList())
        val body = Json.parseToJsonElement(h.bodies[0]).jsonObject
        assertTrue("tools" !in body)
        assertTrue("tool_choice" !in body)
    }

    @Test
    fun parseaToolCallsYRegistraUso() = runTest {
        val h = harness { HttpStatusCode.OK to okBody }
        val reply = h.client.complete(msgs, listOf(tool))
        val call = reply.message.toolCalls!!.single()
        assertEquals("call_1", call.id)
        assertEquals("crear_evento", call.function.name)
        assertEquals("""{"titulo":"A"}""", call.function.arguments)
        assertEquals(listOf(FakeUsageStore.Rec("gpt-4o-mini", 100, 20)), h.usage.records)
        assertEquals(120, reply.usage!!.totalTokens)
    }

    @Test
    fun error500LuegoOkHaceExactamenteDosSolicitudes() = runTest {
        val h = harness { n -> if (n == 1) HttpStatusCode.InternalServerError to "{}" else HttpStatusCode.OK to okBody }
        val reply = h.client.complete(msgs, listOf(tool))
        assertEquals(2, h.requests.size)
        assertEquals("call_1", reply.message.toolCalls!!.single().id)
    }

    @Test
    fun error429LuegoOkReintentaUnaVez() = runTest {
        val h = harness { n -> if (n == 1) HttpStatusCode.TooManyRequests to "{}" else HttpStatusCode.OK to okBody }
        h.client.complete(msgs, listOf(tool))
        assertEquals(2, h.requests.size)
    }

    @Test
    fun error500DosVecesLanzaYNoReintentaMas() = runTest {
        val h = harness { HttpStatusCode.InternalServerError to "{}" }
        try {
            h.client.complete(msgs, listOf(tool))
            fail("debía lanzar")
        } catch (e: LlmException) {
            assertTrue(e.userMessage.contains("no está disponible"))
        }
        assertEquals(2, h.requests.size)
        assertTrue(h.usage.records.isEmpty())
    }

    @Test
    fun error401LanzaMensajeDeClaveSinReintento() = runTest {
        val h = harness { HttpStatusCode.Unauthorized to """{"error":{"message":"bad key"}}""" }
        try {
            h.client.complete(msgs, listOf(tool))
            fail("debía lanzar")
        } catch (e: LlmException) {
            assertTrue(e.userMessage.contains("clave"))
        }
        assertEquals(1, h.requests.size)
    }

    @Test
    fun claveExpiradaLoDiceSinReintento() = runTest {
        val h = harness { HttpStatusCode.Unauthorized to """{"error":{"message":"expired","code":"expired_secret_key"}}""" }
        try {
            h.client.complete(msgs, listOf(tool))
            fail("debía lanzar")
        } catch (e: LlmException) {
            assertTrue(e.userMessage.contains("expiró"))
        }
        assertEquals(1, h.requests.size)
    }

    @Test
    fun otroErrorIncluyeDetalle() = runTest {
        val h = harness { HttpStatusCode.BadRequest to """{"error":{"message":"modelo raro"}}""" }
        try {
            h.client.complete(msgs, listOf(tool))
            fail("debía lanzar")
        } catch (e: LlmException) {
            assertTrue(e.userMessage.contains("400"))
            assertTrue(e.userMessage.contains("modelo raro"))
        }
        assertEquals(1, h.requests.size)
    }

    @Test
    fun presupuestoExcedidoLanzaSinHacerSolicitudes() = runTest {
        val h = harness(usage = FakeUsageStore(spent = 2.0), budgetLimit = 1.0) { HttpStatusCode.OK to okBody }
        try {
            h.client.complete(msgs, listOf(tool))
            fail("debía lanzar")
        } catch (e: LlmException) {
            assertTrue(e.userMessage.contains("tope"))
        }
        assertEquals(0, h.requests.size)
    }

    @Test
    fun respuestaSinChoicesLanza() = runTest {
        val h = harness { HttpStatusCode.OK to """{"choices":[]}""" }
        try {
            h.client.complete(msgs, listOf(tool))
            fail("debía lanzar")
        } catch (e: LlmException) {
            assertTrue(e.userMessage.contains("ninguna respuesta"))
        }
    }
}
