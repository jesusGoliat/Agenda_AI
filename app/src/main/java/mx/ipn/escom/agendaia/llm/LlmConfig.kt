package mx.ipn.escom.agendaia.llm

import mx.ipn.escom.agendaia.BuildConfig

/**
 * Configuración del modelo. Los valores vienen de `.env` → Gradle → BuildConfig.
 * La clave nunca se escribe en el código ni en el repositorio.
 */
data class LlmConfig(
    val apiKey: String,
    val model: String,
    val maxTokens: Int,
    val budgetUsd: Double,
    val mock: Boolean,
    val baseUrl: String = "https://api.openai.com/v1",
) {
    init {
        require(model in ALLOWED_MODELS) { "Modelo no permitido: $model. Solo se acepta $ALLOWED_MODELS." }
        require(maxTokens in 50..800) { "max_tokens fuera de rango: $maxTokens" }
        require(mock || apiKey.isNotBlank()) { "Falta OPENAI_API_KEY en .env (o usa LLM_MOCK=true)." }
    }

    companion object {
        /** El presupuesto del proyecto solo contempla gpt-4o-mini. */
        val ALLOWED_MODELS = setOf("gpt-4o-mini")

        fun fromBuildConfig() = LlmConfig(
            apiKey = BuildConfig.OPENAI_API_KEY,
            model = BuildConfig.OPENAI_MODEL,
            maxTokens = BuildConfig.OPENAI_MAX_TOKENS,
            budgetUsd = BuildConfig.OPENAI_BUDGET_USD,
            mock = BuildConfig.LLM_MOCK,
        )
    }
}

/**
 * Precios de gpt-4o-mini en USD por millón de tokens.
 * Verificar en https://openai.com/api/pricing antes de cada demo; si cambian, actualizar aquí.
 */
object Pricing {
    const val INPUT_PER_MILLION = 0.15
    const val OUTPUT_PER_MILLION = 0.60

    fun costUsd(promptTokens: Int, completionTokens: Int): Double =
        promptTokens * INPUT_PER_MILLION / 1_000_000.0 + completionTokens * OUTPUT_PER_MILLION / 1_000_000.0
}
