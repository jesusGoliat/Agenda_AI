package mx.ipn.escom.agendaia.tools

import mx.ipn.escom.agendaia.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ToolRegistryTest {
    private val all = { _: String -> true }
    private val none = { _: String -> false }

    @Test
    fun nombresRepetidosLanzanExcepcion() {
        try {
            ToolRegistry(listOf(FakeTool("a"), FakeTool("a")))
            fail("debía lanzar")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("a"))
        }
    }

    @Test
    fun findEncuentraPorNombre() {
        val r = ToolRegistry(listOf(FakeTool("a"), FakeTool("b")))
        assertEquals("b", r.find("b")?.name)
        assertNull(r.find("zzz"))
    }

    @Test
    fun availableFiltraPorFeature() {
        val r = ToolRegistry(listOf(FakeTool("cal", feature = Feature.CALENDAR), FakeTool("libre")))
        val names = r.available(AppSettings(calendarEnabled = false), all).map { it.name }
        assertEquals(listOf("libre"), names)
        assertEquals(listOf("cal", "libre"), r.available(AppSettings(), all).map { it.name })
    }

    @Test
    fun availableFiltraPorFeatureMicrofonoYNotificaciones() {
        val r = ToolRegistry(
            listOf(FakeTool("mic", feature = Feature.MICROPHONE), FakeTool("not", feature = Feature.NOTIFICATIONS)),
        )
        assertEquals(listOf("not"), r.available(AppSettings(microphoneEnabled = false), all).map { it.name })
        assertEquals(listOf("mic"), r.available(AppSettings(notificationsEnabled = false), all).map { it.name })
    }

    @Test
    fun availableFiltraPorPermisos() {
        val r = ToolRegistry(
            listOf(
                FakeTool("a", androidPermissions = listOf("android.permission.WRITE_CALENDAR")),
                FakeTool("b"),
            ),
        )
        assertEquals(listOf("b"), r.available(AppSettings(), none).map { it.name })
        assertEquals(listOf("a", "b"), r.available(AppSettings(), all).map { it.name })
        val soloOtro = { p: String -> p == "otro" }
        assertEquals(listOf("b"), r.available(AppSettings(), soloOtro).map { it.name })
    }

    @Test
    fun requiereTodosLosPermisos() {
        val t = FakeTool("a", androidPermissions = listOf("x.P1", "x.P2"))
        assertTrue(ToolGate.isAllowed(t, AppSettings(), all))
        assertTrue(!ToolGate.isAllowed(t, AppSettings(), { it == "x.P1" }))
    }

    @Test
    fun blockedReasonNullSiDisponible() {
        assertNull(ToolGate.blockedReason(FakeTool("a"), AppSettings(), all))
    }

    @Test
    fun blockedReasonPorFeature() {
        val reason = ToolGate.blockedReason(FakeTool("a", feature = Feature.CALENDAR), AppSettings(calendarEnabled = false), all)
        assertNotNull(reason)
        assertTrue(reason!!.contains("desactivada"))
        assertTrue(reason.contains("Calendario"))
    }

    @Test
    fun blockedReasonPorPermisoMencionaElPermiso() {
        val t = FakeTool("a", androidPermissions = listOf("android.permission.WRITE_CALENDAR"))
        val reason = ToolGate.blockedReason(t, AppSettings(), none)
        assertNotNull(reason)
        assertTrue(reason!!.contains("WRITE_CALENDAR"))
    }

    @Test
    fun featureTienePrioridadSobrePermiso() {
        val t = FakeTool("a", feature = Feature.CALENDAR, androidPermissions = listOf("p.X"))
        assertTrue(ToolGate.blockedReason(t, AppSettings(calendarEnabled = false), none)!!.contains("desactivada"))
    }
}
