package mx.ipn.escom.agendaia.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Ajustes persistentes de la app (diapositivas 7 y 9). */
data class AppSettings(
    /** «Confirmaciones»: preguntar antes de ejecutar herramientas que modifican. */
    val confirmations: Boolean = true,
    val darkMode: Boolean = false,
    /** Interruptores por función (capa 2 de permisos). */
    val calendarEnabled: Boolean = true,
    val microphoneEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    /** Leer en voz alta las respuestas del agente (TextToSpeech). */
    val speakResponses: Boolean = false,
    val userName: String = "",
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ajustes")

/** Guarda [AppSettings] en DataStore (Preferences). */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val confirmations = booleanPreferencesKey("confirmaciones")
        val darkMode = booleanPreferencesKey("modo_oscuro")
        val calendar = booleanPreferencesKey("funcion_calendario")
        val microphone = booleanPreferencesKey("funcion_microfono")
        val notifications = booleanPreferencesKey("funcion_notificaciones")
        val speak = booleanPreferencesKey("leer_respuestas")
        val userName = stringPreferencesKey("nombre_usuario")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        val d = AppSettings()
        AppSettings(
            confirmations = p[Keys.confirmations] ?: d.confirmations,
            darkMode = p[Keys.darkMode] ?: d.darkMode,
            calendarEnabled = p[Keys.calendar] ?: d.calendarEnabled,
            microphoneEnabled = p[Keys.microphone] ?: d.microphoneEnabled,
            notificationsEnabled = p[Keys.notifications] ?: d.notificationsEnabled,
            speakResponses = p[Keys.speak] ?: d.speakResponses,
            userName = p[Keys.userName] ?: d.userName,
        )
    }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setConfirmations(value: Boolean) = set(Keys.confirmations, value)
    suspend fun setDarkMode(value: Boolean) = set(Keys.darkMode, value)
    suspend fun setCalendarEnabled(value: Boolean) = set(Keys.calendar, value)
    suspend fun setMicrophoneEnabled(value: Boolean) = set(Keys.microphone, value)
    suspend fun setNotificationsEnabled(value: Boolean) = set(Keys.notifications, value)
    suspend fun setSpeakResponses(value: Boolean) = set(Keys.speak, value)
    suspend fun setUserName(value: String) {
        context.dataStore.edit { it[Keys.userName] = value.trim().take(40) }
    }

    private suspend fun set(key: Preferences.Key<Boolean>, value: Boolean) {
        context.dataStore.edit { it[key] = value }
    }
}
