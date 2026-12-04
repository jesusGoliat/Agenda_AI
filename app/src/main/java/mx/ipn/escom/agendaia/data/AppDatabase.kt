package mx.ipn.escom.agendaia.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import mx.ipn.escom.agendaia.history.AgentRunEntity
import mx.ipn.escom.agendaia.history.AgentStepEntity
import mx.ipn.escom.agendaia.history.HistoryDao
import mx.ipn.escom.agendaia.llm.usage.UsageDao
import mx.ipn.escom.agendaia.llm.usage.UsageEntity
import mx.ipn.escom.agendaia.notes.NoteDao
import mx.ipn.escom.agendaia.notes.NoteEntity

/**
 * Única base de datos Room de la app (notas, historial del agente y consumo de IA).
 *
 * Versión 2: el PR del agente agregó la tabla de consumo de IA ([UsageEntity]).
 * Se usa fallbackToDestructiveMigration (proyecto escolar, sin datos críticos).
 */
@Database(
    entities = [NoteEntity::class, AgentRunEntity::class, AgentStepEntity::class, UsageEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun historyDao(): HistoryDao
    abstract fun usageDao(): UsageDao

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
