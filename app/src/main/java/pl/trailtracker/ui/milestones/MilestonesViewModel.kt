package pl.trailtracker.ui.milestones

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.trailtracker.AppContainer
import pl.trailtracker.data.db.HikeEntity
import pl.trailtracker.data.db.MilestoneEntity
import pl.trailtracker.data.db.TrailEntity

data class MilestonesUiState(
    val trail: TrailEntity? = null,
    val milestones: List<MilestoneEntity> = emptyList(),
    val activeHike: HikeEntity? = null,
) {
    val unlocked get() = milestones.count { it.unlockedAt != null }
    val nextId get() = milestones.firstOrNull { it.unlockedAt == null }?.id
    val hikeOnThisTrail get() = activeHike?.trailId == trail?.id && activeHike != null
}

class MilestonesViewModel(savedState: SavedStateHandle, private val container: AppContainer) : ViewModel() {
    private val trailId: Long = checkNotNull(savedState["trailId"])

    val uiState: StateFlow<MilestonesUiState> = combine(
        container.trailRepository.trail(trailId),
        container.trailRepository.milestones(trailId),
        container.hikeRepository.activeHike(),
    ) { t, m, h -> MilestonesUiState(t, m, h) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MilestonesUiState())

    fun startHike() {
        viewModelScope.launch { container.hikeTracker.startHike(trailId) }
    }
}
