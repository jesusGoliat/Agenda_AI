package mx.ipn.escom.agendaia.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(private val repo: HistoryRepository) : ViewModel() {
    /** `null` mientras carga, para no mostrar el estado vacío por un instante. */
    val runs: StateFlow<List<RunWithSteps>?> =
        repo.observeRuns().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun clear() {
        viewModelScope.launch { repo.clear() }
    }
}
