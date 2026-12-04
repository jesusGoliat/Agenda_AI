package mx.ipn.escom.agendaia.llm

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import mx.ipn.escom.agendaia.llm.dto.ChatMessage
import mx.ipn.escom.agendaia.llm.dto.ChatRequest
import mx.ipn.escom.agendaia.llm.dto.ChatResponse
import mx.ipn.escom.agendaia.llm.dto.ErrorResponse
import mx.ipn.escom.agendaia.llm.dto.ToolDef
import mx.ipn.escom.agendaia.llm.usage.UsageStore
import java.io.IOException

/**
 * Cliente de OpenAI Chat Completions con Ktor (motor OkHttp).
 *
 * Controles de costo (requisito del proyecto):
 * - modelo fijo validado en [LlmConfig] y `max_tokens` en cada solicitud;
 * - [BudgetGuard] antes de cada llamada;
 * - consumo registrado en [UsageStore] después de cada respuesta;
 * - **como máximo un reintento**, solo ante 429 o 5xx, tras [retryDelayMs].
 */
class OpenAiClient(
    private val config: LlmConfig,
    private val usage: UsageStore,
    private val budget: BudgetGuard,
    engine: HttpClientEngine = OkHttp.create(),
    private val retryDelayMs: Long = 2_000,
) : LlmClient {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    private val http = HttpClient(engine) {
        expectSuccess = false
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 10_000
        }
    }

    override suspend fun complete(messages: List<ChatMessage>, tools: List<ToolDef>): LlmReply {
        budget.ensureAvailable()
        val request = ChatRequest(
            model = config.model,
            messages = messages,
            tools = tools.ifEmpty { null },
            toolChoice = if (tools.isEmpty()) null else "auto",
            maxTokens = config.maxTokens,
        )

        var response = send(request)
        if (response.status.value == 429 || response.status.value >= 500) {
            delay(retryDelayMs) // un solo reintento, nunca en bucle
            response = send(request)
        }

        if (!response.status.isSuccess()) throw LlmException(errorMessage(response))

        val body = try {
            response.body<ChatResponse>()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            throw LlmException("La respuesta del modelo no tiene el formato esperado.", e)
        }
        body.usage?.let { usage.record(config.model, it.promptTokens, it.completionTokens) }
        val message = body.choices.firstOrNull()?.message
            ?: throw LlmException("El modelo no devolvió ninguna respuesta.")
        return LlmReply(message, body.usage)
    }

    private suspend fun send(request: ChatRequest): HttpResponse = try {
        http.post("${config.baseUrl}/chat/completions") {
            bearerAuth(config.apiKey)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        throw LlmException("Sin conexión con el servicio de IA. Revisa tu internet e inténtalo de nuevo.", e)
    } catch (e: Exception) {
        throw LlmException("No se pudo contactar al servicio de IA (${e::class.simpleName}).", e)
    }

    private suspend fun errorMessage(response: HttpResponse): String {
        val error = runCatching { json.decodeFromString(ErrorResponse.serializer(), response.bodyAsText()).error }
            .getOrNull()
        val detail = error?.message
        return when (response.status.value) {
            401 -> if (error?.code == "expired_secret_key") {
                "La clave de OpenAI expiró. Genera una nueva en platform.openai.com y actualiza .env."
            } else {
                "La clave de OpenAI no es válida. Revisa OPENAI_API_KEY (u OPENAI_TOKEN) en .env."
            }
            429 -> "Se excedió el límite de uso o de saldo de OpenAI. Intenta más tarde."
            in 500..599 -> "El servicio de OpenAI no está disponible en este momento."
            else -> "Error ${response.status.value} del servicio de IA" + (detail?.let { ": $it" } ?: ".")
        }
    }
}
