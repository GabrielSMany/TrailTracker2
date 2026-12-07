package pl.trailtracker.ui.memories

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.trailtracker.AppContainer
import pl.trailtracker.data.db.MemoryEntity
import pl.trailtracker.data.db.MemoryType

enum class MemoryFilter(val label: String, val type: MemoryType?) {
    ALL("Wszystkie", null), VIDEO("Wideo", MemoryType.VIDEO), PHOTO("Zdjęcia", MemoryType.PHOTO), AUDIO("Audio", MemoryType.AUDIO)
}

data class MemoriesUiState(
    val items: List<MemoryEntity> = emptyList(),
    val selected: MemoryEntity? = null,
    val filter: MemoryFilter = MemoryFilter.ALL,
)

class MemoriesViewModel(savedState: SavedStateHandle, private val container: AppContainer) : ViewModel() {
    private val filter = MutableStateFlow(MemoryFilter.ALL)
    private val selectedId = MutableStateFlow(savedState.get<Long>("memoryId")?.takeIf { it > 0 })

    val uiState: StateFlow<MemoriesUiState> = combine(
        container.memoryRepository.all(), filter, selectedId,
    ) { all, f, sel ->
        val items = f.type?.let { t -> all.filter { it.type == t } } ?: all
        // domyślnie pokazujemy film (jak w mockupie), potem najnowsze wspomnienie
        val selected = all.firstOrNull { it.id == sel }
            ?: items.firstOrNull { it.type == MemoryType.VIDEO }
            ?: items.firstOrNull()
        MemoriesUiState(items, selected, f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MemoriesUiState())

    fun select(m: MemoryEntity) { selectedId.value = m.id }
    fun setFilter(f: MemoryFilter) { filter.value = f; selectedId.value = null }

    fun delete(m: MemoryEntity) {
        if (selectedId.value == m.id) selectedId.value = null
        viewModelScope.launch { container.memoryRepository.delete(m) }
    }

    fun rename(m: MemoryEntity, title: String) {
        viewModelScope.launch { container.memoryRepository.update(m.copy(title = title)) }
    }

    fun imageModel(m: MemoryEntity) = container.mediaStorage.imageModel(m)
    fun playableUri(m: MemoryEntity) = container.mediaStorage.playableUri(m.uri)
}
