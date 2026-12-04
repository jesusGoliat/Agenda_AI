package mx.ipn.escom.agendaia.notes

import kotlinx.coroutines.flow.Flow
import mx.ipn.escom.agendaia.core.ui.Category

/**
 * Reglas de negocio de las notas. Valida aquí (y no en la UI) para que la pantalla
 * y las herramientas del agente compartan exactamente las mismas restricciones.
 * Las validaciones lanzan [IllegalArgumentException] con mensaje listo para mostrar.
 */
class NoteRepository(
    private val dao: NoteDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    companion object {
        const val MAX_TITLE = 120
        const val MAX_CONTENT = 4000
    }

    private fun validate(title: String, content: String) {
        require(title.isNotBlank() || content.isNotBlank()) { "La nota necesita un título o contenido." }
        require(title.length <= MAX_TITLE) { "El título no puede pasar de $MAX_TITLE caracteres." }
        require(content.length <= MAX_CONTENT) { "El contenido no puede pasar de $MAX_CONTENT caracteres." }
    }

    suspend fun add(title: String, content: String, category: String): Long {
        val t = title.trim()
        val c = content.trim()
        validate(t, c)
        val now = clock()
        return dao.insert(NoteEntity(title = t, content = c, category = Category.fromLabel(category).label, createdAt = now, updatedAt = now))
    }

    /** Conserva id y fecha de creación; solo cambia [NoteEntity.updatedAt]. */
    suspend fun update(note: NoteEntity, title: String, content: String, category: String) {
        val t = title.trim()
        val c = content.trim()
        validate(t, c)
        dao.update(note.copy(title = t, content = c, category = Category.fromLabel(category).label, updatedAt = clock()))
    }

    suspend fun delete(note: NoteEntity) = dao.delete(note)

    suspend fun byId(id: Long): NoteEntity? = dao.getById(id)

    fun observe(): Flow<List<NoteEntity>> = dao.observeAll()

    suspend fun search(text: String): List<NoteEntity> = dao.search(text.trim())
}
