package mx.ipn.escom.agendaia.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.ipn.escom.agendaia.core.ui.Category

data class NotesUiState(
    val notes: List<NoteEntity> = emptyList(),
    val total: Int = 0,
    val query: String = "",
    val category: Category? = null,
)

/** Combina la lista de Room con búsqueda y filtro; la UI solo observa un StateFlow. */
class NotesViewModel(private val repo: NoteRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<Category?>(null)

    val state: StateFlow<NotesUiState> = combine(repo.observe(), query, category) { all, q, cat ->
        val filtered = all.filter { n ->
            (cat == null || n.category.equals(cat.label, ignoreCase = true)) &&
                (q.isBlank() || n.title.contains(q, ignoreCase = true) || n.content.contains(q, ignoreCase = true))
        }
        NotesUiState(filtered, all.size, q, cat)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesUiState())

    fun setQuery(text: String) = query.update { text }
    fun setCategory(c: Category?) = category.update { c }
    fun delete(note: NoteEntity) {
        viewModelScope.launch { repo.delete(note) }
    }
}
