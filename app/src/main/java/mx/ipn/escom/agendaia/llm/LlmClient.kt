package mx.ipn.escom.agendaia.llm

import mx.ipn.escom.agendaia.llm.dto.ChatMessage
import mx.ipn.escom.agendaia.llm.dto.ToolDef
import mx.ipn.escom.agendaia.llm.dto.Usage

/** Abstracción del modelo: permite cambiar OpenAI por el simulado (y por fakes en las pruebas). */
interface LlmClient {
    /** Envía la conversación y las herramientas disponibles; devuelve el mensaje del asistente. */
    suspend fun complete(messages: List<ChatMessage>, tools: List<ToolDef>): LlmReply
}

data class LlmReply(val message: ChatMessage, val usage: Usage?)

/** Error con un mensaje listo para mostrarse al usuario. */
class LlmException(val userMessage: String, cause: Throwable? = null) : Exception(userMessage, cause)
