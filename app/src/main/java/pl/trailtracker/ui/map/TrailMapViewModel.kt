package pl.trailtracker.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.trailtracker.AppContainer
import pl.trailtracker.data.db.HikeEntity
import pl.trailtracker.data.db.MilestoneEntity
import pl.trailtracker.data.db.SettingsEntity
import pl.trailtracker.data.db.TrailEntity
import pl.trailtracker.util.Geo
import pl.trailtracker.util.GeoPoint

data class TrailMapUiState(
    val trail: TrailEntity? = null,
    val milestones: List<MilestoneEntity> = emptyList(),
    val hike: HikeEntity? = null,
    val settings: SettingsEntity = SettingsEntity(),
    val myLocation: GeoPoint? = null,
) {
    val hikeOnThisTrail: Boolean get() = hike != null && hike.trailId == trail?.id
    val nextMilestone: MilestoneEntity? get() = milestones.firstOrNull { it.unlockedAt == null }
    val unlockedCount: Int get() = milestones.count { it.unlockedAt != null }

    /** Dystans do następnego kamienia: po trasie (aktywna wędrówka) albo w linii prostej. */
    val distanceToNextKm: Double?
        get() {
            val next = nextMilestone ?: return null
            if (hikeOnThisTrail) return (next.km - (hike?.progressKm ?: 0.0)).coerceAtLeast(0.0)
            val me = myLocation ?: return null
            return Geo.distanceM(me.lat, me.lon, next.lat, next.lon) / 1000.0
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TrailMapViewModel(private val container: AppContainer) : ViewModel() {

    private val settingsFlow = container.settingsRepository.settings
    private val trailId = settingsFlow.map { it.selectedTrailId }

    private val here = combine(
        container.locationRepository.gpsLocation,
        container.locationRepository.simulatedLocation,
    ) { gps, sim -> sim ?: gps }

    val uiState: StateFlow<TrailMapUiState> = combine(
        trailId.flatMapLatest { container.trailRepository.trail(it) },
        trailId.flatMapLatest { container.trailRepository.milestones(it) },
        container.hikeRepository.activeHike(),
        settingsFlow,
        here,
    ) { trail, milestones, hike, settings, me ->
        TrailMapUiState(trail, milestones, hike, settings, me)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrailMapUiState())

    fun toggleSatellite() {
        viewModelScope.launch { container.settingsRepository.update { it.copy(satelliteMap = !it.satelliteMap) } }
    }

    fun startHike(trailId: Long) {
        viewModelScope.launch { container.hikeTracker.startHike(trailId) }
    }
}
