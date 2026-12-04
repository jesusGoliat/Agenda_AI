package mx.ipn.escom.agendaia.core.permissions

import org.junit.Assert.assertEquals
import org.junit.Test

class AppPermissionsTest {
    @Test fun grupos_de_permisos() {
        assertEquals(listOf("android.permission.READ_CALENDAR", "android.permission.WRITE_CALENDAR"), AppPermissions.calendar)
        assertEquals(listOf("android.permission.RECORD_AUDIO"), AppPermissions.microphone)
    }
}
