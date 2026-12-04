package mx.ipn.escom.agendaia.notes

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Nota guardada. [category] es el label de Category (texto) para no depender del orden del enum. */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Dao
interface NoteDao {
    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    /** LIKE de SQLite no distingue mayúsculas en ASCII; es suficiente para la búsqueda del agente. */
    @Query(
        "SELECT * FROM notes WHERE title LIKE '%' || :text || '%' OR content LIKE '%' || :text || '%' " +
            "ORDER BY updatedAt DESC"
    )
    suspend fun search(text: String): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): NoteEntity?
}
