package mx.ipn.escom.agendaia.llm

import kotlinx.coroutines.test.runTest
import mx.ipn.escom.agendaia.llm.usage.UsageTotals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CostControlsTest {
    private fun cfg(
        apiKey: String = "k",
        model: String = "gpt-4o-mini",
        maxTokens: Int = 300,
        mock: Boolean = false,
    ) = LlmConfig(apiKey, model, maxTokens, 1.0, mock)

    @Test
    fun pricingUnMillonEntrada() = assertEquals(0.15, Pricing.costUsd(1_000_000, 0), 1e-9)

    @Test
    fun pricingUnMillonSalida() = assertEquals(0.60, Pricing.costUsd(0, 1_000_000), 1e-9)

    @Test
    fun pricingCombinado() = assertEquals(0.75, Pricing.costUsd(1_000_000, 1_000_000), 1e-9)

    @Test
    fun pricingCero() = assertEquals(0.0, Pricing.costUsd(0, 0), 0.0)

    @Test(expected = IllegalArgumentException::class)
    fun rechazaModeloGpt4o() { cfg(model = "gpt-4o") }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaMaxTokensBajo() { cfg(maxTokens = 49) }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaMaxTokensAlto() { cfg(maxTokens = 801) }

    @Test
    fun aceptaLimitesDeMaxTokens() {
        cfg(maxTokens = 50)
        cfg(maxTokens = 800)
    }

    @Test(expected = IllegalArgumentException::class)
    fun exigeApiKeySiNoEsMock() { cfg(apiKey = "  ", mock = false) }

    @Test
    fun noExigeApiKeyEnMock() { cfg(apiKey = "", mock = true) }

    private class Store(private val spent: Double) : mx.ipn.escom.agendaia.llm.usage.UsageStore {
        override suspend fun record(model: String, promptTokens: Int, completionTokens: Int) {}
        override suspend fun totals() = UsageTotals(costUsd = spent)
        override fun observeTotals() = kotlinx.coroutines.flow.flowOf(UsageTotals(costUsd = spent))
    }

    @Test
    fun budgetGuardPermiteBajoElLimite() = runTest {
        BudgetGuard(Store(0.5), 1.0).ensureAvailable()
    }

    @Test
    fun budgetGuardBloqueaAlLlegarAlLimite() = runTest {
        try {
            BudgetGuard(Store(1.0), 1.0).ensureAvailable()
            fail("debía lanzar")
        } catch (e: LlmException) {
            assertTrue(e.userMessage.contains("tope"))
        }
    }
}
