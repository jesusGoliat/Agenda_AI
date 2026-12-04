package mx.ipn.escom.agendaia.llm

import mx.ipn.escom.agendaia.llm.usage.UsageStore

/**
 * Tope de gasto por instalación. Antes de cada solicitud revisa el costo acumulado
 * registrado; si ya alcanzó [limitUsd], bloquea la llamada.
 */
class BudgetGuard(private val store: UsageStore, private val limitUsd: Double) {
    suspend fun ensureAvailable() {
        val spent = store.totals().costUsd
        if (spent >= limitUsd) {
            throw LlmException(
                "Se alcanzó el tope de gasto de IA de esta instalación (%.4f de %.2f USD). Sube OPENAI_BUDGET_USD en .env si es necesario."
                    .format(java.util.Locale.US, spent, limitUsd),
            )
        }
    }
}
