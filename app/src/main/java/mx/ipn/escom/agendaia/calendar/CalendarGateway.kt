package mx.ipn.escom.agendaia.calendar

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.CalendarContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mx.ipn.escom.agendaia.core.ui.Category
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Evento leído del calendario del teléfono. */
data class CalendarEvent(
    val id: Long,
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val location: String? = null,
    val description: String? = null,
)

/** Datos para crear un evento. */
data class NewEvent(
    val title: String,
    val start: LocalDateTime,
    val durationMinutes: Int,
    val description: String,
    val category: Category,
)

/**
 * Acceso al calendario detrás de una interfaz pequeña: así las herramientas y la
 * pantalla se prueban en la JVM con un fake, sin CalendarContract.
 */
interface CalendarGateway {
    /** Eventos que ocurren en [from, to), ordenados por inicio (máximo 50). */
    suspend fun events(from: LocalDateTime, to: LocalDateTime): List<CalendarEvent>

    /** Inserta el evento y devuelve su id. Lanza excepción si no es posible. */
    suspend fun insert(event: NewEvent): Long

    /** Título del evento activo, o null si ya no existe. */
    suspend fun eventTitle(eventId: Long): String?

    /** Elimina el evento por ID; las series comparten un ID entre sus apariciones. */
    suspend fun delete(eventId: Long): Boolean
}

/** Implementación real con CalendarContract (tabla Instances para expandir recurrencias). */
class AndroidCalendarGateway(context: Context) : CalendarGateway {
    private val resolver = context.applicationContext.contentResolver
    private val zone: ZoneId get() = ZoneId.systemDefault()

    override suspend fun events(from: LocalDateTime, to: LocalDateTime): List<CalendarEvent> =
        withContext(Dispatchers.IO) {
            val beginMs = from.atZone(zone).toInstant().toEpochMilli()
            val endMs = to.atZone(zone).toInstant().toEpochMilli()
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, beginMs)
            ContentUris.appendId(builder, endMs)
            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.DESCRIPTION,
                CalendarContract.Instances.ALL_DAY,
            )
            val result = mutableListOf<CalendarEvent>()
            resolver.query(
                builder.build(), projection, null, null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext() && result.size < 50) {
                    // Los eventos de todo el día vienen en UTC; se leen en UTC para no correr el día.
                    val zoneOfEvent = if (c.getInt(6) == 1) ZoneOffset.UTC else zone
                    result += CalendarEvent(
                        id = c.getLong(0),
                        title = c.getString(1).orEmpty(),
                        start = Instant.ofEpochMilli(c.getLong(2)).atZone(zoneOfEvent).toLocalDateTime(),
                        end = Instant.ofEpochMilli(c.getLong(3)).atZone(zoneOfEvent).toLocalDateTime(),
                        location = c.getString(4)?.takeIf { it.isNotBlank() },
                        description = c.getString(5)?.takeIf { it.isNotBlank() },
                    )
                }
            }
            result
        }

    override suspend fun insert(event: NewEvent): Long = withContext(Dispatchers.IO) {
        val calendarId = writableCalendarId() ?: createLocalCalendar()
        val startMs = event.start.atZone(zone).toInstant().toEpochMilli()
        val endMs = startMs + event.durationMinutes * 60_000L
        val description = buildString {
            append("Categoría: ${event.category.label}")
            if (event.description.isNotBlank()) append("\n").append(event.description.trim())
        }
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, event.title)
            put(CalendarContract.Events.DESCRIPTION, description)
            put(CalendarContract.Events.DTSTART, startMs)
            put(CalendarContract.Events.DTEND, endMs)
            put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
        }
        val uri = resolver.insert(CalendarContract.Events.CONTENT_URI, values)
            ?: throw IllegalStateException("El calendario rechazó el evento")
        ContentUris.parseId(uri)
    }

    override suspend fun eventTitle(eventId: Long): String? = withContext(Dispatchers.IO) {
        activeEventTitle(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId))
    }

    override suspend fun delete(eventId: Long): Boolean = withContext(Dispatchers.IO) {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        if (activeEventTitle(uri) == null) return@withContext false
        resolver.delete(uri, null, null) > 0
    }

    private fun activeEventTitle(uri: Uri): String? = resolver.query(
        uri, arrayOf(CalendarContract.Events.TITLE), "${CalendarContract.Events.DELETED} = 0", null, null,
    )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else null
    }

    /** Calendario visible con permiso de escritura; prefiere el principal. */
    private fun writableCalendarId(): Long? {
        val projection = arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.IS_PRIMARY)
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1 AND " +
            "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR}"
        var first: Long? = null
        resolver.query(CalendarContract.Calendars.CONTENT_URI, projection, selection, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                if (c.getInt(1) == 1) return id
                if (first == null) first = id
            }
        }
        return first
    }

    /** Sin calendarios escribibles (p. ej. emulador sin cuenta) se crea uno local. */
    private fun createLocalCalendar(): Long {
        val account = "Agenda IA"
        val values = ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, account)
            put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(CalendarContract.Calendars.NAME, account)
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, account)
            put(CalendarContract.Calendars.CALENDAR_COLOR, 0xFF3F51B5.toInt())
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, account)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, zone.id)
        }
        val syncUri: Uri = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            .build()
        val uri = resolver.insert(syncUri, values)
            ?: throw IllegalStateException("No se pudo crear el calendario local")
        return ContentUris.parseId(uri)
    }
}
