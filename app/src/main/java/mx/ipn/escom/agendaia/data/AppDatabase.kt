package mx.ipn.escom.agendaia.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import mx.ipn.escom.agendaia.history.AgentRunEntity
import mx.ipn.escom.agendaia.history.AgentStepEntity
import mx.ipn.escom.agendaia.history.HistoryDao
import mx.ipn.escom.agendaia.notes.NoteDao
import mx.ipn.escom.agendaia.notes.NoteEntity

/**
 * Única base de datos Room de la app (notas e historial del agente).
 *
 * Nota de equipo: otro PR agregará una entidad de consumo de IA y subirá la versión;
 * por eso se usa fallbackToDestructiveMigration (proyecto escolar, sin datos críticos).
 */
@Database(
    entities = [NoteEntity::class, AgentRunEntity::class, AgentStepEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        /** Singleton: varias instancias de Room sobre el mismo archivo causarían bloqueos. */
        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "agenda_ia.db")
                .fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }
    }
}
