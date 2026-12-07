package pl.trailtracker.ui.hike

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.trailtracker.AppContainer
import pl.trailtracker.data.db.HikeEntity
import pl.trailtracker.data.db.MilestoneEntity
import pl.trailtracker.data.db.SettingsEntity
import pl.trailtracker.data.db.TrailEntity

data class ActiveHikeUiState(
    val loading: Boolean = true,
    val hike: HikeEntity? = null,
    val trail: TrailEntity? = null,
    val milestones: List<MilestoneEntity> = emptyList(),
    val settings: SettingsEntity = SettingsEntity(),
) {
    val progress: Float
        get() = if (trail == null || hike == null || trail.lengthKm == 0.0) 0f
        else (hike.progressKm / trail.lengthKm).toFloat().coerceIn(0f, 1f)
    val next: MilestoneEntity? get() = milestones.firstOrNull { it.unlockedAt == null }

    /** Tempo w km/h liczone z dystansu i czasu marszu. */
    val paceKmh: Double
        get() = hike?.let { if (it.movingTimeSec > 0) it.distanceKm / (it.movingTimeSec / 3600.0) else 0.0 } ?: 0.0
}

@OptIn(ExperimentalCoroutinesApi::class)
class ActiveHikeViewModel(private val container: AppContainer) : ViewModel() {

    private val hikeFlow = container.hikeRepository.activeHike()
    private val settingsFlow = container.settingsRepository.settings

    val uiState: StateFlow<ActiveHikeUiState> = combine(
        hikeFlow,
        settingsFlow,
        combine(hikeFlow, settingsFlow) { h, s -> h?.trailId ?: s.selectedTrailId }
            .flatMapLatest { container.trailRepository.trail(it) },
        combine(hikeFlow, settingsFlow) { h, s -> h?.trailId ?: s.selectedTrailId }
            .flatMapLatest { id -> if (id == 0L) flowOf(emptyList()) else container.trailRepository.milestones(id) },
    ) { hike, settings, trail, milestones ->
        ActiveHikeUiState(false, hike, trail, milestones, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActiveHikeUiState())

    val events = container.hikeTracker.events

    fun startHike() {
        val trailId = uiState.value.trail?.id ?: return
        viewModelScope.launch { container.hikeTracker.startHike(trailId) }
    }

    fun togglePause() = viewModelScope.launch { container.hikeTracker.togglePause() }

    fun finish() = viewModelScope.launch { container.hikeTracker.finishHike() }

    fun setSimSpeed(speed: Int) = viewModelScope.launch {
        container.settingsRepository.update { it.copy(simSpeed = speed) }
    }
}
